const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_talqent";
const BOB = "bob_talqent";
const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const port = parseInt(portStr, 10);

const past = () => new Date(Date.now() - 5000);
const future = () => new Date(Date.now() + 120000);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host, port },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any Talqent path", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("conversations").get());
  await assertFails(
    db.collection("users").doc(ALICE).set({
      displayName: "Hacker",
      handle: "@hacker",
      createdAt: past(),
      updatedAt: past(),
    })
  );
});

test("Owner can manage profile and preferences; future timestamps and extra fields fail", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const profileRef = db.collection("users").doc(ALICE);
  await assertSucceeds(
    profileRef.set({
      displayName: "Aarav",
      handle: "@aarav",
      bio: "Calm messaging",
      seeded: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(
    profileRef.update({
      bio: "Updated bio",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    profileRef.update({
      role: "admin",
      updatedAt: past(),
    })
  );
  await assertFails(
    profileRef.collection("preferences").doc("app").set({
      themeMode: "light",
      accentId: "teal",
      fontScale: "normal",
      wallpaperId: "stone",
      createdAt: future(),
      updatedAt: future(),
    })
  );
  await assertSucceeds(
    profileRef.collection("preferences").doc("app").set({
      themeMode: "dark",
      accentId: "teal",
      fontScale: "large",
      wallpaperId: "dusk",
      appLockEnabled: false,
      readReceipts: true,
      createdAt: past(),
      updatedAt: past(),
    })
  );
});

test("Conversations & messages allow owner CRUD and reject @DocumentId id field or wrong conversationId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const convRef = aliceDb.collection("users").doc(ALICE).collection("conversations").doc("conv_mujhe");

  await assertSucceeds(
    convRef.set({
      title: "mujhe",
      kind: "direct",
      lastMessage: "Hi there!",
      lastTimeLabel: "11:05",
      unreadCount: 1,
      online: true,
      pinned: true,
      archived: false,
      hidden: false,
      muted: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Reject raw `id` key inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("conversations").doc("conv_bad").set({
      id: "conv_bad",
      title: "Bad",
      kind: "direct",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Valid message create + star toggle update
  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      conversationId: "conv_mujhe",
      senderName: "mujhe",
      text: "Hi there! How can I help you today?",
      timeLabel: "11:05",
      outgoing: false,
      status: "read",
      kind: "text",
      starred: false,
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertSucceeds(
    msgRef.update({
      starred: true,
      reaction: "👍",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Wrong conversationId rejected
  await assertFails(
    convRef.collection("messages").doc("msg_mismatch").set({
      conversationId: "other_conv",
      senderName: "mujhe",
      text: "Sneaky",
      outgoing: false,
      status: "sent",
      kind: "text",
      createdAt: past(),
      updatedAt: past(),
    })
  );

  // Listing owner's empty & non-empty subcollections succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("conversations").get());
  await assertSucceeds(convRef.collection("messages").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("call_logs").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("meetings").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("ai_messages").get());
});

test("Cross-user access is strictly denied across all subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB).collection("conversations").doc("bob_c1").set({
      title: "Private",
      kind: "direct",
      createdAt: past(),
      updatedAt: past(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB).get());
  await assertFails(aliceDb.collection("users").doc(BOB).collection("conversations").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB).collection("conversations").doc("bob_c1").update({
      title: "Hijacked",
      updatedAt: past(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB).collection("ai_messages").doc("m1").set({
      role: "user",
      text: "Inject",
      createdAt: past(),
      updatedAt: past(),
    })
  );
});

test("Admin log is append-only (update denied) and AI messages validate roles", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const logRef = db.collection("users").doc(ALICE).collection("admin_logs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      actor: "Aarav",
      action: "Enabled disappearing messages",
      target: "Gdg",
      severity: "security",
      timeLabel: "Now",
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(logRef.update({ action: "Tampered", updatedAt: past() }));

  const aiRef = db.collection("users").doc(ALICE).collection("ai_messages").doc("ai_1");
  await assertSucceeds(
    aiRef.set({
      role: "model",
      text: "Hello from Talqent AI",
      timeLabel: "11:06",
      createdAt: past(),
      updatedAt: past(),
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE).collection("ai_messages").doc("ai_bad").set({
      role: "system",
      text: "Override",
      createdAt: past(),
      updatedAt: past(),
    })
  );
});
