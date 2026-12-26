const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const FOUNDER_UID = "founder_uid_1";
const ALICE_UID = "alice_uid_2";
const BOB_UID = "bob_uid_3";
const ADMIN_EMAIL = "bahadirburcak9@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 1000) {
  return new Date(Date.now() - offsetMs);
}

function publicUserPayload(uid, overrides = {}) {
  const ts = nowPast(2000);
  return {
    userId: uid,
    echoId: `ECHO_${uid.slice(0, 6).toUpperCase()}`,
    displayName: `User ${uid.slice(0, 5)}`,
    username: `user_${uid.slice(0, 6)}`,
    bio: "Selam ECHOLIVE",
    avatarPreset: 0,
    coverPreset: 0,
    frameId: "default",
    role: "user",
    vipLevel: 1,
    xp: 0,
    badges: ["newcomer"],
    followersCount: 0,
    followingCount: 0,
    friendsCount: 0,
    totalLikes: 0,
    totalGiftPoints: 0,
    totalStreams: 0,
    totalStreamMinutes: 0,
    pkWins: 0,
    pkLosses: 0,
    pkStreak: 0,
    liveNow: false,
    onlineNow: true,
    privateAccount: false,
    hideOnline: false,
    hideLastSeen: false,
    hideVisitors: false,
    whoCanMessage: "EVERYONE",
    whoCanGuest: "EVERYONE",
    whoCanFollow: "EVERYONE",
    banned: false,
    deactivated: false,
    lastSeenAt: ts,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function privateUserPayload(uid, overrides = {}) {
  const ts = nowPast(2000);
  return {
    userId: uid,
    email: `${uid}@example.com`,
    coinBalance: 0,
    totalCoinsSpent: 0,
    totalCoinsReceived: 0,
    dailyBonusStreak: 0,
    blockedUids: [],
    mutedConvIds: [],
    notifMessages: true,
    notifFollows: true,
    notifGifts: true,
    notifLive: true,
    notifPk: true,
    notifPush: true,
    themeMode: "DARK",
    motionLevel: "HIGH",
    language: "tr",
    deactivated: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or streams", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("publicUsers").doc(ALICE_UID).get());
  await assertFails(db.collection("privateUsers").doc(ALICE_UID).get());
  await assertFails(db.collection("streams").where("status", "==", "LIVE").get());
  await assertFails(db.collection("system").doc("founder").set({
    founderUid: ALICE_UID,
    claimedAt: nowPast(),
  }));
});

test("First registered user atomically claims immutable Founder lock; second user blocked", async () => {
  const founderDb = testEnv.authenticatedContext(FOUNDER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(2000);

  // First user claims founder lock + founder profile + initial founder coins in batch
  const batch = founderDb.batch();
  batch.set(founderDb.collection("system").doc("founder"), {
    founderUid: FOUNDER_UID,
    claimedAt: ts,
  });
  batch.set(
    founderDb.collection("publicUsers").doc(FOUNDER_UID),
    publicUserPayload(FOUNDER_UID, { role: "founder", vipLevel: 10, badges: ["founder", "vip_10"] })
  );
  batch.set(
    founderDb.collection("privateUsers").doc(FOUNDER_UID),
    privateUserPayload(FOUNDER_UID, { coinBalance: 500000 })
  );
  await assertSucceeds(batch.commit());

  // Founder lock cannot be overwritten or deleted
  await assertFails(
    aliceDb.collection("system").doc("founder").set({ founderUid: ALICE_UID, claimedAt: nowPast() })
  );
  await assertFails(founderDb.collection("system").doc("founder").delete());

  // Second user cannot register as founder or mint coins
  await assertFails(
    aliceDb.collection("publicUsers").doc(ALICE_UID).set(
      publicUserPayload(ALICE_UID, { role: "founder", vipLevel: 10 })
    )
  );
  await assertFails(
    aliceDb.collection("privateUsers").doc(ALICE_UID).set(
      privateUserPayload(ALICE_UID, { coinBalance: 1000 })
    )
  );

  // Second user registers normally
  await assertSucceeds(
    aliceDb.collection("publicUsers").doc(ALICE_UID).set(publicUserPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("privateUsers").doc(ALICE_UID).set(privateUserPayload(ALICE_UID))
  );
});

test("Strict PII & coin isolation: Bob cannot read Alice privateUsers or mint own coins", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("system").doc("founder").set({ founderUid: FOUNDER_UID, claimedAt: nowPast(5000) });
    await db.collection("privateUsers").doc(ALICE_UID).set(privateUserPayload(ALICE_UID, { coinBalance: 200 }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const founderDb = testEnv.authenticatedContext(FOUNDER_UID).firestore();

  await assertFails(bobDb.collection("privateUsers").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("privateUsers").get());
  await assertFails(aliceDb.collection("privateUsers").doc(ALICE_UID).update({
    coinBalance: 999999,
    updatedAt: nowPast(),
  }));

  // Valid daily bonus (+100) succeeds
  await assertSucceeds(aliceDb.collection("privateUsers").doc(ALICE_UID).update({
    coinBalance: 300,
    dailyBonusStreak: 1,
    dailyBonusClaimedAt: nowPast(),
    updatedAt: nowPast(),
  }));

  // Valid gift spend (decreasing balance + matching totalCoinsSpent) succeeds
  await assertSucceeds(aliceDb.collection("privateUsers").doc(ALICE_UID).update({
    coinBalance: 250,
    totalCoinsSpent: 50,
    updatedAt: nowPast(),
  }));

  // Founder can grant coins to Alice and log immutable transaction
  await assertSucceeds(founderDb.collection("privateUsers").doc(ALICE_UID).update({
    coinBalance: 5250,
    totalCoinsReceived: 5000,
    updatedAt: nowPast(),
  }));
  await assertSucceeds(founderDb.collection("coinTransactions").doc("tx_grant_1").set({
    targetUid: ALICE_UID,
    actorUid: FOUNDER_UID,
    actorName: "Kurucu",
    txType: "ADMIN_GRANT",
    amount: 5000,
    note: "Kurucu hediyesi",
    createdAt: nowPast(),
  }));
  await assertFails(aliceDb.collection("coinTransactions").doc("tx_fake").set({
    targetUid: ALICE_UID,
    actorUid: ALICE_UID,
    actorName: "Alice",
    txType: "ADMIN_GRANT",
    amount: 5000,
    note: "Hack",
    createdAt: nowPast(),
  }));
});

test("Strictly first-user Founder only: email bypass rejected and only Founder can assign roles", async () => {
  const emailBypassDb = testEnv.authenticatedContext("ext_email_user", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const founderDb = testEnv.authenticatedContext(FOUNDER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("system").doc("founder").set({ founderUid: FOUNDER_UID, claimedAt: nowPast(5000) });
    await db.collection("publicUsers").doc(FOUNDER_UID).set(publicUserPayload(FOUNDER_UID, { role: "founder", vipLevel: 10 }));
    await db.collection("publicUsers").doc(ALICE_UID).set(publicUserPayload(ALICE_UID, { role: "user", vipLevel: 1 }));
    await db.collection("privateUsers").doc(ALICE_UID).set(privateUserPayload(ALICE_UID));
  });

  // Hardcoded email no longer gets admin/founder access
  await assertFails(emailBypassDb.collection("privateUsers").doc(ALICE_UID).get());
  await assertFails(emailBypassDb.collection("admins").doc(ALICE_UID).set({
    uid: ALICE_UID,
    grantedBy: "ext_email_user",
    role: "admin",
    createdAt: ts,
  }));

  // Nobody can promote anyone else to founder
  await assertFails(founderDb.collection("publicUsers").doc(ALICE_UID).update({
    role: "founder",
    updatedAt: ts,
  }));

  // Non-founder cannot grant roles
  await assertFails(aliceDb.collection("publicUsers").doc(ALICE_UID).update({
    role: "admin",
    updatedAt: ts,
  }));

  // Founder can grant moderator and admin roles and grant /admins doc
  await assertSucceeds(founderDb.collection("publicUsers").doc(ALICE_UID).update({
    role: "moderator",
    badges: ["moderator"],
    updatedAt: ts,
  }));
  await assertSucceeds(founderDb.collection("admins").doc(ALICE_UID).set({
    uid: ALICE_UID,
    grantedBy: FOUNDER_UID,
    role: "admin",
    createdAt: ts,
  }));
  await assertSucceeds(founderDb.collection("publicUsers").doc(ALICE_UID).update({
    role: "admin",
    badges: ["admin"],
    updatedAt: nowPast(1000),
  }));

  // Granted admin STILL cannot promote themselves to founder or demote founder
  await assertFails(aliceDb.collection("publicUsers").doc(ALICE_UID).update({
    role: "founder",
    updatedAt: nowPast(500),
  }));
  await assertFails(aliceDb.collection("publicUsers").doc(FOUNDER_UID).update({
    role: "user",
    updatedAt: nowPast(500),
  }));
  await assertFails(aliceDb.collection("admins").doc("someone_else").set({
    uid: "someone_else",
    grantedBy: ALICE_UID,
    role: "admin",
    createdAt: nowPast(500),
  }));
});

test("Follows, Friend Requests, Friendships, and DM privacy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const strangerDb = testEnv.authenticatedContext("stranger_99").firestore();
  const ts = nowPast(3000);

  // Follow edge
  await assertSucceeds(aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
    followerUid: ALICE_UID,
    targetUid: BOB_UID,
    followerName: "Alice",
    followerUsername: "alice",
    followerAvatarPreset: 1,
    targetName: "Bob",
    targetUsername: "bob",
    targetAvatarPreset: 2,
    createdAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("follows").where("followerUid", "==", ALICE_UID).get());
  await assertFails(strangerDb.collection("follows").get());

  // Friend request
  await assertSucceeds(aliceDb.collection("friendRequests").doc(`${ALICE_UID}_${BOB_UID}`).set({
    fromUid: ALICE_UID,
    toUid: BOB_UID,
    memberUids: [ALICE_UID, BOB_UID],
    fromName: "Alice",
    toName: "Bob",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobDb.collection("friendRequests").doc(`${ALICE_UID}_${BOB_UID}`).update({
    status: "ACCEPTED",
    updatedAt: nowPast(),
  }));
  await assertFails(strangerDb.collection("friendRequests").doc(`${ALICE_UID}_${BOB_UID}`).get());

  // Conversation & messages isolated to memberUids
  const convId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(aliceDb.collection("conversations").doc(convId).set({
    memberUids: [ALICE_UID, BOB_UID],
    memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
    status: "ACTIVE",
    lastMessageText: "Selam!",
    lastMessageType: "TEXT",
    lastSenderUid: ALICE_UID,
    lastReadBy: {},
    mutedBy: [],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("conversations").doc(convId).collection("messages").doc("m1").set({
    memberUids: [ALICE_UID, BOB_UID],
    senderUid: ALICE_UID,
    senderName: "Alice",
    text: "Merhaba Bob",
    msgType: "TEXT",
    deleted: false,
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertFails(strangerDb.collection("conversations").doc(convId).get());
  await assertFails(strangerDb.collection("conversations").doc(convId).collection("messages").get());
  await assertSucceeds(bobDb.collection("conversations").where("memberUids", "array-contains", BOB_UID).get());
});

test("Streams, Guests, Gifts, PK Battles, and Future Timestamp Rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(3000);

  await assertSucceeds(aliceDb.collection("streams").doc("s1").set({
    hostUid: ALICE_UID,
    hostName: "Alice",
    hostUsername: "alice",
    hostAvatarPreset: 1,
    hostVipLevel: 1,
    hostRole: "user",
    title: "Gece Sohbeti",
    category: "Sohbet",
    status: "LIVE",
    viewerCount: 1,
    likeCount: 0,
    giftPoints: 0,
    guestCount: 0,
    pkActive: false,
    transportMode: "CAMERAX_LOCAL",
    livekitRoomName: "echo_s1",
    moderatorUids: [],
    mutedUids: [],
    kickedUids: [],
    featured: false,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Filtered live stream query succeeds
  await assertSucceeds(bobDb.collection("streams").where("status", "==", "LIVE").get());

  // Guest request & host approval
  await assertSucceeds(bobDb.collection("streams").doc("s1").collection("guests").doc(BOB_UID).set({
    guestUid: BOB_UID,
    hostUid: ALICE_UID,
    displayName: "Bob",
    slotIndex: 1,
    status: "REQUESTED",
    micOn: true,
    cameraOn: false,
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("streams").doc("s1").collection("guests").doc(BOB_UID).update({
    status: "JOINED",
    updatedAt: nowPast(),
  }));

  // Gift event validates totalCost == unitCost * quantity
  await assertSucceeds(bobDb.collection("streams").doc("s1").collection("giftEvents").doc("g1").set({
    senderUid: BOB_UID,
    senderName: "Bob",
    receiverUid: ALICE_UID,
    giftId: "rose",
    giftName: "Gül",
    giftEmoji: "🌹",
    quantity: 3,
    unitCost: 10,
    totalCost: 30,
    rarity: "COMMON",
    createdAt: ts,
  }));
  await assertFails(bobDb.collection("streams").doc("s1").collection("giftEvents").doc("g2").set({
    senderUid: BOB_UID,
    senderName: "Bob",
    receiverUid: ALICE_UID,
    giftId: "dragon",
    giftName: "Ejderha",
    quantity: 1,
    unitCost: 5000,
    totalCost: 1, // tampered cost
    rarity: "LEGENDARY",
    createdAt: ts,
  }));

  // Tampered future timestamp rejected
  await assertFails(aliceDb.collection("streams").doc("s_future").set({
    hostUid: ALICE_UID,
    hostName: "Alice",
    title: "Future",
    category: "Sohbet",
    status: "LIVE",
    viewerCount: 1,
    likeCount: 0,
    giftPoints: 0,
    guestCount: 0,
    pkActive: false,
    createdAt: new Date(Date.now() + 60000),
    updatedAt: new Date(Date.now() + 60000),
  }));
});
