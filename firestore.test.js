const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function validUserProfile(uid) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    displayName: "Yılmaz",
    email: "yilmaz@example.com",
    eqPreset: "Türkçe Rap",
    eqBands: [6, 3, 0, 2, 4],
    bassBoost: 65,
    virtualizer: 40,
    crossfadeSeconds: 4,
    normalizeVolume: true,
    gaplessPlayback: true,
    audioQuality: "VERY_HIGH",
    autoVideoMode: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLikedTrack(videoId = "no1_track_01") {
  return {
    videoId,
    title: "Dünya Gül Bana",
    artist: "No.1",
    thumbnailUrl: "https://i.ytimg.com/vi/sample/hqdefault.jpg",
    durationLabel: "3:42",
    genre: "Türkçe Rap",
    createdAt: pastDate(3000),
  };
}

function validPlaylist() {
  const ts = pastDate(4000);
  return {
    name: "Gece Türkçe Rap",
    description: "No.1, Motive ve Şam seçkisi",
    coverStyle: "NEON_ISTANBUL",
    trackVideoIds: ["vid_1", "vid_2"],
    tracksSummary: [
      { videoId: "vid_1", title: "Dünya Gül Bana", artist: "No.1", thumbnailUrl: "", durationLabel: "3:42", genre: "Türkçe Rap" }
    ],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBlend(code = "YLM74K", creatorUid = ALICE_UID) {
  const ts = pastDate(4000);
  return {
    title: "Yılmaz x Arkadaş Blend",
    inviteCode: code,
    creatorUid,
    memberUids: [creatorUid],
    memberNames: ["Yılmaz"],
    compatibilityScore: 88,
    sharedTracks: [
      { videoId: "vid_1", title: "Dünya Gül Bana", artist: "No.1", thumbnailUrl: "", durationLabel: "3:42", genre: "Türkçe Rap" }
    ],
    joinOpen: true,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("blends").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("blends").doc("YLM74K").set(validBlend()));
});

test("User profile & audio settings: owner create/update succeeds, cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid partial equalizer update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      eqPreset: "Stüdyo",
      eqBands: [2, 1, 0, 1, 3],
      bassBoost: 50,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bassBoost: 70,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user PII read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bassBoost: 10, updatedAt: pastDate(500) }));
});

test("Liked tracks & playlists subcollections: owner CRUD & list succeed; cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likedTracks").doc("track_1").set(validLikedTrack("vid_no1"))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likedTracks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("likedTracks").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set(validPlaylist())
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").update({
      name: "Motive & Şam Gece",
      coverStyle: "CUSTOM_AI",
      coverAspectRatio: "1:1",
      coverResolution: "2K",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").get()
  );
});

test("Blend rooms: scoped list succeeds, unfiltered list fails, invite join & member update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("blends").doc("YLM74K").set(validBlend("YLM74K", ALICE_UID)));

  // Member scoped list succeeds; unfiltered list fails
  await assertSucceeds(
    aliceDb.collection("blends").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("blends").get());

  // Bob can fetch open blend by exact invite code and join it
  await assertSucceeds(bobDb.collection("blends").doc("YLM74K").get());
  await assertSucceeds(
    bobDb.collection("blends").doc("YLM74K").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Yılmaz", "Can"],
      compatibilityScore: 93,
      sharedTracks: [
        { videoId: "vid_1", title: "Dünya Gül Bana", artist: "No.1", thumbnailUrl: "", durationLabel: "3:42", genre: "Türkçe Rap" },
        { videoId: "vid_2", title: "10 MG", artist: "Motive", thumbnailUrl: "", durationLabel: "2:58", genre: "Türkçe Rap" }
      ],
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot delete Alice's blend or mutate creatorUid
  await assertFails(bobDb.collection("blends").doc("YLM74K").delete());
  await assertFails(
    bobDb.collection("blends").doc("YLM74K").update({
      creatorUid: BOB_UID,
      updatedAt: pastDate(500),
    })
  );

  // Creator can delete blend
  await assertSucceeds(aliceDb.collection("blends").doc("YLM74K").delete());
});
