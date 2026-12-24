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
const CHARLIE_UID = "charlie_789";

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

test("Unauthenticated users cannot read or write any omegame collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("counters").doc("accounts").get());
  await assertFails(db.collection("communities").doc("game_42").collection("posts").get());
  await assertFails(db.collection("players").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("wishlist").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("claimed").doc("g1").set({
      userId: ALICE_UID,
      giveawayId: "g1",
      title: "Hacked Freebie",
      platforms: "PC",
      worthUsd: 29.99,
      claimUrl: "https://example.com",
      claimedAt: past,
    })
  );
});

test("Sequential account counter enforces monotonic +1 allocation starting at #0", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const counterRef = aliceDb.collection("counters").doc("accounts");

  // First user cannot start at 5
  await assertFails(counterRef.set({ nextNumber: 5, updatedAt: past }));
  // First user sets nextNumber = 1 (claims #0)
  await assertSucceeds(counterRef.set({ nextNumber: 1, updatedAt: past }));

  // Next user must increment strictly by +1
  const bobCounter = bobDb.collection("counters").doc("accounts");
  await assertFails(bobCounter.update({ nextNumber: 1, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobCounter.update({ nextNumber: 3, updatedAt: new Date(Date.now() - 1000) }));
  await assertSucceeds(bobCounter.update({ nextNumber: 2, updatedAt: new Date(Date.now() - 1000) }));

  // List and delete denied
  await assertFails(aliceDb.collection("counters").get());
  await assertFails(counterRef.delete());
});

test("Owner can create & update profile with sequential accountId and accountNumber", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      displayName: "Alex Gamer",
      accountNumber: 0,
      accountId: "000000000",
      email: "alex@example.com",
      preferredRegion: "USD",
      totalSavedUsd: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject negative accountNumber
  await assertFails(
    profileRef.update({
      accountNumber: -1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject accountId with non-digits
  await assertFails(
    profileRef.update({
      accountId: "000000000abc",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Accept updated sequential 9-digit accountId
  await assertSucceeds(
    profileRef.update({
      accountNumber: 1,
      accountId: "000000001",
      preferredRegion: "EUR",
      totalSavedUsd: 29.99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijack" })
  );
});

test("Per-game community posts allow signed-in reads and author-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);
  const postRef = aliceDb.collection("communities").doc("game_42").collection("posts").doc("post_1");

  await assertSucceeds(
    postRef.set({
      gameId: "game_42",
      authorId: ALICE_UID,
      authorName: "Alex Gamer",
      authorAccountId: "000000000",
      platform: "PC",
      tag: "LFG",
      message: "Anyone running co-op tonight?",
      createdAt: past,
    })
  );

  // Bob can read posts
  await assertSucceeds(bobDb.collection("communities").doc("game_42").collection("posts").get());

  // Bob cannot spoof Alice's authorId or delete Alice's post
  await assertFails(
    bobDb.collection("communities").doc("game_42").collection("posts").doc("post_spoof").set({
      gameId: "game_42",
      authorId: ALICE_UID,
      authorName: "Spoof",
      authorAccountId: "000000001",
      platform: "PC",
      tag: "LFG",
      message: "Fake post",
      createdAt: past,
    })
  );
  await assertFails(bobDb.collection("communities").doc("game_42").collection("posts").doc("post_1").delete());

  // Updates are immutable
  await assertFails(postRef.update({ message: "Edited" }));

  // Author can delete own post
  await assertSucceeds(postRef.delete());
});

test("Public player cards reject email PII and enforce owner writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);

  // Reject PII field
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alex Gamer",
      accountId: "000000000",
      email: "leak@example.com",
      preferredPlatform: "PC",
      availableToPlay: true,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alex Gamer",
      accountId: "000000000",
      accountNumber: 0,
      preferredPlatform: "PC",
      lookingForGameId: "game_42",
      lookingForGameTitle: "Hades II",
      statusNote: "Chill co-op runs",
      availableToPlay: true,
      updatedAt: past,
    })
  );

  // Bob can query active players for random matching
  await assertSucceeds(bobDb.collection("players").where("availableToPlay", "==", true).get());
  // Bob cannot modify Alice's card
  await assertFails(
    bobDb.collection("players").doc(ALICE_UID).update({ availableToPlay: false, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Friendships enforce participant scoping, recipient accept, and non-participant denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 3000);
  const pairId = `${ALICE_UID}_${BOB_UID}`;

  const reqRef = aliceDb.collection("friendships").doc(pairId);
  await assertSucceeds(
    reqRef.set({
      participants: [ALICE_UID, BOB_UID],
      requesterId: ALICE_UID,
      recipientId: BOB_UID,
      requesterName: "Alex Gamer",
      recipientName: "Bob Player",
      requesterAccountId: "000000000",
      recipientAccountId: "000000001",
      status: "pending",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Participants can list via array-contains
  await assertSucceeds(
    aliceDb.collection("friendships").where("participants", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("friendships").where("participants", "array-contains", BOB_UID).get()
  );

  // Requester cannot self-accept
  await assertFails(reqRef.update({ status: "accepted", updatedAt: new Date(Date.now() - 1000) }));

  // Charlie cannot read, accept, or delete
  await assertFails(charlieDb.collection("friendships").doc(pairId).get());
  await assertFails(charlieDb.collection("friendships").doc(pairId).delete());

  // Recipient can accept
  await assertSucceeds(
    bobDb.collection("friendships").doc(pairId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Either participant can remove friendship
  await assertSucceeds(reqRef.delete());
});

test("Wishlist create, partial note update, list query, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const wishCol = aliceDb.collection("users").doc(ALICE_UID).collection("wishlist");

  await assertSucceeds(wishCol.get());
  await assertSucceeds(
    wishCol.doc("game_42").set({
      userId: ALICE_UID,
      gameId: "game_42",
      title: "Hades II",
      storeName: "Steam",
      platform: "PC",
      salePrice: 23.99,
      normalPrice: 29.99,
      cheapestEver: 20.99,
      savingsPct: 20.0,
      metacriticScore: 93,
      steamRatingPct: 95,
      personalNote: "Wait for winter sale under $20",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    wishCol.doc("game_42").update({
      personalNote: "Buy at 35% off!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
});

test("Alerts and Claimed giveaways enforce owner scope and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  const alertRef = aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_1");
  await assertSucceeds(
    alertRef.set({
      userId: ALICE_UID,
      gameId: "game_42",
      gameTitle: "Hades II",
      targetPriceUsd: 19.99,
      minDiscountPercent: 50,
      notifyOnFree: true,
      enabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alertRef.update({ enabled: false, updatedAt: new Date(Date.now() - 500) })
  );

  const claimRef = aliceDb.collection("users").doc(ALICE_UID).collection("claimed").doc("gp_1234");
  await assertSucceeds(
    claimRef.set({
      userId: ALICE_UID,
      giveawayId: "gp_1234",
      title: "Control Ultimate Edition",
      platforms: "PC, Epic Games Store",
      type: "Game",
      worthUsd: 39.99,
      claimUrl: "https://www.gamerpower.com/open/control",
      claimedAt: past,
    })
  );
  await assertFails(claimRef.update({ worthUsd: 999.99 }));
  await assertSucceeds(claimRef.delete());
});

test("Coin wallet, theme customization, ad-free status, and immutable coinLedger enforce bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      displayName: "Alex Gamer",
      accountNumber: 0,
      accountId: "000000000",
      preferredRegion: "USD",
      totalSavedUsd: 0,
      coinBalance: 0,
      totalAdsWatched: 0,
      adFree: false,
      adFreePlan: "none",
      activeThemeId: "mint",
      unlockedThemes: ["mint", "steel", "slate_light"],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid ad reward update, daily streak, boost, cosmetic, and new theme unlock
  await assertSucceeds(
    profileRef.update({
      coinBalance: 250,
      totalAdsWatched: 5,
      dailyAdsWatched: 3,
      lastAdDayKey: "2026-12-24",
      claimedMilestones: ["daily_3", "ads_5"],
      unlockedItems: ["badge_starter", "title_player", "frame_default", "badge_hunter"],
      equippedBadgeId: "badge_hunter",
      equippedFrameId: "frame_mint",
      equippedTitle: "Bargain Pro",
      doubleCoinsUntilEpoch: Date.now() + 86400000,
      spotlightUntilEpoch: Date.now() + 604800000,
      aiBoostCredits: 3,
      activeThemeId: "cobalt",
      adFree: true,
      adFreePlan: "coin_30d",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative coins or invalid theme
  await assertFails(profileRef.update({ coinBalance: -5, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(profileRef.update({ activeThemeId: "neon_rainbow", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(profileRef.update({ aiBoostCredits: -1, updatedAt: new Date(Date.now() - 500) }));

  // Immutable coin ledger entries
  const entryRef = profileRef.collection("coinLedger").doc("entry_1");
  await assertSucceeds(
    entryRef.set({
      userId: ALICE_UID,
      type: "ad_reward",
      amount: 25,
      description: "Watched sponsored ad",
      createdAt: past,
    })
  );
  await assertSucceeds(
    profileRef.collection("coinLedger").doc("entry_2").set({
      userId: ALICE_UID,
      type: "milestone_bonus",
      amount: 50,
      description: "Claimed milestone: First 5 Ads",
      createdAt: past,
    })
  );
  await assertSucceeds(
    profileRef.collection("coinLedger").doc("entry_3").set({
      userId: ALICE_UID,
      type: "crate_reward",
      amount: 100,
      description: "Mystery Crate: +100 Coins",
      createdAt: past,
    })
  );
  await assertFails(entryRef.update({ amount: 500 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("coinLedger").get());
});

test("Public group chat supports discovery, join, messaging, leave, and creator delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const roomRef = aliceDb.collection("chatRooms").doc("general_lounge");

  await assertSucceeds(
    roomRef.set({
      roomType: "group",
      name: "General Lounge",
      description: "All omegame players",
      gameTag: "All Games",
      isPublic: true,
      memberIds: [ALICE_UID],
      createdBy: ALICE_UID,
      createdByName: "Alice",
      createdByAccountId: "000000000",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can discover public groups
  await assertSucceeds(bobDb.collection("chatRooms").where("isPublic", "==", true).get());

  // Bob joins public group
  const bobRoomRef = bobDb.collection("chatRooms").doc("general_lounge");
  await assertSucceeds(
    bobRoomRef.update({
      memberIds: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Bob posts a message and updates preview
  const msgRef = bobRoomRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      roomId: "general_lounge",
      senderId: BOB_UID,
      senderName: "Bob",
      senderAccountId: "000000001",
      text: "Hey everyone! Ready for co-op?",
      createdAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    bobRoomRef.update({
      lastMessageText: "Hey everyone! Ready for co-op?",
      lastSenderName: "Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Message immutability & sender-only delete
  await assertFails(msgRef.update({ text: "Tampered" }));
  await assertFails(aliceDb.collection("chatRooms").doc("general_lounge").collection("messages").doc("msg_1").delete());

  // Bob cannot spoof Alice as sender
  await assertFails(
    bobRoomRef.collection("messages").doc("msg_spoof").set({
      roomId: "general_lounge",
      senderId: ALICE_UID,
      senderName: "Alice",
      senderAccountId: "000000000",
      text: "Spoof",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob leaves group
  await assertSucceeds(
    bobRoomRef.update({
      memberIds: [ALICE_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-creator cannot delete group
  await assertFails(bobRoomRef.delete());
  // Creator can delete group
  await assertSucceeds(roomRef.delete());
});

test("Private 1-on-1 DM and private group strictly isolate non-members", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 4000);
  const dmId = `dm_${ALICE_UID}_${BOB_UID}`;

  // Reject private room marked public
  await assertFails(
    aliceDb.collection("chatRooms").doc(dmId).set({
      roomType: "private",
      name: "Alice & Bob",
      isPublic: true,
      memberIds: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID,
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid private DM creation
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc(dmId).set({
      roomType: "private",
      name: "Alice & Bob",
      isPublic: false,
      memberIds: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID,
      createdByName: "Alice",
      createdByAccountId: "000000000",
      peerId: BOB_UID,
      peerName: "Bob",
      peerAccountId: "000000001",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Both participants can read/write DM messages
  await assertSucceeds(
    bobDb.collection("chatRooms").doc(dmId).collection("messages").doc("dm_msg_1").set({
      roomId: dmId,
      senderId: BOB_UID,
      senderName: "Bob",
      senderAccountId: "000000001",
      text: "Private invite code inside!",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("chatRooms").doc(dmId).collection("messages").get());
  await assertSucceeds(bobDb.collection("chatRooms").where("memberIds", "array-contains", BOB_UID).get());

  // Charlie is strictly denied read, message read, message write, join, and delete
  await assertFails(charlieDb.collection("chatRooms").doc(dmId).get());
  await assertFails(charlieDb.collection("chatRooms").doc(dmId).collection("messages").get());
  await assertFails(
    charlieDb.collection("chatRooms").doc(dmId).collection("messages").doc("snoop").set({
      roomId: dmId,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      senderAccountId: "000000002",
      text: "Sneak in",
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(charlieDb.collection("chatRooms").doc(dmId).delete());

  // Private group denies non-member join/read
  const privGroupRef = aliceDb.collection("chatRooms").doc("secret_squad");
  await assertSucceeds(
    privGroupRef.set({
      roomType: "group",
      name: "Secret Squad",
      isPublic: false,
      memberIds: [ALICE_UID],
      createdBy: ALICE_UID,
      createdByName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(charlieDb.collection("chatRooms").doc("secret_squad").get());
  await assertFails(
    charlieDb.collection("chatRooms").doc("secret_squad").update({
      memberIds: [ALICE_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Creator can invite Bob
  await assertSucceeds(
    privGroupRef.update({
      name: "Secret Squad",
      description: "Friends only",
      gameTag: "Squad",
      memberIds: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(bobDb.collection("chatRooms").doc("secret_squad").get());
});

