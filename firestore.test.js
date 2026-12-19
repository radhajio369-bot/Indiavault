const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 5000) {
  return new Date(Date.now() - ms);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("transactions").get());
  await assertFails(db.collection("products").get());
  await assertFails(db.collection("support_chats").doc(ALICE_UID).get());
});

test("Customer onboarding creation, KYC submission, and privilege escalation denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice Sharma",
      mobile: "9876543210",
      email: "alice@test.com",
      onboardingStatus: "PENDING",
      accountStatus: "ACTIVE",
      referralCode: "ALICE123",
      inrBalance: 0,
      usdtBalance: 0,
      kycStatus: "NOT_SUBMITTED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer cannot self-approve or inflate balance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      onboardingStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      inrBalance: 50000,
      updatedAt: pastDate(1000),
    })
  );

  // Customer can submit KYC with PENDING status
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kycStatus: "PENDING",
      aadhaarNumber: "123456789012",
      panNumber: "ABCDE1234F",
      updatedAt: pastDate(1000),
    })
  );

  // Customer cannot self-verify KYC
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kycStatus: "VERIFIED",
      updatedAt: pastDate(500),
    })
  );

  // Another user cannot read Alice's PII
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Admin email spoofing with email_verified=false is denied; verified admin succeeds", async () => {
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: "radhajio369@gmail.com",
    email_verified: false,
  }).firestore();

  const ts = pastDate(5000);
  await assertFails(
    spoofedDb.collection("products").doc("prod_1").set({
      title: "Fake Savings",
      category: "SAVINGS_ACCOUNT",
      providerName: "Evil Bank",
      highlightText: "99%",
      description: "Spoof",
      interestOrBenefit: "99%",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "radhajio369@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("products").doc("prod_1").set({
      title: "Prime Savings",
      category: "SAVINGS_ACCOUNT",
      providerName: "HDFC Partner",
      highlightText: "7.5% p.a.",
      description: "Zero balance digital savings account",
      interestOrBenefit: "7.5% Interest",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Transactions enforce ownership, filtered queries, and prevent fake approvals", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "radhajio369@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@test.com",
      type: "BUY_USDT",
      mode: "UPI",
      inrAmount: 9000,
      usdtAmount: 100,
      exchangeRate: 90,
      status: "PENDING",
      referenceNo: "UTR123456",
      statementVerified: false,
      dateKey: "2026-12-19",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer cannot create pre-approved or referral bonus tx
  await assertFails(
    aliceDb.collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      userName: "Alice",
      userEmail: "alice@test.com",
      type: "REFERRAL_BONUS",
      mode: "SYSTEM",
      inrAmount: 500,
      usdtAmount: 0,
      exchangeRate: 0,
      status: "APPROVED",
      statementVerified: true,
      dateKey: "2026-12-19",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query succeeds, unfiltered fails for non-admin
  await assertSucceeds(aliceDb.collection("transactions").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("transactions").get());
  await assertFails(bobDb.collection("transactions").doc("tx_1").get());

  // Admin approves & verifies statement
  await assertSucceeds(
    adminDb.collection("transactions").doc("tx_1").update({
      status: "APPROVED",
      statementVerified: true,
      adminRemark: "Received in HDFC",
      updatedAt: pastDate(1000),
    })
  );
});

test("Real-time support chat isolates threads between customers and allows admin replies", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "radhajio369@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("support_chats").doc(ALICE_UID).set({
      userId: ALICE_UID,
      userName: "Alice Sharma",
      userEmail: "alice@test.com",
      topic: "KYC",
      status: "OPEN",
      lastMessage: "Need help with Aadhaar upload",
      lastSenderRole: "CUSTOMER",
      unreadForAdmin: 1,
      unreadForCustomer: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("support_chats").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      senderUid: ALICE_UID,
      senderName: "Alice Sharma",
      senderRole: "CUSTOMER",
      text: "Need help with Aadhaar upload",
      topic: "KYC",
      createdAt: ts,
    })
  );

  // Bob cannot read or write Alice's chat or messages
  await assertFails(bobDb.collection("support_chats").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("support_chats").doc(ALICE_UID).collection("messages").get());

  // Customer cannot impersonate ADMIN role
  await assertFails(
    aliceDb.collection("support_chats").doc(ALICE_UID).collection("messages").doc("msg_fake").set({
      userId: ALICE_UID,
      senderUid: ALICE_UID,
      senderName: "Fake Admin",
      senderRole: "ADMIN",
      text: "Approved!",
      topic: "KYC",
      createdAt: ts,
    })
  );

  // Admin can reply
  await assertSucceeds(
    adminDb.collection("support_chats").doc(ALICE_UID).collection("messages").doc("msg_2").set({
      userId: ALICE_UID,
      senderUid: ADMIN_UID,
      senderName: "IndiVault Admin",
      senderRole: "ADMIN",
      text: "Please upload a clearer photo.",
      topic: "KYC",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(adminDb.collection("support_chats").get());
});
