const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function buildValidMatchCreate(hostUid = ALICE_UID, roomCode = "MNP4K2") {
  const now = pastDate();
  return {
    hostUid,
    roomCode,
    status: "WAITING",
    memberUids: [hostUid],
    lobbyPlayers: [
      {
        userId: hostUid,
        username: "Alice",
        token: "HAT",
        colorHex: 0xFFD32F2F,
      },
    ],
    maxPlayers: 4,
    startingCash: 1500,
    freeParkingPotEnabled: true,
    currentPlayerIndex: 0,
    turnPhase: "WAITING_FOR_ROLL",
    dice1: 1,
    dice2: 1,
    consecutiveDoubles: 0,
    rolledDoublesThisTurn: false,
    freeParkingPot: 0,
    debtAmount: 0,
    turnCount: 1,
    chanceDeckOrder: [0, 1, 2, 3, 4],
    chestDeckOrder: [0, 1, 2, 3, 4],
    lastLogMessage: "Sala MNP4K2 creada.",
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write users or online_matches", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("online_matches").get());
  await assertFails(
    unauthDb.collection("online_matches").doc("MNP4K2").set(buildValidMatchCreate())
  );
});

test("User profile enforces strict per-user isolation, schema bounds, and immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      playerName: "Alice",
      favoriteToken: "DIAMOND",
      gamesPlayed: 1,
      gamesWon: 1,
      totalPropertiesAccumulated: 5,
      totalPlayTimeMillis: 60000,
      highestNetWorth: 2400,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      playerName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerName: "Alice Pro",
      gamesPlayed: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field, future timestamp, and immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );
});

