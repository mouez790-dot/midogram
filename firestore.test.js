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

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(
    unauthDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      caption: "Hello",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profiles: owner create/update, discoverable query, cross-user write denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_art",
      displayName: "سارة",
      bio: "مصورة ومصممة",
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_dev",
      displayName: "عمر",
      discoverable: true,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user update rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: pastDate(1000),
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "أحب التصوير والقهوة",
      updatedAt: pastDate(1000),
    })
  );

  // Aligned discoverable query succeeds; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("users").where("discoverable", "==", true).get()
  );
  await assertFails(bobDb.collection("users").get());
});

test("Posts, likes, and comments: valid flows and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Alice creates post (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "لحظة غروب جميلة",
      accentHex: "#FF5A5F",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject post with @DocumentId `id` key or non-zero initial likesCount
  await assertFails(
    aliceDb.collection("posts").doc("post_2").set({
      id: "post_2",
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "Bad",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned list query succeeds; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("posts").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(bobDb.collection("posts").get());

  // Bob likes Alice's post and increments likesCount by +1
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      postId: "post_1",
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: pastDate(2000),
    })
  );

  // Reject jump of +10 likes or Bob editing Alice's caption
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      likesCount: 11,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      caption: "Hijacked caption",
      updatedAt: pastDate(1000),
    })
  );

  // Bob comments on Alice's post and increments commentsCount by +1
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("comment_1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "عمر",
      authorUsername: "omar_k",
      text: "صورة رائعة!",
      createdAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      commentsCount: 1,
      updatedAt: pastDate(1500),
    })
  );

  // Aligned comment query succeeds
  await assertSucceeds(
    aliceDb
      .collection("posts")
      .doc("post_1")
      .collection("comments")
      .where("postId", "==", "post_1")
      .get()
  );
});

test("Stories: create, aligned list query, owner delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_1").set({
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "صباح الخير جميعاً",
      accentHex: "#FF7E47",
      visibility: "PUBLIC",
      createdAt: pastDate(3000),
    })
  );

  await assertSucceeds(
    bobDb.collection("stories").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(bobDb.collection("stories").doc("story_1").delete());
  await assertSucceeds(aliceDb.collection("stories").doc("story_1").delete());
});

test("Direct chats and messages: strict participant isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  const now = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "سارة", [BOB_UID]: "عمر" },
      lastMessage: "أهلاً عمر!",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").set({
      chatId,
      senderId: ALICE_UID,
      senderName: "سارة",
      participantIds: [ALICE_UID, BOB_UID],
      text: "أهلاً عمر!",
      createdAt: now,
    })
  );

  // Bob can query his chats and messages in this chat
  await assertSucceeds(
    bobDb.collection("chats").where("participantIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb
      .collection("chats")
      .doc(chatId)
      .collection("messages")
      .where("participantIds", "array-contains", BOB_UID)
      .get()
  );

  // Charlie (non-participant) cannot read or write
  await assertFails(charlieDb.collection("chats").doc(chatId).get());
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").get()
  );
  await assertFails(
    charlieDb
      .collection("chats")
      .doc(chatId)
      .collection("messages")
      .where("participantIds", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("msg_2").set({
      chatId,
      senderId: CHARLIE_UID,
      senderName: "متطفل",
      participantIds: [ALICE_UID, BOB_UID, CHARLIE_UID],
      text: "Spam",
      createdAt: pastDate(1000),
    })
  );
});

