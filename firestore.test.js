const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_123";
const BOB_UID = "bob_creator_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validNichePayload(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    slotIndex: 1,
    name: "Fruit & Veggie Drama",
    premise: "Talking fruits and vegetables acting out short emotional kitchen dramas.",
    toneStyle: "Fast-paced, dramatic, comedic twist",
    targetAudience: "Short-form comedy and animated story fans",
    languageCode: "en",
    createdAt: created,
    updatedAt: created,
  };
}

function validVideoPayload(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    nicheId: "niche_1",
    nicheName: "Fruit & Veggie Drama",
    episodeNumber: 1,
    title: "The Betrayal on Shelf 3",
    status: "SAMPLE",
    durationSeconds: 36,
    languageCode: "en",
    ideaAndAngle: "Anthropomorphic kitchen drama hits instant emotional curiosity and high replay value.",
    primaryHook: "You promised we were going to the salad bowl!",
    altHooks: [
      "The tomato realized too late why the blender was plugged in.",
      "Never trust an onion who says he is not crying."
    ],
    scenes: [
      {
        sceneNumber: 1,
        characterName: "Tommy Tomato",
        voiceProfile: "TOMATO_DRAMATIC",
        voicePitch: 1.25,
        voiceRate: 1.08,
        voiceOverLine: "Wait... why is the cutting board out at midnight?",
        onScreenText: "WHY IS THE KNIFE OUT?!",
        highlightedKeyword: "KNIFE",
        visualCue: "Close-up of wide-eyed tomato trembling under kitchen spotlight",
        shotType: "Dramatic Push-In",
        freeAssetSource: "Bundled 9:16 Sample Art (CC0)",
        sfxCue: "Suspense Violin Stab (CC0)",
        durationSec: 8,
        bundledDrawableKey: "tomato_hook"
      }
    ],
    musicTrackName: "Midnight Kitchen Strings (Procedural CC0)",
    musicLicense: "100% Free Original Synth — Zero Copyright Claims",
    musicMood: "DRAMATIC",
    thumbnailConcept: "Close-up teary tomato facing glowing blender with bold 3-word yellow caption.",
    caption: "Tommy trusted the wrong vegetable... Wait for the fridge twist!",
    hashtags: ["#FruitDrama", "#Shorts", "#Reels", "#TikTokStory", "#AIAnimation"],
    callToAction: "Comment which veggie should star in Episode 2!",
    loopEndingCue: "Final gasp seamlessly connects back to opening cutting board hook.",
    bestPostTime: "19:00 - 21:00 Local (Peak Evening Scroll)",
    targetPlatforms: ["TikTok", "Instagram Reels", "YouTube Shorts"],
    scheduledSlot: "Day 1 · 19:00",
    automationNotes: "Auto-render 9:16 MP4 via FFmpeg + Edge-TTS in free GitHub Actions cron.",
    createdAt: created,
    updatedAt: created,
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

test("Unauthenticated users cannot read or write niches or videos", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/niches`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/videos`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/niches/niche_1`).set(validNichePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/videos/video_1`).set(validVideoPayload(ALICE_UID))
  );
});

test("Owner can create, list, partially update, and delete niches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const nicheRef = aliceDb.doc(`users/${ALICE_UID}/niches/niche_1`);

  await assertSucceeds(nicheRef.set(validNichePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/niches`).get());

  await assertSucceeds(
    nicheRef.update({
      name: "Kitchen Soap Opera",
      premise: "Updated emotional produce drama with shock endings.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable field mutation (slotIndex, createdAt) and ghost fields
  await assertFails(
    nicheRef.update({
      slotIndex: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    nicheRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(nicheRef.delete());
});

test("Owner can create, list, update status/schedule, and lock PUBLISHED videos", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const videoRef = aliceDb.doc(`users/${ALICE_UID}/videos/vid_ep1`);

  await assertSucceeds(videoRef.set(validVideoPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/videos`).get());

  // Schedule update succeeds
  await assertSucceeds(
    videoRef.update({
      status: "SCHEDULED",
      scheduledSlot: "Day 2 · 20:00",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Mark terminal PUBLISHED state
  await assertSucceeds(
    videoRef.update({
      status: "PUBLISHED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once PUBLISHED, further updates are blocked (terminal state locking)
  await assertFails(
    videoRef.update({
      status: "DRAFT",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp and forbidden @DocumentId 'id' key
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/videos/vid_bad`).set({
      ...validVideoPayload(ALICE_UID),
      id: "vid_bad",
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/videos/vid_future`).set(
      validVideoPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.doc(`users/${ALICE_UID}/niches/niche_1`).set(validNichePayload(ALICE_UID));
    await db.doc(`users/${ALICE_UID}/videos/vid_ep1`).set(validVideoPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/niches`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/niches/niche_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/videos`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/videos/vid_ep1`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/videos/vid_ep1`).update({
      status: "SCHEDULED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/videos/vid_ep1`).delete());
});
