const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const FARMER_UID = "farmer_alice";
const BUYER_UID = "buyer_bob";
const OUTSIDER_UID = "outsider_charlie";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(FARMER_UID).get());
  await assertFails(unauth.collection("produceListings").where("status", "==", "ACTIVE").get());
  await assertFails(unauth.collection("orders").where("participantUids", "array-contains", FARMER_UID).get());
  await assertFails(unauth.collection("inputOrders").where("userId", "==", FARMER_UID).get());
  await assertFails(unauth.collection("exportCampaigns").where("status", "==", "LIVE").get());
});

test("User profiles isolate PII and block self-verification", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const now = pastDate();

  // Valid create (no @DocumentId id field)
  await assertSucceeds(
    farmerDb.collection("users").doc(FARMER_UID).set({
      userId: FARMER_UID,
      displayName: "Alice Highland Farm",
      email: "alice@example.com",
      role: "FARMER",
      region: "Nyeri",
      verified: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject verified: true on create
  await assertFails(
    buyerDb.collection("users").doc(BUYER_UID).set({
      userId: BUYER_UID,
      displayName: "Bob Markets",
      role: "BUYER",
      verified: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read & update denied
  await assertFails(buyerDb.collection("users").doc(FARMER_UID).get());
  await assertFails(
    buyerDb.collection("users").doc(FARMER_UID).update({ displayName: "Hijacked" })
  );

  // Owner cannot mutate verified or createdAt
  await assertFails(
    farmerDb.collection("users").doc(FARMER_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial role update
  await assertSucceeds(
    farmerDb.collection("users").doc(FARMER_UID).update({
      role: "EXPORTER",
      updatedAt: pastDate(1000),
    })
  );
});

test("Produce listings: ACTIVE browse allowed, owner mutations enforced, future timestamps blocked", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    farmerDb.collection("produceListings").doc("lot_avocado").set({
      ownerId: FARMER_UID,
      farmerName: "Alice Highland Farm",
      title: "Export Hass Avocados",
      category: "FRUITS",
      description: "Freshly harvested size 18-22.",
      region: "Murang'a",
      pricePerUnit: 2.4,
      unit: "kg",
      availableQuantity: 1500,
      grade: "EXPORT_GRADE",
      exportReady: true,
      status: "ACTIVE",
      harvestWindow: "Ready now",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    farmerDb.collection("produceListings").doc("lot_future").set({
      ownerId: FARMER_UID,
      farmerName: "Alice",
      title: "Future Crop",
      category: "FRUITS",
      region: "Nyeri",
      pricePerUnit: 1.5,
      unit: "kg",
      availableQuantity: 500,
      grade: "GRADE_A",
      exportReady: false,
      status: "ACTIVE",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject unexpected @DocumentId field "id"
  await assertFails(
    farmerDb.collection("produceListings").doc("lot_with_id").set({
      id: "lot_with_id",
      ownerId: FARMER_UID,
      farmerName: "Alice",
      title: "Bad Listing",
      category: "VEGETABLES",
      region: "Nakuru",
      pricePerUnit: 1.0,
      unit: "kg",
      availableQuantity: 100,
      grade: "GRADE_A",
      exportReady: false,
      status: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered ACTIVE query succeeds; unfiltered query fails
  await assertSucceeds(
    buyerDb.collection("produceListings").where("status", "==", "ACTIVE").get()
  );
  await assertFails(buyerDb.collection("produceListings").get());

  // Non-owner cannot edit or delete
  await assertFails(
    buyerDb.collection("produceListings").doc("lot_avocado").update({
      pricePerUnit: 0.1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(buyerDb.collection("produceListings").doc("lot_avocado").delete());

  // Owner partial update works (including compressed photoBase64)
  await assertSucceeds(
    farmerDb.collection("produceListings").doc("lot_avocado").update({
      pricePerUnit: 2.6,
      availableQuantity: 1200,
      photoBase64: "/9j/4AAQSkZJRgABAQEASABIAAD/2wBDAP==",
      updatedAt: pastDate(500),
    })
  );

  // Reject oversized photoBase64 (> 200,000 chars)
  await assertFails(
    farmerDb.collection("produceListings").doc("lot_avocado").update({
      photoBase64: "A".repeat(200001),
      updatedAt: pastDate(400),
    })
  );
});

test("Trade orders: participant isolation, buyer cancel, seller progression, terminal lock", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    buyerDb.collection("orders").doc("order_1").set({
      buyerId: BUYER_UID,
      sellerId: FARMER_UID,
      participantUids: [BUYER_UID, FARMER_UID],
      listingId: "lot_avocado",
      listingTitle: "Export Hass Avocados",
      orderType: "DIRECT_LOCAL",
      buyerName: "Bob Markets",
      sellerName: "Alice Highland Farm",
      quantity: 200,
      unit: "kg",
      unitPrice: 2.4,
      totalPrice: 480,
      destination: "Nairobi",
      notes: "Morning pickup",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Outsider blocked
  await assertFails(outsiderDb.collection("orders").doc("order_1").get());
  await assertSucceeds(
    farmerDb.collection("orders").where("participantUids", "array-contains", FARMER_UID).get()
  );
  await assertFails(farmerDb.collection("orders").get());

  // Buyer cannot mark CONFIRMED directly
  await assertFails(
    buyerDb.collection("orders").doc("order_1").update({
      status: "CONFIRMED",
      updatedAt: pastDate(1000),
    })
  );

  // Seller advances to CONFIRMED then DELIVERED
  await assertSucceeds(
    farmerDb.collection("orders").doc("order_1").update({
      status: "CONFIRMED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    farmerDb.collection("orders").doc("order_1").update({
      status: "DELIVERED",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state locked
  await assertFails(
    farmerDb.collection("orders").doc("order_1").update({
      status: "CANCELLED",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(farmerDb.collection("orders").doc("order_1").delete());
});

test("Input orders are strictly farmer-owned and support safe cancellation", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    farmerDb.collection("inputOrders").doc("inp_1").set({
      userId: FARMER_UID,
      farmerName: "Alice Highland Farm",
      inputSku: "SEED-MAIZE-H614",
      inputName: "Certified Hybrid Maize Seeds (10kg)",
      category: "SEEDS",
      quantity: 3,
      unit: "pack",
      unitPrice: 24.0,
      totalPrice: 72.0,
      paymentPlan: "HARVEST_CREDIT",
      deliveryRegion: "Nyeri Hub",
      status: "REQUESTED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(buyerDb.collection("inputOrders").doc("inp_1").get());
  await assertSucceeds(
    farmerDb.collection("inputOrders").where("userId", "==", FARMER_UID).get()
  );
  await assertSucceeds(
    farmerDb.collection("inputOrders").doc("inp_1").update({
      status: "CANCELLED",
      notes: "Will order next rain season",
      updatedAt: pastDate(1000),
    })
  );
});

test("Export campaigns allow LIVE showcase reads and block non-owner edits", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    farmerDb.collection("exportCampaigns").doc("exp_1").set({
      ownerId: FARMER_UID,
      exporterName: "Alice Highland Co-op",
      title: "Highland Arabica Green Beans — EU Lot",
      cropName: "Arabica Coffee",
      originRegion: "Nyeri Highlands",
      targetMarket: "EUROPE",
      volumeMt: 18.0,
      fobPricePerMt: 4200.0,
      incoterm: "FOB",
      pitch: "Single-origin washed AA grade ready for Rotterdam shipment.",
      certifications: ["GlobalG.A.P.", "Phytosanitary"],
      status: "LIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    buyerDb.collection("exportCampaigns").where("status", "==", "LIVE").get()
  );
  await assertFails(
    buyerDb.collection("exportCampaigns").doc("exp_1").update({
      fobPricePerMt: 100.0,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    farmerDb.collection("exportCampaigns").doc("exp_1").update({
      status: "SHIPPED",
      updatedAt: pastDate(500),
    })
  );
  // Terminal shipped campaign cannot be updated or deleted
  await assertFails(farmerDb.collection("exportCampaigns").doc("exp_1").delete());
});