test("Online match lifecycle: create, filtered list query, join, host atomic start, and live sync", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // 1. Host creates WAITING room
  await assertSucceeds(
    aliceDb.collection("online_matches").doc("MNP4K2").set(buildValidMatchCreate())
  );

  // Filtered member query succeeds for Alice; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("online_matches").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("online_matches").get());

  // 2. Bob reads WAITING match by exact room ID and joins
  await assertSucceeds(bobDb.collection("online_matches").doc("MNP4K2").get());
  await assertSucceeds(
    bobDb.collection("online_matches").doc("MNP4K2").update({
      memberUids: [ALICE_UID, BOB_UID],
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "HAT", colorHex: 0xFFD32F2F },
        { userId: BOB_UID, username: "Bob", token: "CAR", colorHex: 0xFF1976D2 },
      ],
      lastLogMessage: "Bob se unió a la sala.",
      updatedAt: pastDate(2000),
    })
  );

  // Non-host Bob cannot start the match
  await assertFails(
    bobDb.collection("online_matches").doc("MNP4K2").update({
      status: "ACTIVE",
      turnPhase: "WAITING_FOR_ROLL",
      currentPlayerIndex: 0,
      turnCount: 1,
      chanceDeckOrder: [0, 1, 2],
      chestDeckOrder: [0, 1, 2],
      lastLogMessage: "Iniciado",
      updatedAt: pastDate(1500),
    })
  );

  // 3. Host Alice starts match atomically with WriteBatch creating players & properties
  const memberUids = [ALICE_UID, BOB_UID];
  const startTime = pastDate(1200);
  const startBatch = aliceDb.batch();
  const matchRef = aliceDb.collection("online_matches").doc("MNP4K2");

  startBatch.update(matchRef, {
    status: "ACTIVE",
    turnPhase: "WAITING_FOR_ROLL",
    currentPlayerIndex: 0,
    turnCount: 1,
    chanceDeckOrder: [0, 1, 2],
    chestDeckOrder: [0, 1, 2],
    lastLogMessage: "¡Partida iniciada!",
    updatedAt: startTime,
  });

  startBatch.set(matchRef.collection("players").doc(ALICE_UID), {
    userId: ALICE_UID,
    username: "Alice",
    boardPosition: 0,
    balance: 1500,
    token: "HAT",
    colorHex: 0xFFD32F2F,
    seatOrder: 0,
    jailed: false,
    jailTurns: 0,
    jailFreeCards: 0,
    bankrupt: false,
    memberUids,
    createdAt: startTime,
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("players").doc(BOB_UID), {
    userId: BOB_UID,
    username: "Bob",
    boardPosition: 0,
    balance: 1500,
    token: "CAR",
    colorHex: 0xFF1976D2,
    seatOrder: 1,
    jailed: false,
    jailTurns: 0,
    jailFreeCards: 0,
    bankrupt: false,
    memberUids,
    createdAt: startTime,
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("properties").doc("1"), {
    tileIndex: 1,
    houses: 0,
    mortgaged: false,
    memberUids,
    createdAt: startTime,
    updatedAt: startTime,
  });
  await assertSucceeds(startBatch.commit());

  // Outsider Charlie cannot get active match, player docs, or list unfiltered/other members
  await assertFails(charlieDb.collection("online_matches").doc("MNP4K2").get());
  await assertFails(
    charlieDb.collection("online_matches").doc("MNP4K2").collection("players").doc(ALICE_UID).get()
  );
  await assertFails(
    charlieDb.collection("online_matches").doc("MNP4K2").collection("players").get()
  );
  await assertFails(
    charlieDb.collection("online_matches").doc("MNP4K2").collection("players")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Members can query players and properties with matching memberUids filter
  await assertSucceeds(
    bobDb.collection("online_matches").doc("MNP4K2").collection("players")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("online_matches").doc("MNP4K2").collection("properties")
      .where("memberUids", "array-contains", BOB_UID).get()
  );

  // 4. Connected member updates position, balance, property ownership, and turn state atomically
  const turnTime = pastDate(800);
  const turnBatch = aliceDb.batch();
  turnBatch.update(matchRef, {
    dice1: 1,
    dice2: 2,
    turnPhase: "TURN_END",
    lastLogMessage: "Alice compró Ronda de Valencia.",
    updatedAt: turnTime,
  });
  turnBatch.update(matchRef.collection("players").doc(ALICE_UID), {
    boardPosition: 1,
    balance: 1440,
    updatedAt: turnTime,
  });
  turnBatch.update(matchRef.collection("properties").doc("1"), {
    ownerId: ALICE_UID,
    houses: 1,
    mortgaged: false,
    updatedAt: turnTime,
  });
  await assertSucceeds(turnBatch.commit());

  // Reject immutable seatOrder/tileIndex tampering
  await assertFails(
    bobDb.collection("online_matches").doc("MNP4K2").collection("players").doc(BOB_UID).update({
      seatOrder: 0,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("online_matches").doc("MNP4K2").collection("properties").doc("1").update({
      tileIndex: 3,
      updatedAt: pastDate(500),
    })
  );

  // 5. Terminal state lock: transition to FINISHED locks subsequent edits
  await assertSucceeds(
    aliceDb.collection("online_matches").doc("MNP4K2").update({
      status: "FINISHED",
      turnPhase: "GAME_OVER",
      winnerId: ALICE_UID,
      lastLogMessage: "¡Alice gana la partida!",
      updatedAt: pastDate(300),
    })
  );
  await assertFails(
    bobDb.collection("online_matches").doc("MNP4K2").update({
      lastLogMessage: "Tamper after finish",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    aliceDb.collection("online_matches").doc("MNP4K2").collection("players").doc(ALICE_UID).update({
      balance: 9999,
      updatedAt: pastDate(100),
    })
  );
});

test("Real-time chat messages enforce room membership, senderUid integrity, length limits, and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("online_matches").doc("CHAT99").set(buildValidMatchCreate(ALICE_UID, "CHAT99"))
  );
  await assertSucceeds(
    bobDb.collection("online_matches").doc("CHAT99").update({
      memberUids: [ALICE_UID, BOB_UID],
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "HAT", colorHex: 0xFFD32F2F },
        { userId: BOB_UID, username: "Bob", token: "CAR", colorHex: 0xFF1976D2 },
      ],
      lastLogMessage: "Bob se unió.",
      updatedAt: pastDate(2000),
    })
  );

  const memberUids = [ALICE_UID, BOB_UID];
  const msgRef = aliceDb.collection("online_matches").doc("CHAT99").collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderColorHex: 0xFFD32F2F,
      senderToken: "HAT",
      text: "¡Hola Bob, buena suerte!",
      memberUids,
      createdAt: pastDate(1000),
    })
  );

  // Member Bob can query filtered messages; outsider Charlie cannot read, list, or write
  await assertSucceeds(
    bobDb.collection("online_matches").doc("CHAT99").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("online_matches").doc("CHAT99").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("online_matches").doc("CHAT99").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    charlieDb.collection("online_matches").doc("CHAT99").collection("messages").doc("msg_charlie").set({
      senderUid: CHARLIE_UID,
      senderName: "Charlie",
      senderColorHex: 0xFFEF6C00,
      senderToken: "DOG",
      text: "Intruso",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: pastDate(500),
    })
  );

  // Reject impersonation, empty/oversized messages, and update/delete tampering
  await assertFails(
    bobDb.collection("online_matches").doc("CHAT99").collection("messages").doc("msg_spoof").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderColorHex: 0xFFD32F2F,
      senderToken: "HAT",
      text: "Suplantación",
      memberUids,
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("online_matches").doc("CHAT99").collection("messages").doc("msg_empty").set({
      senderUid: BOB_UID,
      senderName: "Bob",
      senderColorHex: 0xFF1976D2,
      senderToken: "CAR",
      text: "",
      memberUids,
      createdAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("online_matches").doc("CHAT99").collection("messages").doc("msg_long").set({
      senderUid: BOB_UID,
      senderName: "Bob",
      senderColorHex: 0xFF1976D2,
      senderToken: "CAR",
      text: "x".repeat(281),
      memberUids,
      createdAt: pastDate(500),
    })
  );
  await assertFails(msgRef.update({ text: "Editado" }));
  await assertFails(msgRef.delete());
});

