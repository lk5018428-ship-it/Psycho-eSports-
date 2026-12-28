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
const ADMIN_EMAIL = "laljikushwaha744@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write profiles, wallets, or tournaments", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("wallets").doc(ALICE_UID).get());
  await assertFails(db.collection("tournaments").where("status", "in", ["LIVE", "UPCOMING", "COMPLETED"]).get());
});

test("Player profile isolates PII and forbids self-modifying match stats or ban status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "PsychoAlice",
      freeFireUid: "123456789",
      email: "alice@example.com",
      mainRole: "RUSHER",
      teamId: "",
      teamName: "",
      matchesPlayed: 0,
      wins: 0,
      kills: 0,
      achievements: ["Verified Recruit"],
      online: true,
      banned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Self role update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      mainRole: "SNIPER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Self stat inflation or unbanning rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wins: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      banned: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Wallet balance cannot be modified directly by client", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Non-zero wallet bootstrap rejected
  await assertFails(
    aliceDb.collection("wallets").doc("bad_wallet").set({
      userId: "bad_wallet",
      balancePaise: 50000,
      totalDepositedPaise: 0,
      totalWithdrawnPaise: 0,
      totalRewardsPaise: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Zero-balance bootstrap succeeds
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      balancePaise: 0,
      totalDepositedPaise: 0,
      totalWithdrawnPaise: 0,
      totalRewardsPaise: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client direct balance mutation rejected
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      balancePaise: 999999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Client cannot create APPROVED transaction
  await assertFails(
    aliceDb.collection("walletTransactions").doc("tx_fake").set({
      userId: ALICE_UID,
      displayName: "PsychoAlice",
      type: "DEPOSIT_REQUEST",
      amountPaise: 50000,
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client CAN create PENDING_VERIFICATION request
  await assertSucceeds(
    aliceDb.collection("walletTransactions").doc("tx_ok").set({
      userId: ALICE_UID,
      displayName: "PsychoAlice",
      type: "DEPOSIT_REQUEST",
      amountPaise: 50000,
      upiId: "alice@upi",
      referenceId: "123456789012",
      status: "PENDING_VERIFICATION",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified admin CAN approve and update balance
  await assertSucceeds(
    adminDb.collection("walletTransactions").doc("tx_ok").update({
      status: "APPROVED",
      note: "Verified",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("wallets").doc(ALICE_UID).update({
      balancePaise: 50000,
      totalDepositedPaise: 50000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Chat room and message isolation enforce memberUids", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("chatRooms").doc("dm_a_b").set({
      type: "DIRECT",
      title: "Bob",
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "hi",
      lastSenderName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("chatRooms").doc("dm_a_b").collection("messages").doc("m1").set({
      roomId: "dm_a_b",
      senderId: BOB_UID,
      senderName: "Bob",
      senderRole: "IGL",
      text: "Drop Peak 🔥",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: now,
    })
  );

  // Non-member blocked
  await assertFails(charlieDb.collection("chatRooms").doc("dm_a_b").get());
  await assertFails(
    charlieDb.collection("chatRooms").doc("dm_a_b").collection("messages").where("memberUids", "array-contains", "charlie_789").get()
  );
});
