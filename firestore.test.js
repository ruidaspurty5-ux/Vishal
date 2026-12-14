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
const BOB_UID = "bob_creator_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Founder Podcast Ep. 42 - Scaling AI",
    sourceType: "YOUTUBE_URL",
    sourceUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    thumbnailUrl: "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
    durationSec: 1840,
    status: "COMPLETED",
    clipCount: 15,
    avgQualityScore: 93,
    captionLanguage: "DUAL",
    summary: "Deep dive on building sustainable AI products and creator workflows.",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validClipPayload(uid, projectId, clipIndex = 1, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    projectId,
    clipIndex,
    title: "The 3-Second Hook Framework",
    hook: "Most creators lose 70% of viewers before second three.",
    summary: "Explains how to structure visual and verbal hooks for vertical Shorts.",
    category: "HOOK",
    startSec: 120,
    endSec: 175,
    qualityScore: 96,
    hookScore: 98,
    clarityScore: 95,
    pacingScore: 94,
    captionEn: "Most creators lose seventy percent of viewers before second three.",
    captionHi: "अधिकतर क्रिएटर्स पहले तीन सेकंड में ही 70% दर्शकों को खो देते हैं।",
    captionStyle: "PURPLE_POP",
    exported: false,
    createdAt: past,
    updatedAt: past,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write projects or clips", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(
    unauthDb
      .doc(`users/${ALICE_UID}/projects/proj_1`)
      .set(validProjectPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/projects/proj_1/clips`).get()
  );
});

test("Owner can atomically create project + clips in a batch, list, update, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectRef = aliceDb.doc(`users/${ALICE_UID}/projects/proj_alpha`);
  const clipRef = aliceDb.doc(
    `users/${ALICE_UID}/projects/proj_alpha/clips/clip_01`
  );

  const batch = aliceDb.batch();
  batch.set(projectRef, validProjectPayload(ALICE_UID));
  batch.set(clipRef, validClipPayload(ALICE_UID, "proj_alpha", 1));
  await assertSucceeds(batch.commit());

  // Mirror Kotlin list queries
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/projects`)
      .orderBy("createdAt", "desc")
      .get()
  );
  await assertSucceeds(
    aliceDb
      .collection(`users/${ALICE_UID}/projects/proj_alpha/clips`)
      .orderBy("clipIndex", "asc")
      .get()
  );

  // Partial update on project captionLanguage
  await assertSucceeds(
    projectRef.update({
      captionLanguage: "HI",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update on clip trim + caption style
  await assertSucceeds(
    clipRef.update({
      title: "Updated Hook Breakdown",
      startSec: 125,
      endSec: 170,
      captionStyle: "NEON_BLUE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mark clip as exported
  await assertSucceeds(
    clipRef.update({
      exported: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete clip and project
  await assertSucceeds(clipRef.delete());
  await assertSucceeds(projectRef.delete());
});

test("Cross-user isolation blocks Bob from accessing or mutating Alice's projects and clips", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .doc(`users/${ALICE_UID}/projects/proj_private`)
      .set(validProjectPayload(ALICE_UID));
    await db
      .doc(`users/${ALICE_UID}/projects/proj_private/clips/clip_01`)
      .set(validClipPayload(ALICE_UID, "proj_private", 1));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/projects/proj_private`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/projects/proj_private`).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/projects/proj_private/clips/clip_01`).get()
  );
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/projects/proj_private/clips/clip_01`).delete()
  );
});

test("Validation rejects shadow fields, @DocumentId id key, future timestamps, invalid bounds, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectRef = aliceDb.doc(`users/${ALICE_UID}/projects/proj_guard`);

  // Reject ghost field / @DocumentId id key
  await assertFails(
    projectRef.set(validProjectPayload(ALICE_UID, { id: "proj_guard" }))
  );
  await assertFails(
    projectRef.set(validProjectPayload(ALICE_UID, { isProAdmin: true }))
  );

  // Reject future timestamp
  await assertFails(
    projectRef.set(
      validProjectPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Reject invalid clip without existing parent
  await assertFails(
    aliceDb
      .doc(`users/${ALICE_UID}/projects/missing_proj/clips/clip_01`)
      .set(validClipPayload(ALICE_UID, "missing_proj", 1))
  );

  // Seed valid project + clip
  await assertSucceeds(projectRef.set(validProjectPayload(ALICE_UID)));
  const clipRef = aliceDb.doc(
    `users/${ALICE_UID}/projects/proj_guard/clips/clip_01`
  );

  // Reject endSec <= startSec
  await assertFails(
    clipRef.set(
      validClipPayload(ALICE_UID, "proj_guard", 1, {
        startSec: 200,
        endSec: 150,
      })
    )
  );

  // Create valid clip
  await assertSucceeds(
    clipRef.set(validClipPayload(ALICE_UID, "proj_guard", 1))
  );

  // Reject immutable createdAt mutation on project & clip
  await assertFails(
    projectRef.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    clipRef.update({
      clipIndex: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