test("User achievements enforce strict owner-only access, valid keys, and immutability", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(2000);

  // Unauthenticated access denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("achievements").get()
  );

  // Empty collection query succeeds for owner Alice
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").get()
  );

  // Alice unlocks FIRST_PROPERTY and MAX_CASH_VICTORY
  const firstPropRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("achievements")
    .doc("FIRST_PROPERTY");
  await assertSucceeds(
    firstPropRef.set({
      userId: ALICE_UID,
      achievementKey: "FIRST_PROPERTY",
      title: "Primera Propiedad Comprada",
      description: "Adquiere tu primera propiedad en el tablero.",
      rewardCashRecord: 1440,
      unlocked: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("achievements")
      .doc("MAX_CASH_VICTORY")
      .set({
        userId: ALICE_UID,
        achievementKey: "MAX_CASH_VICTORY",
        title: "Victoria con Dinero Máximo",
        description: "Gana una partida superando $2,500 en efectivo.",
        rewardCashRecord: 3200,
        unlocked: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Cross-user Bob cannot read, list, or write Alice's achievements
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("achievements").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("achievements")
      .doc("FIRST_PROPERTY")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("achievements")
      .doc("FIRST_WIN")
      .set({
        userId: ALICE_UID,
        achievementKey: "FIRST_WIN",
        title: "Primera Victoria",
        description: "Gana una partida.",
        rewardCashRecord: 1500,
        unlocked: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Reject invalid achievement key, docId mismatch, extra id field, future timestamp, and update/delete
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("achievements")
      .doc("UNKNOWN_BADGE")
      .set({
        userId: ALICE_UID,
        achievementKey: "UNKNOWN_BADGE",
        title: "Hack",
        description: "Invalid",
        rewardCashRecord: 100,
        unlocked: true,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("achievements")
      .doc("FIRST_WIN")
      .set({
        id: "FIRST_WIN",
        userId: ALICE_UID,
        achievementKey: "FIRST_WIN",
        title: "Primera Victoria",
        description: "Gana una partida.",
        rewardCashRecord: 1500,
        unlocked: true,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("achievements")
      .doc("FIRST_HOTEL")
      .set({
        userId: ALICE_UID,
        achievementKey: "FIRST_HOTEL",
        title: "Magnate Hotelero",
        description: "Construye un hotel.",
        rewardCashRecord: 1800,
        unlocked: true,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: now,
      })
  );
  await assertFails(firstPropRef.update({ rewardCashRecord: 999999 }));
  await assertFails(firstPropRef.delete());
});

test("150-tile Mega board, 12 max players, limit modes, lapsCompleted, online trading, and new achievements succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(4000);

  const megaMatch = {
    ...buildValidMatchCreate(ALICE_UID, "MEGA15"),
    boardTheme: "MEGA_150",
    limitMode: "FAST",
    maxPlayers: 12,
    startingCash: 10000,
    lobbyPlayers: [
      { userId: ALICE_UID, username: "Alice", token: "BOLT", colorHex: 0xFFE91E63 },
    ],
  };
  await assertSucceeds(aliceDb.collection("online_matches").doc("MEGA15").set(megaMatch));

  await assertSucceeds(
    bobDb.collection("online_matches").doc("MEGA15").update({
      memberUids: [ALICE_UID, BOB_UID],
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "BOLT", colorHex: 0xFFE91E63 },
        { userId: BOB_UID, username: "Bob", token: "TRAIN", colorHex: 0xFF00838F },
      ],
      lastLogMessage: "Bob se unió.",
      updatedAt: pastDate(3000),
    })
  );

  const matchRef = aliceDb.collection("online_matches").doc("MEGA15");
  const startTime = pastDate(2000);
  const startBatch = aliceDb.batch();
  startBatch.update(matchRef, {
    status: "ACTIVE",
    turnPhase: "WAITING_FOR_ROLL",
    currentPlayerIndex: 0,
    turnCount: 1,
    chanceDeckOrder: [0, 1, 2],
    chestDeckOrder: [0, 1, 2],
    lastLogMessage: "Partida Mega 150 iniciada.",
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("players").doc(ALICE_UID), {
    userId: ALICE_UID,
    username: "Alice",
    boardPosition: 0,
    balance: 10000,
    token: "BOLT",
    colorHex: 0xFFE91E63,
    seatOrder: 0,
    jailed: false,
    jailTurns: 0,
    jailFreeCards: 0,
    lapsCompleted: 0,
    bankrupt: false,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: startTime,
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("players").doc(BOB_UID), {
    userId: BOB_UID,
    username: "Bob",
    boardPosition: 0,
    balance: 10000,
    token: "TRAIN",
    colorHex: 0xFF00838F,
    seatOrder: 1,
    jailed: false,
    jailTurns: 0,
    jailFreeCards: 0,
    lapsCompleted: 0,
    bankrupt: false,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: startTime,
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("properties").doc("149"), {
    tileIndex: 149,
    houses: 0,
    mortgaged: false,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: startTime,
    updatedAt: startTime,
  });
  await assertSucceeds(startBatch.commit());

  // Propose online trade and advance lapsCompleted beyond 5
  const tradeTime = pastDate(1000);
  await assertSucceeds(
    aliceDb.collection("online_matches").doc("MEGA15").update({
      pendingTradeFromId: ALICE_UID,
      pendingTradeToId: BOB_UID,
      pendingTradeOfferedTiles: [149],
      pendingTradeRequestedTiles: [],
      pendingTradeOfferedCash: 250,
      pendingTradeRequestedCash: 500,
      pendingTradeOfferedJailCards: 0,
      pendingTradeRequestedJailCards: 0,
      lastLogMessage: "Alice propuso intercambio a Bob.",
      updatedAt: tradeTime,
    })
  );
  await assertSucceeds(
    aliceDb.collection("online_matches").doc("MEGA15").collection("players").doc(ALICE_UID).update({
      boardPosition: 149,
      lapsCompleted: 6,
      updatedAt: tradeTime,
    })
  );

  // Reject out-of-range tileIndex 150
  await assertFails(
    aliceDb.collection("online_matches").doc("MEGA15").collection("properties").doc("150").set({
      tileIndex: 150,
      houses: 0,
      mortgaged: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: tradeTime,
      updatedAt: tradeTime,
    })
  );

  // New achievement keys allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("OWN_ANACO").set({
      userId: ALICE_UID,
      achievementKey: "OWN_ANACO",
      title: "Orgullo de Anaco",
      description: "Adquiere la ciudad de Anaco.",
      rewardCashRecord: 10000,
      unlocked: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("achievements").doc("LAP_6_INFLATION").set({
      userId: ALICE_UID,
      achievementKey: "LAP_6_INFLATION",
      title: "Inflación Criolla",
      description: "Supera la vuelta 5 en modo infinito.",
      rewardCashRecord: 10000,
      unlocked: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Host can kick guest from WAITING room while non-hosts are denied, and MatchPlayer enforces inventory/inactivity/expulsion bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("online_matches").doc("KICK01").set(buildValidMatchCreate(ALICE_UID, "KICK01"))
  );
  await assertSucceeds(
    bobDb.collection("online_matches").doc("KICK01").update({
      memberUids: [ALICE_UID, BOB_UID],
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "HAT", colorHex: 0xFFD32F2F },
        { userId: BOB_UID, username: "Bob", token: "CAR", colorHex: 0xFF1976D2 },
      ],
      lastLogMessage: "Bob se unió.",
      updatedAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    charlieDb.collection("online_matches").doc("KICK01").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "HAT", colorHex: 0xFFD32F2F },
        { userId: BOB_UID, username: "Bob", token: "CAR", colorHex: 0xFF1976D2 },
        { userId: CHARLIE_UID, username: "Charlie", token: "DOG", colorHex: 0xFF388E3C },
      ],
      lastLogMessage: "Charlie se unió.",
      updatedAt: pastDate(3500),
    })
  );

  // Non-host Bob cannot kick Charlie
  await assertFails(
    bobDb.collection("online_matches").doc("KICK01").update({
      memberUids: [ALICE_UID, BOB_UID],
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "HAT", colorHex: 0xFFD32F2F },
        { userId: BOB_UID, username: "Bob", token: "CAR", colorHex: 0xFF1976D2 },
      ],
      lastLogMessage: "Bob intentó expulsar a Charlie.",
      updatedAt: pastDate(3000),
    })
  );

  // Host Alice cannot remove herself
  await assertFails(
    aliceDb.collection("online_matches").doc("KICK01").update({
      memberUids: [BOB_UID, CHARLIE_UID],
      lobbyPlayers: [
        { userId: BOB_UID, username: "Bob", token: "CAR", colorHex: 0xFF1976D2 },
        { userId: CHARLIE_UID, username: "Charlie", token: "DOG", colorHex: 0xFF388E3C },
      ],
      lastLogMessage: "Autoexpulsión inválida.",
      updatedAt: pastDate(3000),
    })
  );

  // Host Alice successfully kicks Charlie from WAITING room
  await assertSucceeds(
    aliceDb.collection("online_matches").doc("KICK01").update({
      memberUids: [ALICE_UID, BOB_UID],
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "HAT", colorHex: 0xFFD32F2F },
        { userId: BOB_UID, username: "Bob", token: "CAR", colorHex: 0xFF1976D2 },
      ],
      lastLogMessage: "El anfitrión expulsó a Charlie de la sala.",
      updatedAt: pastDate(2500),
    })
  );

  // Start match with Alice & Bob including new player fields
  const matchRef = aliceDb.collection("online_matches").doc("KICK01");
  const startTime = pastDate(2000);
  const startBatch = aliceDb.batch();
  startBatch.update(matchRef, {
    status: "ACTIVE",
    turnPhase: "WAITING_FOR_ROLL",
    currentPlayerIndex: 0,
    turnCount: 1,
    chanceDeckOrder: [0, 1, 2],
    chestDeckOrder: [0, 1, 2],
    lastLogMessage: "Iniciada.",
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("players").doc(ALICE_UID), {
    userId: ALICE_UID,
    username: "Alice",
    boardPosition: 0,
    balance: 1500,
    token: "HAT",
    colorHex: 0xFFD32F2F,
    seatOrder: 0,
    jailed: false,
    jailTurns: 0,
    jailFreeCards: 0,
    lapsCompleted: 0,
    inactiveTurns: 0,
    expelled: false,
    inventoryCards: ["PETROL_BONUS"],
    hasTaxShield: false,
    hasRentShield: false,
    bankrupt: false,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: startTime,
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("players").doc(BOB_UID), {
    userId: BOB_UID,
    username: "Bob",
    boardPosition: 0,
    balance: 1500,
    token: "CAR",
    colorHex: 0xFF1976D2,
    seatOrder: 1,
    jailed: false,
    jailTurns: 0,
    jailFreeCards: 0,
    lapsCompleted: 0,
    inactiveTurns: 0,
    expelled: false,
    inventoryCards: [],
    hasTaxShield: false,
    hasRentShield: false,
    bankrupt: false,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: startTime,
    updatedAt: startTime,
  });
  await assertSucceeds(startBatch.commit());

  // Valid update of inactivity, expulsion, and shields succeeds
  await assertSucceeds(
    matchRef.collection("players").doc(BOB_UID).update({
      inactiveTurns: 2,
      expelled: true,
      bankrupt: true,
      inventoryCards: ["ALCABALA_EXEMPTION", "RENT_DISCOUNT_SHIELD"],
      hasTaxShield: true,
      hasRentShield: true,
      updatedAt: pastDate(1000),
    })
  );

  // Out-of-bounds inactiveTurns (3) or oversized inventory (>16) fail
  await assertFails(
    matchRef.collection("players").doc(ALICE_UID).update({
      inactiveTurns: 3,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    matchRef.collection("players").doc(ALICE_UID).update({
      inventoryCards: new Array(17).fill("PETROL_BONUS"),
      updatedAt: pastDate(500),
    })
  );
});

test("New board themes CARIBE_60, ANDES_LLANOS_100, and PETROLERO_120 succeed while unknown boardTheme fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const validNewThemes = [
    { code: "CAR60A", theme: "CARIBE_60", maxPlayers: 6 },
    { code: "AND100", theme: "ANDES_LLANOS_100", maxPlayers: 10 },
    { code: "PET120", theme: "PETROLERO_120", maxPlayers: 12 },
  ];

  for (const item of validNewThemes) {
    await assertSucceeds(
      aliceDb.collection("online_matches").doc(item.code).set({
        ...buildValidMatchCreate(ALICE_UID, item.code),
        boardTheme: item.theme,
        maxPlayers: item.maxPlayers,
      })
    );
  }

  await assertFails(
    aliceDb.collection("online_matches").doc("BAD999").set({
      ...buildValidMatchCreate(ALICE_UID, "BAD999"),
      boardTheme: "UNKNOWN_BOARD_999",
    })
  );
});

test("Host can manage AI bots, start 1-human + bot match, and enforce custom room rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Invalid custom rules are rejected on create
  await assertFails(
    aliceDb.collection("online_matches").doc("BADRULE").set({
      ...buildValidMatchCreate(ALICE_UID, "BADRULE"),
      turnTimerSeconds: 10,
    })
  );
  await assertFails(
    aliceDb.collection("online_matches").doc("BADSAL").set({
      ...buildValidMatchCreate(ALICE_UID, "BADSAL"),
      goSalaryBase: 999,
    })
  );

  // Valid custom rules room succeeds
  const customMatch = {
    ...buildValidMatchCreate(ALICE_UID, "BOTS01"),
    turnTimerSeconds: 45,
    goSalaryBase: 300,
    lapInflationEnabled: false,
  };
  await assertSucceeds(aliceDb.collection("online_matches").doc("BOTS01").set(customMatch));

  // Mutating immutable custom rules fails
  await assertFails(
    aliceDb.collection("online_matches").doc("BOTS01").update({
      goSalaryBase: 400,
      updatedAt: pastDate(3000),
    })
  );

  // Non-host Bob cannot add bots to Alice's room
  await assertFails(
    bobDb.collection("online_matches").doc("BOTS01").update({
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "HAT", colorHex: 0xFFD32F2F, bot: false },
        { userId: "bot_1", username: "Bot 1 (IA)", token: "CAR", colorHex: 0xFF1976D2, bot: true },
      ],
      lastLogMessage: "Intruso bot.",
      updatedAt: pastDate(2500),
    })
  );

  // Host Alice adds AI bot in WAITING room
  await assertSucceeds(
    aliceDb.collection("online_matches").doc("BOTS01").update({
      lobbyPlayers: [
        { userId: ALICE_UID, username: "Alice", token: "HAT", colorHex: 0xFFD32F2F, bot: false },
        { userId: "bot_1", username: "Sofía (IA)", token: "CAR", colorHex: 0xFF1976D2, bot: true },
      ],
      lastLogMessage: "Bot Sofía (IA) añadido.",
      updatedAt: pastDate(2000),
    })
  );

  // Host Alice starts 1-human + 1-bot match atomically
  const startTime = pastDate(1500);
  const matchRef = aliceDb.collection("online_matches").doc("BOTS01");
  const startBatch = aliceDb.batch();
  startBatch.update(matchRef, {
    status: "ACTIVE",
    turnPhase: "WAITING_FOR_ROLL",
    currentPlayerIndex: 0,
    turnCount: 1,
    chanceDeckOrder: [0, 1, 2],
    chestDeckOrder: [0, 1, 2],
    lastLogMessage: "¡Partida con IA iniciada!",
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("players").doc(ALICE_UID), {
    userId: ALICE_UID,
    username: "Alice",
    boardPosition: 0,
    balance: 1500,
    token: "HAT",
    colorHex: 0xFFD32F2F,
    seatOrder: 0,
    bot: false,
    jailed: false,
    jailTurns: 0,
    jailFreeCards: 0,
    lapsCompleted: 0,
    bankrupt: false,
    memberUids: [ALICE_UID],
    createdAt: startTime,
    updatedAt: startTime,
  });
  startBatch.set(matchRef.collection("players").doc("bot_1"), {
    userId: "bot_1",
    username: "Sofía (IA)",
    boardPosition: 0,
    balance: 1500,
    token: "CAR",
    colorHex: 0xFF1976D2,
    seatOrder: 1,
    bot: true,
    jailed: false,
    jailTurns: 0,
    jailFreeCards: 0,
    lapsCompleted: 0,
    bankrupt: false,
    memberUids: [ALICE_UID],
    createdAt: startTime,
    updatedAt: startTime,
  });
  await assertSucceeds(startBatch.commit());

  // Host updates bot state cleanly; invalid non-bot_* spoofing fails
  await assertSucceeds(
    matchRef.collection("players").doc("bot_1").update({
      boardPosition: 6,
      balance: 1400,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    matchRef.collection("players").doc("rogue_user").set({
      userId: "rogue_user",
      username: "FakeBot",
      boardPosition: 0,
      balance: 1500,
      token: "DOG",
      colorHex: 0xFF388E3C,
      seatOrder: 2,
      bot: true,
      jailed: false,
      jailTurns: 0,
      jailFreeCards: 0,
      bankrupt: false,
      memberUids: [ALICE_UID],
      createdAt: startTime,
      updatedAt: startTime,
    })
  );
});

test("User mapStats and global leaderboard enforce owner writes and signed-in reads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      playerName: "Alice",
      favoriteToken: "DIAMOND",
      gamesPlayed: 4,
      gamesWon: 3,
      totalPropertiesAccumulated: 18,
      totalPlayTimeMillis: 240000,
      highestNetWorth: 5200,
      mapStats: {
        CLASSIC_40: { gamesPlayed: 2, gamesWon: 2, highestNetWorth: 3400 },
        VENEZUELA_80: { gamesPlayed: 2, gamesWon: 1, highestNetWorth: 5200 },
      },
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      playerName: "Alice",
      favoriteToken: "DIAMOND",
      gamesPlayed: 4,
      gamesWon: 3,
      totalPropertiesAccumulated: 18,
      highestNetWorth: 5200,
      winRatePercent: 75,
      mapStats: {
        CLASSIC_40: { gamesPlayed: 2, gamesWon: 2, highestNetWorth: 3400 },
        VENEZUELA_80: { gamesPlayed: 2, gamesWon: 1, highestNetWorth: 5200 },
      },
      createdAt: now,
      updatedAt: now,
    })
  );

  // Signed-in Bob can read & query leaderboard, unauth is denied
  await assertSucceeds(bobDb.collection("leaderboard").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("leaderboard").get());
  await assertFails(unauthDb.collection("leaderboard").get());

  // Cross-user write & schema violation denied on leaderboard
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      gamesWon: 99,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      playerName: "Bob",
      favoriteToken: "CAR",
      gamesPlayed: 1,
      gamesWon: 5,
      totalPropertiesAccumulated: 1,
      highestNetWorth: 1000,
      winRatePercent: 100,
      createdAt: now,
      updatedAt: now,
    })
  );
});





