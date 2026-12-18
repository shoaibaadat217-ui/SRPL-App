const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_DOC_UID = "admin_uid_doc_2";
const VIEWER_UID = "viewer_uid_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validMatchPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    tournamentId: "srpl_s4",
    scorerId: ADMIN_UID,
    scorerName: "Shoaib Admin",
    teamAOverride: "Sahakar Road's Nawab",
    teamBOverride: "Sahakar Road's Royal",
    maxOvers: 4,
    tossWinner: "Sahakar Road's Nawab",
    tossDecision: "BAT",
    phase: "INNINGS_1",
    innings1: {
      battingTeam: "Sahakar Road's Nawab",
      bowlingTeam: "Sahakar Road's Royal",
      openingStriker: "Tousif Shaikh (C)",
      openingNonStriker: "Ajinkya chavan",
      openingBowler: "Danish Khan (C)",
      manualStrikeSwaps: 0,
      balls: [
        {
          striker: "Tousif Shaikh (C)",
          nonStriker: "Ajinkya chavan",
          bowler: "Danish Khan (C)",
          runsOffBat: 4,
          extraType: "NONE",
          extraRuns: 0,
          isWicket: false,
          fielder: "",
          fielder2: "",
          isDirectHit: false,
          manualStrikeSwapAfter: false,
        },
      ],
    },
    resultSummary: "",
    winnerTeam: "",
    manOfTheMatch: "",
    createdAt: now,
    updatedAt: now,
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

test("Public web viewer & signed-in viewer can read scoped srpl_s4 live_matches, check non-existent match docs, and NEVER write or run unfiltered list", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Shoaibaadat217@gmail.com",
    email_verified: true,
  }).firestore();
  const publicDb = testEnv.unauthenticatedContext().firestore();

  // Empty scoped query and pre-create get() check on non-existent doc must succeed
  await assertSucceeds(
    adminDb.collection("live_matches").where("tournamentId", "==", "srpl_s4").get()
  );
  await assertSucceeds(adminDb.collection("live_matches").doc("match_0").get());
  await assertSucceeds(publicDb.collection("live_matches").doc("match_0").get());

  await assertSucceeds(
    adminDb.collection("live_matches").doc("match_0").set(validMatchPayload())
  );

  // Unauthenticated public Cricbuzz-style web viewer
  await assertSucceeds(
    publicDb.collection("live_matches").where("tournamentId", "==", "srpl_s4").get()
  );
  await assertSucceeds(publicDb.collection("live_matches").doc("match_0").get());

  // Unfiltered list query without tournamentId filter MUST fail
  await assertFails(publicDb.collection("live_matches").get());

  // Unauthenticated user cannot write or delete
  await assertFails(
    publicDb.collection("live_matches").doc("match_1").set(validMatchPayload())
  );
  await assertFails(
    publicDb.collection("live_matches").doc("match_0").update({
      phase: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(publicDb.collection("live_matches").doc("match_0").delete());
});

test("Non-admin signed-in users cannot create, update, or delete live_matches", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Shoaibaadat217@gmail.com",
    email_verified: true,
  }).firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID, {
    email: "randomuser@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("live_matches").doc("match_0").set(validMatchPayload())
  );

  // Viewer can read
  await assertSucceeds(
    viewerDb.collection("live_matches").where("tournamentId", "==", "srpl_s4").get()
  );

  // Viewer cannot create even with own scorerId
  await assertFails(
    viewerDb.collection("live_matches").doc("match_1").set(validMatchPayload({ scorerId: VIEWER_UID }))
  );

  // Viewer cannot update or delete
  await assertFails(
    viewerDb.collection("live_matches").doc("match_0").update({
      resultSummary: "Fake Winner",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(viewerDb.collection("live_matches").doc("match_0").delete());
});

test("Verified admin email and /admins/{uid} doc both have full scoring control, while unverified email spoof fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("admins").doc(ADMIN_DOC_UID).set({ role: "admin" });
  });

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "Shoaibaadat217@gmail.com",
    email_verified: false,
  }).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Shoaibaadat217@gmail.com",
    email_verified: true,
  }).firestore();
  const docAdminDb = testEnv.authenticatedContext(ADMIN_DOC_UID).firestore();

  // Unverified spoof MUST fail
  await assertFails(
    spoofedAdminDb.collection("live_matches").doc("match_2").set(
      validMatchPayload({ scorerId: "spoof_uid" })
    )
  );

  // Verified admin creates and updates
  await assertSucceeds(
    verifiedAdminDb.collection("live_matches").doc("match_2").set(validMatchPayload())
  );
  await assertSucceeds(
    docAdminDb.collection("live_matches").doc("match_2").update({
      phase: "INNINGS_BREAK",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(docAdminDb.collection("live_matches").doc("match_2").delete());
});

test("Rejects ghost fields, spoofing scorerId, future timestamps, and immutable createdAt changes even for admin", async () => {
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Shoaibaadat217@gmail.com",
    email_verified: true,
  }).firestore();

  // Spoof scorerId on create
  await assertFails(
    verifiedAdminDb.collection("live_matches").doc("match_3").set(
      validMatchPayload({ scorerId: VIEWER_UID })
    )
  );

  // Ghost field
  await assertFails(
    verifiedAdminDb.collection("live_matches").doc("match_3").set(
      validMatchPayload({ isVerified: true })
    )
  );

  // Future timestamp
  await assertFails(
    verifiedAdminDb.collection("live_matches").doc("match_3").set(
      validMatchPayload({ updatedAt: new Date(Date.now() + 120000) })
    )
  );

  // Valid create, then immutable createdAt change fails
  await assertSucceeds(
    verifiedAdminDb.collection("live_matches").doc("match_3").set(validMatchPayload())
  );
  await assertFails(
    verifiedAdminDb.collection("live_matches").doc("match_3").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Admins collection allows reading own admin doc only, and forbids list or client write", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("admins").doc(ADMIN_DOC_UID).set({ role: "admin" });
  });

  const docAdminDb = testEnv.authenticatedContext(ADMIN_DOC_UID).firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID).firestore();

  await assertSucceeds(docAdminDb.collection("admins").doc(ADMIN_DOC_UID).get());
  await assertFails(viewerDb.collection("admins").doc(ADMIN_DOC_UID).get());
  await assertFails(docAdminDb.collection("admins").get());
  await assertFails(viewerDb.collection("admins").doc(VIEWER_UID).set({ role: "admin" }));
});