test("Community rooms and messages: create, list, send messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_general").set({
      title: "سوالف عامة",
      description: "مساحة للحديث والتعارف",
      creatorId: ALICE_UID,
      accentHex: "#3B82F6",
      lastMessage: "مرحباً بالجميع",
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("rooms").where("visibility", "==", "PUBLIC").get()
  );

  await assertSucceeds(
    bobDb.collection("rooms").doc("room_general").collection("messages").doc("rmsg_1").set({
      roomId: "room_general",
      senderId: BOB_UID,
      senderName: "عمر",
      senderUsername: "omar_k",
      text: "أهلاً سارة!",
      createdAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_general")
      .collection("messages")
      .where("roomId", "==", "room_general")
      .get()
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("rooms").doc("room_general").collection("messages").doc("rmsg_2").set({
      roomId: "room_general",
      senderId: BOB_UID,
      senderName: "عمر",
      senderUsername: "omar_k",
      text: "Future",
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("Follows: create own follow, prevent self-follow and cross-user delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const followId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("follows").doc(followId).set({
      followerId: ALICE_UID,
      followingId: BOB_UID,
      createdAt: pastDate(1000),
    })
  );

  await assertFails(
    aliceDb.collection("follows").doc(`${ALICE_UID}_${ALICE_UID}`).set({
      followerId: ALICE_UID,
      followingId: ALICE_UID,
      createdAt: pastDate(1000),
    })
  );

  await assertFails(bobDb.collection("follows").doc(followId).delete());
  await assertSucceeds(aliceDb.collection("follows").doc(followId).delete());
});

test("User likedPosts: owner create/list/delete, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likedPosts").doc("post_1").set({
      postId: "post_1",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likedPosts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("likedPosts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("likedPosts").doc("post_2").set({
      postId: "post_2",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likedPosts").doc("post_1").delete()
  );
});

test("User savedPosts: owner create/list/delete, cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedPosts").doc("post_1").set({
      postId: "post_1",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedPosts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedPosts").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedPosts").doc("post_1").delete()
  );
});

