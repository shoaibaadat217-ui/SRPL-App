const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SCORER_UID = "scorer_uid_1";
const VIEWER_UID = "viewer_uid_2";
const ADMIN_UID = "admin_uid_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validMatchPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    tournamentId: "srpl_s4",
    scorerId: SCORER_UID,
    scorerName: "Scorer One",
    teamAOverride: "Sahakar Road Nawab",
    teamBOverride: "Sahakar Road Royal",
    maxOvers: 4,
    tossWinner: "Sahakar Road Nawab",
    tossDecision: "BAT",
    phase: "INNINGS_1",
    innings1: {
      battingTeam: "Sahakar Road Nawab",
      bowlingTeam: "Sahakar Road Royal",
      openingStriker: "Aariz (C)",
      openingNonStriker: "Zaid",
      openingBowler: "Salman (C)",
      manualStrikeSwaps: 0,
      balls: [
        {
          striker: "Aariz (C)",
          nonStriker: "Zaid",
          bowler: "Salman (C)",
          runsOffBat: 4,
          extraType: "NONE",
          extraRuns: 0,
          isWicket: false,
          fielder: "",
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

test("Unauthenticated user cannot read or write live_matches", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("live_matches").where("tournamentId", "==", "srpl_s4").get());
  await assertFails(unauthDb.collection("live_matches").doc("match_0").get());
  await assertFails(unauthDb.collection("live_matches").doc("match_0").set(validMatchPayload()));
});

test("Scorer can create, update, and other signed-in viewers can read via scoped query", async () => {
  const scorerDb = testEnv.authenticatedContext(SCORER_UID).firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID).firestore();

  await assertSucceeds(
    scorerDb.collection("live_matches").doc("match_0").set(validMatchPayload())
  );

  // Viewer can read scoped query and single doc in real time
  await assertSucceeds(
    viewerDb.collection("live_matches").where("tournamentId", "==", "srpl_s4").get()
  );
  await assertSucceeds(
    viewerDb.collection("live_matches").doc("match_0").get()
  );

  // Unfiltered list query without tournamentId filter MUST be rejected
  await assertFails(viewerDb.collection("live_matches").get());

  // Scorer updates score
  await assertSucceeds(
    scorerDb.collection("live_matches").doc("match_0").update({
      phase: "INNINGS_BREAK",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Other user cannot overwrite, tamper, or delete someone else's live match", async () => {
  const scorerDb = testEnv.authenticatedContext(SCORER_UID).firestore();
  const viewerDb = testEnv.authenticatedContext(VIEWER_UID).firestore();

  await assertSucceeds(
    scorerDb.collection("live_matches").doc("match_1").set(validMatchPayload())
  );

  await assertFails(
    viewerDb.collection("live_matches").doc("match_1").update({
      resultSummary: "Fake Winner",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(viewerDb.collection("live_matches").doc("match_1").delete());
});

test("Rejects ghost fields, spoofing scorerId, future timestamps, and immutable createdAt changes", async () => {
  const scorerDb = testEnv.authenticatedContext(SCORER_UID).firestore();

  // Spoof scorerId
  await assertFails(
    scorerDb.collection("live_matches").doc("match_2").set(
      validMatchPayload({ scorerId: VIEWER_UID })
    )
  );

  // Ghost field
  await assertFails(
    scorerDb.collection("live_matches").doc("match_2").set(
      validMatchPayload({ isVerified: true })
    )
  );

  // Future timestamp
  await assertFails(
    scorerDb.collection("live_matches").doc("match_2").set(
      validMatchPayload({ updatedAt: new Date(Date.now() + 120000) })
    )
  );

  // Valid create, then immutable createdAt change fails
  await assertSucceeds(
    scorerDb.collection("live_matches").doc("match_2").set(validMatchPayload())
  );
  await assertFails(
    scorerDb.collection("live_matches").doc("match_2").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Completed match locks scoring for non-admin scorer after MOTM, while verified Admin can override", async () => {
  const scorerDb = testEnv.authenticatedContext(SCORER_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Shoaibaadat217@gmail.com",
    email_verified: false,
  }).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "Shoaibaadat217@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    scorerDb.collection("live_matches").doc("match_3").set(
      validMatchPayload({ phase: "COMPLETED", winnerTeam: "Sahakar Road Nawab", resultSummary: "Nawab won by 10 runs" })
    )
  );

  // Scorer can set MOTM once when empty
  await assertSucceeds(
    scorerDb.collection("live_matches").doc("match_3").update({
      manOfTheMatch: "Aariz (C)",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Subsequent scorer edit on COMPLETED match fails
  await assertFails(
    scorerDb.collection("live_matches").doc("match_3").update({
      winnerTeam: "Sahakar Road Royal",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Unverified email spoof MUST fail
  await assertFails(
    spoofedAdminDb.collection("live_matches").doc("match_3").update({
      phase: "INNINGS_2",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Verified admin CAN correct/undo or delete
  await assertSucceeds(
    verifiedAdminDb.collection("live_matches").doc("match_3").update({
      phase: "INNINGS_2",
      winnerTeam: "",
      resultSummary: "",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(verifiedAdminDb.collection("live_matches").doc("match_3").delete());
});
