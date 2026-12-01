const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_alice_uid";
const GUEST_UID = "guest_bob_uid";
const OUTSIDER_UID = "outsider_eve_uid";
const ROOM_CODE = "K7M2QP";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sampleRoomPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    roomCode: ROOM_CODE,
    hostUid: HOST_UID,
    hostName: "Alice",
    visibility: "PUBLIC",
    status: "LOBBY",
    expansionMode: "BASE",
    seafarersScenario: "NEW_SHORES",
    playerCount: 4,
    vpTarget: 10,
    aiDifficulty: "MEDIUM",
    aiSpeed: "NORMAL",
    randomizerConfig: {
      randomizeHexes: true,
      randomizeNumbers: true,
      randomizePorts: true,
      preventAdjacentHotNumbers: true,
    },
    previewBoard: {
      hexTerrains: ["FOREST", "HILLS", "PASTURE"],
      hexNumbers: [6, 8, 5],
      hexIsFog: [false, false, false],
      harborTypes: ["THREE_TO_ONE"],
      harborEdgeIds: [0],
    },
    memberUids: [HOST_UID],
    seats: [
      { seatIndex: 0, slotMode: "HUMAN", uid: HOST_UID, name: "Alice", tokenColor: "RED", ready: true },
      { seatIndex: 1, slotMode: "OPEN", uid: "", name: "Open Seat", tokenColor: "BLUE", ready: false },
      { seatIndex: 2, slotMode: "OPEN", uid: "", name: "Open Seat", tokenColor: "ORANGE", ready: false },
      { seatIndex: 3, slotMode: "AI", uid: "", name: "Lyra", tokenColor: "WHITE", ready: true },
    ],
    turnNumber: 0,
    currentPlayer: 0,
    phase: "SETUP",
    winnerId: -1,
    stateVersion: 0,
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

test("Unauthenticated users cannot read or write online rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("onlineRooms").where("visibility", "==", "PUBLIC").where("status", "==", "LOBBY").get());
  await assertFails(unauthDb.collection("onlineRooms").doc(ROOM_CODE).set(sampleRoomPayload()));
});

test("Host creates public lobby, queries succeed when aligned, unfiltered list fails", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();

  await assertSucceeds(hostDb.collection("onlineRooms").doc(ROOM_CODE).set(sampleRoomPayload()));

  // Matches Kotlin Public Lobby Browser query
  await assertSucceeds(
    guestDb.collection("onlineRooms")
      .where("visibility", "==", "PUBLIC")
      .where("status", "==", "LOBBY")
      .get()
  );

  // Matches Kotlin My Active Matches query
  await assertSucceeds(
    hostDb.collection("onlineRooms")
      .where("memberUids", "array-contains", HOST_UID)
      .get()
  );

  // Unfiltered scrape MUST fail
  await assertFails(guestDb.collection("onlineRooms").get());

  // Shadow extra field on create MUST fail
  await assertFails(
    hostDb.collection("onlineRooms").doc("BAD123").set({
      ...sampleRoomPayload({ roomCode: "BAD123" }),
      isVerified: true,
    })
  );

  // Future timestamp MUST fail
  await assertFails(
    hostDb.collection("onlineRooms").doc("FUT999").set(
      sampleRoomPayload({ roomCode: "FUT999", createdAt: new Date(Date.now() + 60000) })
    )
  );
});

