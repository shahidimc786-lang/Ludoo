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
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "SHAHIDIMC786@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validRoomPayload(hostUid, roomCode, visibility = "PRIVATE") {
  const past = new Date(Date.now() - 5000);
  return {
    roomCode,
    hostUid,
    visibility,
    mode: "ONE_VS_ONE",
    status: "WAITING",
    maxPlayers: 2,
    memberUids: [hostUid],
    playerNames: ["Alice"],
    playerColors: ["RED"],
    playerTeams: [0],
    tokenPositions: Array(16).fill(-1),
    currentTurnSlot: 0,
    turnPhase: "ROLL",
    diceValue: 0,
    consecutiveSixes: 0,
    lastDiceRollId: 0,
    recentRolls: [],
    lastActionText: "Room created",
    winnerSlot: -1,
    winnerTeam: -1,
    customDiceEnabled: false,
    forcedNextDice: 0,
    fastMode: false,
    extraTurnOnSix: true,
    threeSixPenalty: true,
    safeStarsEnabled: true,
    createdAt: past,
    updatedAt: past,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("rooms").doc("ABCD12").get());
  await assertFails(unauth.collection("leaderboard").get());
  await assertFails(unauth.collection("adminAuditLogs").get());
});

test("Owner can create and update private user profile; cross-user blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      avatarIndex: 0,
      coins: 1000,
      wins: 0,
      losses: 0,
      matchesPlayed: 0,
      captures: 0,
      sixesRolled: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      wins: 1,
      coins: 1200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & cross-user read/write
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ coins: 0 }));
});

test("User matchHistory subcollection isolated per owner and immutable", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("matchHistory").doc("m1").set({
      mode: "OFFLINE_AI",
      result: "WIN",
      playerCount: 4,
      rank: 1,
      captures: 3,
      sixesRolled: 5,
      coinsDelta: 150,
      opponentSummary: "3 Bots",
      customModeUsed: false,
      createdAt: past,
    })
  );

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("matchHistory").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("matchHistory").get());
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("matchHistory").doc("m1").update({ rank: 2 })
  );
});

test("Private room custom dice requires verified admin; public rooms forbid custom dice", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertSucceeds(alice.collection("rooms").doc("PRIV01").set(validRoomPayload(ALICE_UID, "PRIV01", "PRIVATE")));
  await assertSucceeds(alice.collection("rooms").doc("PUBL01").set(validRoomPayload(ALICE_UID, "PUBL01", "PUBLIC")));

  // Non-admin host cannot enable customDiceEnabled or set forcedNextDice
  await assertFails(
    alice.collection("rooms").doc("PRIV01").update({
      customDiceEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unverified spoofed admin rejected
  await assertFails(
    spoofAdmin.collection("rooms").doc("PRIV01").update({
      customDiceEnabled: true,
      forcedNextDice: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin CAN enable custom dice & set forcedNextDice in PRIVATE room
  await assertSucceeds(
    admin.collection("rooms").doc("PRIV01").update({
      customDiceEnabled: true,
      forcedNextDice: 6,
      lastActionText: "Admin enabled custom dice mode",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Even admin CANNOT enable custom dice in PUBLIC matchmaking room
  await assertFails(
    admin.collection("rooms").doc("PUBL01").update({
      customDiceEnabled: true,
      forcedNextDice: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin writes immutable audit log
  await assertSucceeds(
    admin.collection("adminAuditLogs").doc("log1").set({
      adminUid: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      actionType: "SET_FORCED_DICE",
      roomCode: "PRIV01",
      details: "Set next roll to 6",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(alice.collection("adminAuditLogs").get());
  await assertFails(admin.collection("adminAuditLogs").doc("log1").delete());
});

test("Public matchmaking queries and join flow succeed; private room list blocked for non-members", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("rooms").doc("PUB123").set(validRoomPayload(ALICE_UID, "PUB123", "PUBLIC")));
  await assertSucceeds(alice.collection("rooms").doc("PRV456").set(validRoomPayload(ALICE_UID, "PRV456", "PRIVATE")));

  // Public matchmaking query succeeds
  await assertSucceeds(
    bob.collection("rooms").where("visibility", "==", "PUBLIC").where("status", "==", "WAITING").get()
  );

  // Unfiltered list on rooms rejected
  await assertFails(bob.collection("rooms").get());

  // Bob joins public room
  await assertSucceeds(
    bob.collection("rooms").doc("PUB123").update({
      memberUids: [ALICE_UID, BOB_UID],
      playerNames: ["Alice", "Bob"],
      playerColors: ["RED", "YELLOW"],
      playerTeams: [0, 1],
      status: "PLAYING",
      lastActionText: "Bob joined! Match started.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
