const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_01";
const BOB_UID = "bob_editor_02";
const EVE_UID = "eve_intruder_03";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTime = (msAgo = 5000) => new Date(Date.now() - msAgo);

function validProfile(uid, role = "CREATOR") {
  const ts = pastTime(10000);
  return {
    uid,
    displayName: uid === ALICE_UID ? "Aarav Verma" : "Kabeer Edits",
    handle: uid === ALICE_UID ? "aarav_vlogs" : "kabeer_cuts",
    role,
    bio: "Short-form reels & cinematic cuts.",
    niche: "Reels/Shorts",
    avatarPreset: "cyber",
    startingRateInr: 300,
    deliveryHours: 24,
    followersCount: 0,
    followingCount: 0,
    contactVerified: true,
    redTickPro: false,
    showEmailPublic: false,
    showPhonePublic: false,
    showLocationPublic: false,
    publicEmail: "",
    publicPhone: "",
    publicLocation: "",
    packages: [
      {
        title: "1 Trending Reel Edit",
        priceInr: 300,
        deliveryHours: 24,
        description: "Fast cuts, captions, SFX",
      },
    ],
    completedOrders: 0,
    ratingTenths: 50,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPrivateInfo(userId) {
  const ts = pastTime(10000);
  return {
    userId,
    email: "private@example.com",
    phone: "+919876543210",
    exactLocation: "Indiranagar, Bengaluru",
    upiId: "creator@upi",
    walletBalanceInr: 2500,
    escrowLockedInr: 0,
    createdAt: ts,
    updatedAt: ts,
  };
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").get());
  await assertFails(unauth.collection("reels").get());
  await assertFails(unauth.collection("conversations").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );
});

test("Split-collection PII isolation: only owner can read/write private info and walletTransactions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("private")
      .doc("info")
      .set(validPrivateInfo(ALICE_UID))
  );
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("private")
      .doc("info")
      .get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc(ALICE_UID)
      .collection("private")
      .doc("info")
      .get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc(ALICE_UID)
      .collection("private")
      .doc("info")
      .update({ walletBalanceInr: 999999, updatedAt: pastTime(1000) })
  );

  // Wallet transactions owner-only and immutable
  const txRef = alice
    .collection("users")
    .doc(ALICE_UID)
    .collection("walletTransactions")
    .doc("tx_1");
  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      txType: "DEPOSIT",
      title: "Wallet Top-up",
      amountInr: 1500,
      platformFeeInr: 0,
      method: "UPI",
      createdAt: pastTime(1000),
    })
  );
  await assertFails(txRef.update({ amountInr: 9000 }));
  await assertFails(
    bob
      .collection("users")
      .doc(ALICE_UID)
      .collection("walletTransactions")
      .get()
  );
});