test("Guest can join lobby seat and update ready/color, but cannot alter host rules or status", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  await assertSucceeds(hostDb.collection("onlineRooms").doc(ROOM_CODE).set(sampleRoomPayload()));

  const joinedSeats = sampleRoomPayload().seats;
  joinedSeats[1] = { seatIndex: 1, slotMode: "HUMAN", uid: GUEST_UID, name: "Bob", tokenColor: "TEAL", ready: true };

  // Valid guest join & seat update
  await assertSucceeds(
    guestDb.collection("onlineRooms").doc(ROOM_CODE).update({
      memberUids: [HOST_UID, GUEST_UID],
      seats: joinedSeats,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Guest trying to change vpTarget or force ACTIVE status MUST fail
  await assertFails(
    guestDb.collection("onlineRooms").doc(ROOM_CODE).update({
      vpTarget: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    guestDb.collection("onlineRooms").doc(ROOM_CODE).update({
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Per-seat masked views and hostSecrets enforce strict cross-player privacy", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  const joinedSeats = sampleRoomPayload().seats;
  joinedSeats[1] = { seatIndex: 1, slotMode: "HUMAN", uid: GUEST_UID, name: "Bob", tokenColor: "TEAL", ready: true };

  await assertSucceeds(hostDb.collection("onlineRooms").doc(ROOM_CODE).set(sampleRoomPayload()));
  await assertSucceeds(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).update({
      status: "ACTIVE",
      memberUids: [HOST_UID, GUEST_UID],
      seats: joinedSeats,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const now = new Date(Date.now() - 1000);
  // Host writes hostSecrets/authoritative
  await assertSucceeds(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).collection("hostSecrets").doc("authoritative").set({
      roomCode: ROOM_CODE,
      hostUid: HOST_UID,
      stateVersion: 1,
      snapshot: { devDeck: ["VP", "KNIGHT"] },
      updatedAt: now,
    })
  );

  // Host writes seatViews for both Host and Guest
  await assertSucceeds(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).collection("seatViews").doc(HOST_UID).set({
      roomCode: ROOM_CODE,
      hostUid: HOST_UID,
      seatUid: HOST_UID,
      seatIndex: 0,
      stateVersion: 1,
      winnerId: -1,
      snapshot: { phase: "SETUP" },
      updatedAt: now,
    })
  );
  await assertSucceeds(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).collection("seatViews").doc(GUEST_UID).set({
      roomCode: ROOM_CODE,
      hostUid: HOST_UID,
      seatUid: GUEST_UID,
      seatIndex: 1,
      stateVersion: 1,
      winnerId: -1,
      snapshot: { phase: "SETUP" },
      updatedAt: now,
    })
  );

  // Guest can read own seatView, CANNOT read Host's seatView or hostSecrets
  await assertSucceeds(guestDb.collection("onlineRooms").doc(ROOM_CODE).collection("seatViews").doc(GUEST_UID).get());
  await assertFails(guestDb.collection("onlineRooms").doc(ROOM_CODE).collection("seatViews").doc(HOST_UID).get());
  await assertFails(guestDb.collection("onlineRooms").doc(ROOM_CODE).collection("hostSecrets").doc("authoritative").get());

  // Outsider cannot read either seatView or ACTIVE room
  await assertFails(outsiderDb.collection("onlineRooms").doc(ROOM_CODE).collection("seatViews").doc(GUEST_UID).get());
});

test("Seated members submit actions, outsiders rejected, host marks processed, FINISHED locks room", async () => {
  const hostDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const guestDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  const joinedSeats = sampleRoomPayload().seats;
  joinedSeats[1] = { seatIndex: 1, slotMode: "HUMAN", uid: GUEST_UID, name: "Bob", tokenColor: "TEAL", ready: true };

  await assertSucceeds(hostDb.collection("onlineRooms").doc(ROOM_CODE).set(sampleRoomPayload()));
  await assertSucceeds(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).update({
      status: "ACTIVE",
      memberUids: [HOST_UID, GUEST_UID],
      seats: joinedSeats,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Guest submits a valid action
  await assertSucceeds(
    guestDb.collection("onlineRooms").doc(ROOM_CODE).collection("actions").doc("act_1").set({
      roomCode: ROOM_CODE,
      hostUid: HOST_UID,
      actorUid: GUEST_UID,
      seatIndex: 1,
      actionType: "TAP_VERTEX",
      payload: { vid: 12 },
      processed: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Outsider trying to inject an action MUST fail
  await assertFails(
    outsiderDb.collection("onlineRooms").doc(ROOM_CODE).collection("actions").doc("act_rogue").set({
      roomCode: ROOM_CODE,
      hostUid: HOST_UID,
      actorUid: OUTSIDER_UID,
      seatIndex: 1,
      actionType: "TAP_VERTEX",
      payload: { vid: 12 },
      processed: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Host queries unprocessed actions (matches Kotlin query) and marks processed
  await assertSucceeds(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).collection("actions")
      .where("hostUid", "==", HOST_UID)
      .where("processed", "==", false)
      .get()
  );
  await assertSucceeds(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).collection("actions").doc("act_1").update({
      processed: true,
    })
  );

  // Host finishes match -> terminal state locks all future room updates
  await assertSucceeds(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).update({
      status: "FINISHED",
      phase: "GAMEOVER",
      winnerId: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    hostDb.collection("onlineRooms").doc(ROOM_CODE).update({
      winnerId: 1,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