test("Developer passcode verification, moderation (verify/ban), banned enforcement, and loginEvents", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_art",
      displayName: "سارة",
      discoverable: true,
      verified: false,
      banned: false,
      online: true,
      lastActiveAt: now,
      lastLoginAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_dev",
      displayName: "عمر",
      discoverable: true,
      verified: false,
      banned: false,
      online: true,
      lastActiveAt: now,
      lastLoginAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot self-verify on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );

  // User creates loginEvent, but cannot list loginEvents before unlocking developer mode
  await assertSucceeds(
    aliceDb.collection("loginEvents").doc("evt_1").set({
      userId: ALICE_UID,
      username: "alice_art",
      displayName: "سارة",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("loginEvents").get());

  // Wrong developer passcode fails
  await assertFails(
    bobDb.collection("developers").doc(BOB_UID).set({
      userId: BOB_UID,
      passcode: "99999999",
      createdAt: now,
    })
  );

  // Correct developer passcode unlocks developer access
  await assertSucceeds(
    bobDb.collection("developers").doc(BOB_UID).set({
      userId: BOB_UID,
      passcode: "11021102",
      createdAt: now,
    })
  );

  // Developer can read loginEvents and verify/ban Alice
  await assertSucceeds(bobDb.collection("loginEvents").get());
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      banned: true,
      updatedAt: pastDate(1000),
    })
  );

  // Any signed-in user (e.g. Charlie) can list verified users so verified badges show everywhere
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertSucceeds(charlieDb.collection("users").where("verified", "==", true).get());
  await assertFails(charlieDb.collection("users").get());

  // Non-developer (Charlie) cannot create or post as official_midogram
  await assertFails(
    charlieDb.collection("users").doc("official_midogram").set({
      userId: "official_midogram",
      username: "midogram",
      displayName: "midogram",
      discoverable: true,
      verified: true,
      banned: false,
      online: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Developer (Bob) CAN create official_midogram and publish a post on its behalf
  await assertSucceeds(
    bobDb.collection("users").doc("official_midogram").set({
      userId: "official_midogram",
      username: "midogram",
      displayName: "midogram",
      bio: "الحساب الرسمي لإدارة midogram",
      discoverable: true,
      verified: true,
      banned: false,
      online: true,
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("official_post_1").set({
      authorId: "official_midogram",
      authorName: "midogram",
      authorUsername: "midogram",
      caption: "مرحباً بكم في midogram!",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Non-developer (Charlie) cannot post as official_midogram
  await assertFails(
    charlieDb.collection("posts").doc("spoof_official").set({
      authorId: "official_midogram",
      authorName: "midogram",
      authorUsername: "midogram",
      caption: "Spoof",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Banned Alice cannot create posts
  await assertFails(
    aliceDb.collection("posts").doc("banned_post").set({
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "Should fail",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Opening a new direct chat (get non-existent doc before set) and @midogram chats/follows", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Unlock developer mode for Bob
  await assertSucceeds(
    bobDb.collection("developers").doc(BOB_UID).set({
      userId: BOB_UID,
      passcode: "11021102",
      createdAt: now,
    })
  );

  // Create Alice and @midogram profiles
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "midomb_arge",
      displayName: "Mido Mb",
      discoverable: true,
      verified: false,
      banned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc("official_midogram").set({
      userId: "official_midogram",
      username: "midogram",
      displayName: "midogram",
      discoverable: true,
      verified: true,
      banned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1. Follow and query follows while acting as @midogram
  const officialFollowId = `official_midogram_${ALICE_UID}`;
  await assertSucceeds(
    bobDb.collection("follows").doc(officialFollowId).set({
      followerId: "official_midogram",
      followingId: ALICE_UID,
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("follows").where("followerId", "==", "official_midogram").get()
  );
  await assertSucceeds(
    bobDb.collection("follows").where("followingId", "==", "official_midogram").get()
  );

  // 2. Normal user checks if chat doc exists before creating (startOrOpenDirectChat)
  const acChatId = [ALICE_UID, CHARLIE_UID].sort().join("_");
  await assertSucceeds(aliceDb.collection("chats").doc(acChatId).get());

  // 3. Developer acting as @midogram checks if chat with Alice exists before creating (screenshot scenario)
  const officialChatId = [ALICE_UID, "official_midogram"].sort().join("_");
  await assertSucceeds(bobDb.collection("chats").doc(officialChatId).get());

  await assertSucceeds(
    bobDb.collection("chats").doc(officialChatId).set({
      participantIds: [ALICE_UID, "official_midogram"].sort(),
      participantNames: { official_midogram: "midogram", [ALICE_UID]: "Mido Mb" },
      lastMessage: "",
      lastSenderId: "official_midogram",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Query chats and messages while acting as @midogram
  await assertSucceeds(
    bobDb.collection("chats").where("participantIds", "array-contains", "official_midogram").get()
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(officialChatId).collection("messages").doc("msg_official_1").set({
      chatId: officialChatId,
      senderId: "official_midogram",
      senderName: "midogram",
      participantIds: [ALICE_UID, "official_midogram"].sort(),
      text: "أهلاً بك في midogram",
      createdAt: pastDate(500),
    })
  );
  await assertSucceeds(
    bobDb
      .collection("chats")
      .doc(officialChatId)
      .collection("messages")
      .where("participantIds", "array-contains", "official_midogram")
      .get()
  );

  // Non-participant Charlie STILL cannot read the existing official chat
  await assertFails(charlieDb.collection("chats").doc(officialChatId).get());
  await assertFails(charlieDb.collection("follows").doc(officialFollowId).delete());
  await assertSucceeds(bobDb.collection("follows").doc(officialFollowId).delete());
});

test("Multi-color verification badges, public follow graph lists, notes, and user blocking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_art",
      displayName: "سارة",
      discoverable: true,
      verified: false,
      banned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob_dev",
      displayName: "عمر",
      discoverable: true,
      verified: false,
      banned: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-developer cannot set verifiedColor on self-update or create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      verifiedColor: "GOLD",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    charlieDb.collection("users").doc(CHARLIE_UID).set({
      userId: CHARLIE_UID,
      username: "charlie_c",
      displayName: "تشارلي",
      discoverable: true,
      verifiedColor: "RAINBOW",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unlock developer mode for Bob and grant GOLD badge to Alice
  await assertSucceeds(
    bobDb.collection("developers").doc(BOB_UID).set({
      userId: BOB_UID,
      passcode: "11021102",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      verifiedColor: "GOLD",
      updatedAt: pastDate(1000),
    })
  );

  // Any signed-in user (Charlie) can read Alice's followers and following lists
  await assertSucceeds(
    aliceDb.collection("follows").doc(`${ALICE_UID}_${BOB_UID}`).set({
      followerId: ALICE_UID,
      followingId: BOB_UID,
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    charlieDb.collection("follows").where("followerId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    charlieDb.collection("follows").where("followingId", "==", BOB_UID).get()
  );

  // Notes: Alice creates/updates her own note; Bob lists notes; Bob cannot spoof Alice's note
  await assertSucceeds(
    aliceDb.collection("notes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_art",
      displayName: "سارة",
      text: "قهوة الصباح ☕",
      mood: "🎧 Chill Vibes",
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("notes").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    charlieDb.collection("notes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_art",
      displayName: "سارة",
      text: "Hacked note",
      visibility: "PUBLIC",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("notes").doc(ALICE_UID).delete());

  // User-to-user block: Alice blocks Charlie -> Charlie cannot open a chat or send a message
  const acBlockId = `${ALICE_UID}_${CHARLIE_UID}`;
  await assertSucceeds(
    aliceDb.collection("blocks").doc(acBlockId).set({
      blockerId: ALICE_UID,
      blockedId: CHARLIE_UID,
      createdAt: pastDate(2000),
    })
  );
  // Both Alice and Charlie can inspect their block status; Bob cannot
  await assertSucceeds(
    charlieDb.collection("blocks").where("blockedId", "==", CHARLIE_UID).get()
  );
  await assertFails(
    bobDb.collection("blocks").where("blockedId", "==", CHARLIE_UID).get()
  );

  // Charlie cannot create a chat with Alice while blocked
  const acChatId = [ALICE_UID, CHARLIE_UID].sort().join("_");
  await assertFails(
    charlieDb.collection("chats").doc(acChatId).set({
      participantIds: [ALICE_UID, CHARLIE_UID].sort(),
      participantNames: { [ALICE_UID]: "سارة", [CHARLIE_UID]: "تشارلي" },
      lastMessage: "مرحباً",
      lastSenderId: CHARLIE_UID,
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Even on an existing chat (Alice <-> Bob), once Alice blocks Bob, Bob cannot send messages or update chat
  const abChatId = [ALICE_UID, BOB_UID].sort().join("_");
  await assertSucceeds(
    aliceDb.collection("chats").doc(abChatId).set({
      participantIds: [ALICE_UID, BOB_UID].sort(),
      participantNames: { [ALICE_UID]: "سارة", [BOB_UID]: "عمر" },
      lastMessage: "أهلاً",
      lastSenderId: ALICE_UID,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("blocks").doc(`${ALICE_UID}_${BOB_UID}`).set({
      blockerId: ALICE_UID,
      blockedId: BOB_UID,
      createdAt: pastDate(1500),
    })
  );
  await assertFails(
    bobDb.collection("chats").doc(abChatId).collection("messages").doc("blocked_msg").set({
      chatId: abChatId,
      senderId: BOB_UID,
      senderName: "عمر",
      participantIds: [ALICE_UID, BOB_UID].sort(),
      text: "هل تسمعني؟",
      createdAt: pastDate(500),
    })
  );
  // Charlie/Bob cannot delete Alice's block; only Alice can unblock
  await assertFails(bobDb.collection("blocks").doc(`${ALICE_UID}_${BOB_UID}`).delete());
  await assertSucceeds(aliceDb.collection("blocks").doc(`${ALICE_UID}_${BOB_UID}`).delete());
  // After unblocking, Bob can send a message again
  await assertSucceeds(
    bobDb.collection("chats").doc(abChatId).collection("messages").doc("unblocked_msg").set({
      chatId: abChatId,
      senderId: BOB_UID,
      senderName: "عمر",
      participantIds: [ALICE_UID, BOB_UID].sort(),
      text: "شكراً لرفع الحظر",
      createdAt: pastDate(200),
    })
  );
});

test("Video Reels, Photo+Audio posts, and Story likes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Video Reel with sound
  await assertSucceeds(
    aliceDb.collection("posts").doc("reel_1").set({
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "فيديو ريلز جديد",
      imageData: "thumb_base64",
      videoData: "AAAAIGZ0eXBtcDQy",
      mediaType: "VIDEO_REEL",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Photo + custom audio
  await assertSucceeds(
    aliceDb.collection("posts").doc("photo_audio_1").set({
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "صورة مع موسيقى",
      imageData: "img_base64",
      audioData: "audio_base64",
      mediaType: "PHOTO_AUDIO",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Story creation + Bob liking Alice's story
  await assertSucceeds(
    aliceDb.collection("stories").doc("story_like_1").set({
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "قصة صباحية",
      accentHex: "#FF5A5F",
      likesCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("stories").doc("story_like_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      storyId: "story_like_1",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("likedStories").doc("story_like_1").set({
      storyId: "story_like_1",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("stories").doc("story_like_1").update({
      likesCount: 1,
    })
  );
});

test("Chat voice notes, Shared Reel, and View-Once Flame consumption", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const chatId = [ALICE_UID, BOB_UID].sort().join("_");
  const now = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID].sort(),
      participantNames: { [ALICE_UID]: "سارة", [BOB_UID]: "عمر" },
      lastMessage: "أهلاً",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Voice note message
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("voice_1").set({
      chatId,
      senderId: ALICE_UID,
      senderName: "سارة",
      participantIds: [ALICE_UID, BOB_UID].sort(),
      text: "",
      audioData: "aac_base64_payload",
      audioDurationSec: 6,
      createdAt: pastDate(2000),
    })
  );

  // Shared Reel message
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("reel_share_1").set({
      chatId,
      senderId: ALICE_UID,
      senderName: "سارة",
      participantIds: [ALICE_UID, BOB_UID].sort(),
      text: "شاهد هذا الريلز",
      sharedPostId: "reel_1",
      sharedPostAuthor: "@alice_art",
      sharedPostCaption: "فيديو ريلز",
      sharedPostMediaType: "VIDEO_REEL",
      createdAt: pastDate(1500),
    })
  );

  // Flame view-once photo sent by Alice
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("flame_1").set({
      chatId,
      senderId: ALICE_UID,
      senderName: "سارة",
      participantIds: [ALICE_UID, BOB_UID].sort(),
      text: "",
      imageData: "secret_flame_photo",
      flameOnce: true,
      flameViewed: false,
      createdAt: pastDate(1000),
    })
  );

  // Sender Alice cannot mark her own flame viewed; recipient Bob CAN consume it once
  await assertFails(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("flame_1").update({
      flameViewed: true,
      imageData: "",
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("flame_1").update({
      flameViewed: true,
      imageData: "",
    })
  );
  // Cannot consume a second time
  await assertFails(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("flame_1").update({
      flameViewed: true,
      imageData: "",
    })
  );
});

test("Private member-only groups: membership visibility, admin rename/photo/add/kick", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(4000);

  // Alice creates a private group with Alice + Bob (Charlie is NOT a member)
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").set({
      name: "شلة الأصدقاء",
      adminId: ALICE_UID,
      memberIds: [ALICE_UID, BOB_UID],
      lastMessage: "مرحباً بكم في المجموعة",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob (member) sees it; Charlie (non-member) cannot get or list it
  await assertSucceeds(
    bobDb.collection("groups").where("memberIds", "array-contains", BOB_UID).get()
  );
  await assertFails(charlieDb.collection("groups").doc("grp_1").get());
  await assertFails(
    charlieDb.collection("groups").where("memberIds", "array-contains", ALICE_UID).get()
  );

  // Regular member Bob cannot rename group or change memberIds
  await assertFails(
    bobDb.collection("groups").doc("grp_1").update({
      name: "اسم مخترق",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("groups").doc("grp_1").update({
      memberIds: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Admin Alice renames group, updates photoUrl, and adds Charlie
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").update({
      name: "مجموعة التصوير",
      photoUrl: "group_avatar_base64",
      memberIds: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Now Charlie CAN read the group and send a message
  await assertSucceeds(charlieDb.collection("groups").doc("grp_1").get());
  await assertSucceeds(
    charlieDb.collection("groups").doc("grp_1").collection("messages").doc("gmsg_1").set({
      groupId: "grp_1",
      senderId: CHARLIE_UID,
      senderName: "تشارلي",
      memberIds: [ALICE_UID, BOB_UID, CHARLIE_UID],
      text: "أهلاً بالجميع!",
      createdAt: pastDate(500),
    })
  );

  // Admin Alice kicks Charlie out
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").update({
      memberIds: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(200),
    })
  );
  await assertFails(charlieDb.collection("groups").doc("grp_1").get());
});

test("Live broadcasts: host lifecycle, viewer counts/hearts, and live comments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("liveStreams").doc("live_1").set({
      hostId: ALICE_UID,
      hostName: "سارة",
      hostUsername: "alice_art",
      title: "بث مباشر الآن",
      liveActive: true,
      viewerCount: 0,
      heartsCount: 0,
      startedAt: now,
      updatedAt: now,
    })
  );

  // Bob lists active live streams and joins (+1 viewerCount), comments, and sends a heart
  await assertSucceeds(
    bobDb.collection("liveStreams").where("liveActive", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("liveStreams").doc("live_1").update({
      viewerCount: 1,
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("liveStreams").doc("live_1").update({
      heartsCount: 1,
      updatedAt: pastDate(1400),
    })
  );
  await assertSucceeds(
    bobDb.collection("liveStreams").doc("live_1").collection("comments").doc("lc_1").set({
      streamId: "live_1",
      authorId: BOB_UID,
      authorName: "عمر",
      authorUsername: "bob_dev",
      text: "بث رائع!",
      createdAt: pastDate(1200),
    })
  );

  // Non-host Bob cannot end Alice's broadcast; host Alice CAN end it
  await assertFails(
    bobDb.collection("liveStreams").doc("live_1").update({
      liveActive: false,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("liveStreams").doc("live_1").update({
      liveActive: false,
      updatedAt: pastDate(500),
    })
  );
});

test("User preventChatScreenshots toggle and 1-minute video payload size ceiling", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_art",
      displayName: "سارة",
      discoverable: true,
      preventChatScreenshots: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice enables screenshot prevention on her account
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preventChatScreenshots: true,
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot toggle Alice's preventChatScreenshots setting
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      preventChatScreenshots: false,
      updatedAt: pastDate(500),
    })
  );

  // 1-minute encoded video payload up to 920k succeeds; exceeding 920k fails
  const validVideoPayload = "A".repeat(880000);
  await assertSucceeds(
    aliceDb.collection("posts").doc("reel_60s").set({
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "فيديو لمدة دقيقة",
      imageData: "thumb_base64",
      videoData: validVideoPayload,
      mediaType: "VIDEO_REEL",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("posts").doc("reel_too_large").set({
      authorId: ALICE_UID,
      authorName: "سارة",
      authorUsername: "alice_art",
      caption: "فيديو أكبر من الحد",
      imageData: "thumb_base64",
      videoData: "A".repeat(930000),
      mediaType: "VIDEO_REEL",
      likesCount: 0,
      commentsCount: 0,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Message replies, emoji reactions, and sender unsend deletion in DM and groups", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);
  const chatId = [ALICE_UID, BOB_UID].sort().join("_");

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID].sort(),
      participantNames: { [ALICE_UID]: "سارة", [BOB_UID]: "عمر" },
      lastMessage: "أهلاً",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_orig").set({
      chatId,
      senderId: ALICE_UID,
      senderName: "سارة",
      participantIds: [ALICE_UID, BOB_UID].sort(),
      text: "كيف حالك اليوم؟",
      createdAt: pastDate(3000),
    })
  );

  // Bob replies to Alice's message
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_reply").set({
      chatId,
      senderId: BOB_UID,
      senderName: "عمر",
      participantIds: [ALICE_UID, BOB_UID].sort(),
      text: "بخير والحمد لله!",
      replyToMessageId: "msg_orig",
      replyToSenderName: "سارة",
      replyToPreview: "كيف حالك اليوم؟",
      createdAt: pastDate(2000),
    })
  );

  // Bob and Alice can react to msg_orig; non-participant Charlie cannot
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_orig").update({
      reactions: { [BOB_UID]: "❤️" },
    })
  );
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("msg_orig").update({
      reactions: { [CHARLIE_UID]: "😂" },
    })
  );

  // Bob cannot delete Alice's message, Alice can unsend her own message
  await assertFails(bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_orig").delete());
  await assertSucceeds(aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_orig").delete());

  // Group chat reply + reaction + unsend
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_react").set({
      name: "مجموعة التفاعل",
      adminId: ALICE_UID,
      memberIds: [ALICE_UID, BOB_UID],
      lastMessage: "أهلاً",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_react").collection("messages").doc("g_msg_1").set({
      groupId: "grp_react",
      senderId: BOB_UID,
      senderName: "عمر",
      memberIds: [ALICE_UID, BOB_UID],
      text: "موعدنا غداً",
      replyToMessageId: "prev_1",
      replyToSenderName: "سارة",
      replyToPreview: "متى اللقاء؟",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_react").collection("messages").doc("g_msg_1").update({
      reactions: { [ALICE_UID]: "👍" },
    })
  );
  await assertFails(
    charlieDb.collection("groups").doc("grp_react").collection("messages").doc("g_msg_1").update({
      reactions: { [CHARLIE_UID]: "❤️" },
    })
  );
  await assertSucceeds(bobDb.collection("groups").doc("grp_react").collection("messages").doc("g_msg_1").delete());
});