test("Public profile creation, ghost field rejection, and atomic follow increment", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, "EDITOR"))
  );

  // Ghost field & spoofed initial follower count denied
  await assertFails(
    alice.collection("users").doc(EVE_UID).set(validProfile(EVE_UID))
  );
  const inflated = { ...validProfile(EVE_UID), followersCount: 500 };
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  await assertFails(eve.collection("users").doc(EVE_UID).set(inflated));

  // Cross-user follower increment allowed ONLY by +1 on followersCount/updatedAt
  await assertSucceeds(
    alice.collection("users").doc(BOB_UID).update({
      followersCount: 1,
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(BOB_UID).update({
      followersCount: 500,
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(BOB_UID).update({
      displayName: "Hacked",
      updatedAt: pastTime(1000),
    })
  );
});

test("Reels feed create, author edit, like toggle, and cross-user delete block", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(8000);

  await assertSucceeds(
    bob.collection("reels").doc("reel_1").set({
      authorId: BOB_UID,
      authorName: "Kabeer Edits",
      authorHandle: "kabeer_cuts",
      authorRole: "EDITOR",
      authorRedTick: true,
      postType: "REEL_DEMO",
      title: "High-retention Free Fire montage",
      caption: "Velocity sync + SFX pack",
      niche: "Gaming/Free Fire",
      budgetInr: 450,
      deliveryHours: 24,
      thumbnailPreset: "cyber",
      mediaLabel: "montage_v2.mp4",
      likesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Like toggle by another user succeeds (+1)
  await assertSucceeds(
    alice.collection("reels").doc("reel_1").update({
      likesCount: 1,
      updatedAt: pastTime(1000),
    })
  );
  // Deleting someone else's reel fails
  await assertFails(alice.collection("reels").doc("reel_1").delete());
  // Future timestamp rejected
  await assertFails(
    bob.collection("reels").doc("reel_future").set({
      authorId: BOB_UID,
      authorName: "Kabeer Edits",
      authorHandle: "kabeer_cuts",
      authorRole: "EDITOR",
      authorRedTick: false,
      postType: "REEL_DEMO",
      title: "Future reel",
      caption: "Invalid",
      niche: "Vlogs",
      budgetInr: 300,
      deliveryHours: 24,
      thumbnailPreset: "raw",
      mediaLabel: "",
      likesCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Conversations and messages strictly enforce 2-party memberUids isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const ts = pastTime(8000);
  const convId = "conv_alice_bob";

  await assertSucceeds(
    alice.collection("conversations").doc(convId).set({
      memberUids: [ALICE_UID, BOB_UID],
      initiatorId: ALICE_UID,
      initiatorName: "Aarav Verma",
      initiatorHandle: "aarav_vlogs",
      initiatorRedTick: false,
      peerId: BOB_UID,
      peerName: "Kabeer Edits",
      peerHandle: "kabeer_cuts",
      peerRedTick: true,
      lastMessageText: "Hey, can you edit 5 reels?",
      lastSenderId: ALICE_UID,
      typingUserId: "",
      unreadCountInitiator: 0,
      unreadCountPeer: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered member query succeeds for participant, fails unfiltered & for Eve
  await assertSucceeds(
    alice
      .collection("conversations")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(alice.collection("conversations").get());
  await assertFails(eve.collection("conversations").doc(convId).get());

  // Watermarked reel demo message
  const msgRef = alice
    .collection("conversations")
    .doc(convId)
    .collection("messages")
    .doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      messageType: "REEL_DEMO",
      text: "Here is a reference edit",
      stickerId: "",
      mediaPreset: "graded",
      watermarked: true,
      orderId: "",
      readByPeer: false,
      createdAt: pastTime(2000),
    })
  );

  // Peer unlocks watermark and marks read
  await assertSucceeds(
    bob
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .doc("msg_1")
      .update({ readByPeer: true, watermarked: false })
  );
  // Intruder cannot read msg_1 directly or run an unfiltered query
  await assertFails(
    eve
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .doc("msg_1")
      .get()
  );
  await assertFails(
    eve.collection("conversations").doc(convId).collection("messages").get()
  );
});

test("Escrow order enforces 8% math, participant access, and terminal COMPLETED lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const ts = pastTime(8000);

  await assertSucceeds(
    alice.collection("orders").doc("order_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      creatorUid: ALICE_UID,
      creatorName: "Aarav Verma",
      editorUid: BOB_UID,
      editorName: "Kabeer Edits",
      conversationId: "conv_alice_bob",
      packageTitle: "5 Reels Bundle",
      amountInr: 1200,
      platformFeeInr: 96,
      editorPayoutInr: 1104,
      status: "PENDING",
      revisionNote: "",
      escrowFunded: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bad math rejected
  await assertFails(
    alice.collection("orders").doc("order_bad").set({
      memberUids: [ALICE_UID, BOB_UID],
      creatorUid: ALICE_UID,
      creatorName: "Aarav Verma",
      editorUid: BOB_UID,
      editorName: "Kabeer Edits",
      conversationId: "conv_alice_bob",
      packageTitle: "5 Reels Bundle",
      amountInr: 1200,
      platformFeeInr: 0,
      editorPayoutInr: 1000,
      status: "PENDING",
      revisionNote: "",
      escrowFunded: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Intruder cannot read order
  await assertFails(eve.collection("orders").doc("order_1").get());

  // Status progression -> COMPLETED
  await assertSucceeds(
    bob.collection("orders").doc("order_1").update({
      status: "IN_PROGRESS",
      updatedAt: pastTime(2000),
    })
  );
  await assertSucceeds(
    alice.collection("orders").doc("order_1").update({
      status: "COMPLETED",
      updatedAt: pastTime(1000),
    })
  );

  // Terminal state lock: COMPLETED cannot be modified
  await assertFails(
    alice.collection("orders").doc("order_1").update({
      status: "PENDING",
      updatedAt: pastTime(500),
    })
  );
});
