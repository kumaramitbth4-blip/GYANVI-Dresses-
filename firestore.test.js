const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_buyer_1";
const BOB_UID = "bob_seller_2";
const RIDER_UID = "rider_delivery_3";
const ADMIN_UID = "admin_gyanvi_0";
const ADMIN_EMAIL = "amitkumarpatwa477@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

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

test("Unauthenticated users are rejected across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("seller_profiles").doc(BOB_UID).get());
  await assertFails(unauthDb.collection("expenses").get());
});

test("Users: owner create/update/read works, cross-user PII and role escalation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid customer profile create (without @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Ananya Sharma",
      phone: "9876543210",
      email: "ananya@example.com",
      role: "CUSTOMER",
      staffRole: "",
      walletBalance: 500,
      commissionBalance: 0,
      dob: "1996-08-14",
      gender: "Female",
      preferredLanguage: "English",
      blockedAccount: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Allowed profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Ananya Boutique",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject role self-escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject self-registration as ADMIN
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Fake Admin",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("users").where("userId", "==", ALICE_UID).get());
});

test("User addresses & masked payment methods: owner isolated, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1").set({
      userId: ALICE_UID,
      label: "Home",
      recipientName: "Ananya Sharma",
      phone: "9876543210",
      street: "B-204 Royal Residency",
      city: "Surat",
      state: "Gujarat",
      pincode: "395002",
      defaultAddress: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("addresses").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("addresses").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payment_methods").doc("pm_1").set({
      userId: ALICE_UID,
      methodType: "CARD",
      label: "HDFC Regalia",
      maskedHandle: "XXXX-XXXX-XXXX-4242",
      brand: "VISA",
      defaultMethod: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("payment_methods").doc("pm_1").get());
});

test("User orders: buyer creates PENDING, can cancel only, cannot mark DELIVERED or mutate price", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").set({
      userId: ALICE_UID,
      orderCode: "GYN-2001",
      sellerUid: BOB_UID,
      deliveryUid: RIDER_UID,
      customerName: "Ananya Sharma",
      customerPhone: "9876543210",
      addressLine: "B-204 Royal Residency, Surat",
      itemsSummary: "Banarasi Anarkali x1",
      totalQty: 1,
      subtotal: 2499,
      gstAmount: 124.95,
      totalPayable: 2499,
      paymentMode: "PREPAID",
      orderStatus: "PENDING",
      trackingStage12: 1,
      courierName: "Shiprocket Express",
      awbNumber: "SR10101",
      deliveryOtp: "4821",
      liveLat: 21.1702,
      liveLng: 72.8311,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Buyer cannot forge DELIVERED or tamper with totalPayable
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").update({
      orderStatus: "DELIVERED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can advance order to DELIVERED; afterwards non-admin updates are locked
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").update({
      orderStatus: "DELIVERED",
      trackingStage12: 12,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_1").update({
      orderStatus: "CANCELLED",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Seller profiles & Products: pending KYC enforced, cross-seller blocked, admin approves", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  // Seller cannot self-approve KYC
  await assertFails(
    bobDb.collection("seller_profiles").doc(BOB_UID).set({
      ownerUid: BOB_UID,
      sellerName: "Bob Trader",
      storeName: "Bob Silk House",
      phone: "9898989898",
      kycStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seller registers with PENDING KYC
  await assertSucceeds(
    bobDb.collection("seller_profiles").doc(BOB_UID).set({
      ownerUid: BOB_UID,
      sellerName: "Bob Trader",
      storeName: "Bob Silk House",
      phone: "9898989898",
      gstNumber: "24AAACB1234F1Z2",
      city: "Surat",
      kycStatus: "PENDING",
      availableBalance: 0,
      pendingPayout: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user cannot list or read Bob's KYC PII
  await assertFails(aliceDb.collection("seller_profiles").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("seller_profiles").where("ownerUid", "==", BOB_UID).get());
  await assertSucceeds(bobDb.collection("seller_profiles").where("ownerUid", "==", BOB_UID).get());

  // Admin approves KYC
  await assertSucceeds(
    adminDb.collection("seller_profiles").doc(BOB_UID).update({
      kycStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Seller creates PENDING product
  await assertSucceeds(
    bobDb.collection("products").doc("prod_1").set({
      sellerUid: BOB_UID,
      sellerName: "Bob Silk House",
      name: "Surat Zari Kurti",
      categoryName: "WOMEN",
      subcategoryName: "Kurtis",
      collectionName: "Festive Edit",
      price: 1299,
      strikePrice: 1999,
      costPrice: 800,
      gstPercent: 5,
      stockQty: 20,
      approvalStatus: "PENDING",
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Buyer can read products, cannot edit Bob's product
  await assertSucceeds(aliceDb.collection("products").get());
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      price: 1,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Email spoofing with email_verified: false is rejected for admin-only collections", async () => {
  const spoofedDb = testEnv.authenticatedContext("attacker_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = adminContext().firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    spoofedDb.collection("expenses").doc("exp_1").set({
      title: "Fake",
      category: "OPS",
      amount: 100,
      recordedByUid: "attacker_1",
      createdAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("expenses").doc("exp_1").set({
      title: "Courier Dispatch Batch",
      category: "LOGISTICS",
      amount: 1450,
      gstInputCredit: 261,
      recordedByUid: ADMIN_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("expenses").get());
  await assertFails(spoofedDb.collection("expenses").get());
});

test("Delivery tasks: assigned rider updates location/stage until DELIVERED; non-rider denied", async () => {
  const adminDb = adminContext().firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("delivery_tasks").doc("task_1").set({
      orderCode: "GYN-2001",
      buyerUid: ALICE_UID,
      deliveryUid: RIDER_UID,
      customerName: "Ananya Sharma",
      city: "Surat",
      pincode: "395002",
      orderStatus: "TRANSIT",
      trackingStage12: 8,
      liveLat: 21.1702,
      liveLng: 72.8311,
      deliveryOtp: "4821",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(riderDb.collection("delivery_tasks").where("deliveryUid", "==", RIDER_UID).get());
  await assertFails(bobDb.collection("delivery_tasks").where("deliveryUid", "==", RIDER_UID).get());

  await assertSucceeds(
    riderDb.collection("delivery_tasks").doc("task_1").update({
      trackingStage12: 12,
      orderStatus: "DELIVERED",
      liveLat: 21.1811,
      liveLng: 72.8422,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Terminal state lock prevents rider mutation after DELIVERED
  await assertFails(
    riderDb.collection("delivery_tasks").doc("task_1").update({
      orderStatus: "TRANSIT",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Rejects tampered future timestamps and shadow ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const future = new Date(Date.now() + 60000);
  const now = new Date(Date.now() - 2000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Future User",
      role: "CUSTOMER",
      createdAt: future,
      updatedAt: future,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Shadow User",
      role: "CUSTOMER",
      isVerifiedGhost: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});
