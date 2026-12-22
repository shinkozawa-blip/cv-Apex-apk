const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ops_101";
const BOB_UID = "bob_ops_202";
const CHARLIE_UID = "charlie_ops_303";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    callsign: "WRAITH-1",
    operatorId: "wraith",
    level: 1,
    xp: 0,
    kills: 0,
    deaths: 0,
    wins: 0,
    matchesPlayed: 0,
    activeLoadoutIndex: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLoadout(ts = new Date(Date.now() - 5000)) {
  return {
    slotIndex: 0,
    name: "Assault Alpha",
    primaryWeaponId: "m4a1",
    secondaryWeaponId: "glock19",
    muzzleId: "suppressor",
    barrelId: "extended",
    opticId: "red_dot",
    stockId: "tactical",
    underbarrelId: "vertical_grip",
    magazineId: "extended_mag",
    perkId: "quickdraw",
    operatorId: "wraith",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoom(hostId, members = [hostId], status = "WAITING", ts = new Date(Date.now() - 5000)) {
  return {
    hostId,
    roomCode: "ZB492K",
    roomName: "Dustyard Tactical",
    mapId: "killhouse",
    mode: "TDM",
    status,
    maxPlayers: 6,
    memberUids: members,
    redScore: 0,
    blueScore: 0,
    scoreLimit: 30,
    fillBots: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoomPlayer(uid, members, team = "BLUE", ts = new Date(Date.now() - 2000)) {
  return {
    playerId: uid,
    callsign: "WRAITH-1",
    team,
    operatorId: "wraith",
    weaponId: "m4a1",
    muzzleId: "suppressor",
    opticId: "red_dot",
    posX: 12.5,
    posY: 0.0,
    posZ: -8.2,
    yaw: 1.57,
    pitch: -0.05,
    health: 100,
    kills: 0,
    deaths: 0,
    alive: true,
    crouching: false,
    sprinting: false,
    shooting: false,
    ready: true,
    memberUids: members,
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

test("Unauthenticated users are denied access to profiles, loadouts, and rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("match_rooms").where("status", "==", "WAITING").get());
  await assertFails(unauthDb.collection("match_rooms").doc("room_1").set(validRoom(ALICE_UID)));
});

test("User profile create, partial update, cross-user denial, and immutable field protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      kills: 14,
      deaths: 3,
      xp: 1200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ callsign: "HIJACK" }));

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, new Date(Date.now() + 60000)))
  );

  // Ghost field denied
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({ ...validProfile(BOB_UID), isAdmin: true })
  );
});

test("User loadouts subcollection CRUD and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loadouts").doc("slot_0").set(validLoadout(created))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loadouts").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("loadouts").doc("slot_0").update({
      primaryWeaponId: "ak47",
      opticId: "holo",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot list or read Alice's loadouts
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("loadouts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("loadouts").doc("slot_0").get());
  // @DocumentId `id` field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("loadouts").doc("slot_1").set({
      ...validLoadout(created),
      id: "slot_1",
    })
  );
});

test("Online match rooms: create, list WAITING, join, start, score, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_alpha").set(validRoom(ALICE_UID, [ALICE_UID], "WAITING", created))
  );

  // Filtered waiting query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("match_rooms").where("status", "==", "WAITING").get());
  await assertSucceeds(bobDb.collection("match_rooms").where("status", "==", "WAITING").get());
  await assertFails(bobDb.collection("match_rooms").get());

  // Bob joins WAITING room
  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_alpha").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice adds her player state; Bob adds his player state
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_alpha").collection("players").doc(ALICE_UID)
      .set(validRoomPlayer(ALICE_UID, [ALICE_UID, BOB_UID], "BLUE"))
  );
  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_alpha").collection("players").doc(BOB_UID)
      .set(validRoomPlayer(BOB_UID, [ALICE_UID, BOB_UID], "RED"))
  );

  // Member query succeeds; outsider denied
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_alpha").collection("players")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    charlieDb.collection("match_rooms").doc("room_alpha").collection("players")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob updates only his own state; cannot hijack Alice's state
  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_alpha").collection("players").doc(BOB_UID).update({
      posX: 15.0,
      posZ: -4.0,
      shooting: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("match_rooms").doc("room_alpha").collection("players").doc(ALICE_UID).update({
      kills: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Host starts match and finishes it; updates blocked after FINISHED
  await assertSucceeds(
    aliceDb.collection("match_rooms").doc("room_alpha").update({
      status: "IN_PROGRESS",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    bobDb.collection("match_rooms").doc("room_alpha").update({
      blueScore: 30,
      status: "FINISHED",
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    aliceDb.collection("match_rooms").doc("room_alpha").update({
      redScore: 5,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
