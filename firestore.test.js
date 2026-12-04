const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_isaac";
const ADMIN_EMAIL = "maliamunguisaacsimon@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("categories").get());
  await assertFails(unauthDb.collection("tracks").where("published", "==", true).get());
  await assertFails(unauthDb.collection("ads").where("active", "==", true).get());
  await assertFails(unauthDb.collection("comments").where("approved", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Spoofed unverified admin email: rejected from admin writes", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(
    spoofDb.collection("categories").doc("cat_nigerian").set({
      name: "Nigerian Music",
      slug: "nigerian-music",
      sortOrder: 2,
      description: "Afrobeats hits",
      createdBy: "spoof_uid",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Admin creates category & track; listener queries published tracks and increments play/download by 1", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  await assertSucceeds(
    adminDb.collection("categories").doc("cat_nigerian").set({
      name: "Nigerian Music",
      slug: "nigerian-music",
      sortOrder: 2,
      description: "Afrobeats & Street Pop",
      createdBy: ADMIN_UID,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Non-admin cannot create category
  await assertFails(
    aliceDb.collection("categories").doc("cat_hack").set({
      name: "Hack",
      slug: "hack",
      sortOrder: 99,
      createdBy: ALICE_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Admin creates published track
  await assertSucceeds(
    adminDb.collection("tracks").doc("track_1").set({
      title: "Lagos Gold",
      artistName: "Burna King",
      description: "Official Afrobeats anthem.",
      categoryId: "cat_nigerian",
      categoryName: "Nigerian Music",
      mediaType: "SONG",
      coverUrl: "preset:afro_gold",
      audioUrl: "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
      videoUrl: "",
      releaseDateLabel: "Dec 03, 2026",
      durationSeconds: 215,
      playCount: 0,
      downloadCount: 0,
      trending: true,
      featuredArtist: true,
      sponsored: false,
      published: true,
      rightsConfirmed: true,
      createdBy: ADMIN_UID,
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Reject track without rightsConfirmed == true
  await assertFails(
    adminDb.collection("tracks").doc("track_unlicensed").set({
      title: "Unlicensed",
      artistName: "Unknown",
      description: "No rights",
      categoryId: "cat_nigerian",
      categoryName: "Nigerian Music",
      mediaType: "SONG",
      coverUrl: "preset:afro_gold",
      audioUrl: "https://example.com/a.mp3",
      videoUrl: "",
      releaseDateLabel: "Dec 03, 2026",
      durationSeconds: 180,
      playCount: 0,
      downloadCount: 0,
      trending: false,
      featuredArtist: false,
      sponsored: false,
      published: true,
      rightsConfirmed: false,
      createdBy: ADMIN_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Listener filtered query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("tracks").where("published", "==", true).get());
  await assertFails(aliceDb.collection("tracks").get());

  // Listener increments playCount by 1
  await assertSucceeds(
    aliceDb.collection("tracks").doc("track_1").update({
      playCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Listener cannot jump playCount by +100 or mutate title
  await assertFails(
    aliceDb.collection("tracks").doc("track_1").update({
      playCount: 100,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("tracks").doc("track_1").update({
      title: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
});

test("Comments: owner can create/edit/delete own comment; admin can moderate; cross-user denied", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("categories").doc("cat_1").set({
      name: "Latest Music",
      slug: "latest-music",
      sortOrder: 1,
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await ctx.firestore().collection("tracks").doc("track_1").set({
      title: "Juba Rhythm",
      artistName: "Nile Star",
      description: "South Sudan hit",
      categoryId: "cat_1",
      categoryName: "Latest Music",
      mediaType: "SONG",
      coverUrl: "preset:afro_gold",
      audioUrl: "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
      videoUrl: "",
      releaseDateLabel: "Dec 03, 2026",
      durationSeconds: 190,
      playCount: 0,
      downloadCount: 0,
      trending: true,
      featuredArtist: false,
      sponsored: false,
      published: true,
      rightsConfirmed: true,
      createdBy: ADMIN_UID,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  await assertSucceeds(
    aliceDb.collection("comments").doc("c_1").set({
      trackId: "track_1",
      trackTitle: "Juba Rhythm",
      userId: ALICE_UID,
      authorName: "Alice",
      text: "Pure fire from Juba!",
      approved: true,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Alice filtered query
  await assertSucceeds(
    aliceDb.collection("comments").where("trackId", "==", "track_1").where("approved", "==", true).get()
  );

  // Bob cannot edit or delete Alice's comment
  await assertFails(bobDb.collection("comments").doc("c_1").update({ text: "Spam", updatedAt: pastDate() }));
  await assertFails(bobDb.collection("comments").doc("c_1").delete());

  // Admin can moderate (hide/approve) and delete
  await assertSucceeds(adminDb.collection("comments").doc("c_1").update({ approved: false, updatedAt: pastDate() }));
  await assertSucceeds(adminDb.collection("comments").doc("c_1").delete());
});

test("Ads & Traffic & User Profiles: strict isolation and shadow-update rejection", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    adminDb.collection("ads").doc("ad_1").set({
      title: "Promote Your Single",
      subtitle: "Reach Afrobeats listeners worldwide",
      placement: "BANNER_TOP",
      ctaLabel: "Boost Now",
      targetUrl: "https://hitzjamz.example.com/promote",
      imageUrl: "preset:hero_banner",
      adUnitCode: "ca-app-pub-3940256099942544/6300978111",
      active: true,
      impressions: 0,
      clicks: 0,
      createdBy: ADMIN_UID,
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  await assertSucceeds(aliceDb.collection("ads").where("active", "==", true).get());
  await assertFails(aliceDb.collection("ads").get());
  await assertSucceeds(aliceDb.collection("ads").doc("ad_1").update({ impressions: 1, updatedAt: pastDate() }));
  await assertFails(aliceDb.collection("ads").doc("ad_1").update({ title: "Fake Ad", updatedAt: pastDate() }));

  // Traffic events
  await assertSucceeds(
    aliceDb.collection("traffic_events").doc("ev_1").set({
      userId: ALICE_UID,
      eventType: "PLAY",
      trackId: "track_1",
      label: "Lagos Gold",
      createdAt: pastDate(),
    })
  );
  await assertFails(bobDb.collection("traffic_events").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(adminDb.collection("traffic_events").get());

  // User profile isolation + shadow field rejection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      favoriteTrackIds: ["track_1"],
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc("alice_shadow").set({
      userId: ALICE_UID,
      displayName: "Alice",
      favoriteTrackIds: [],
      isAdmin: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});
