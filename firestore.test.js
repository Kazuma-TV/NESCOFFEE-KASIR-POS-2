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
const VALID_SHA = "a".repeat(64);

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function validMeta(created, updated = created) {
  return {
    schemaVersion: 2,
    appVersion: "2.0.2",
    chunkCount: 1,
    sha256: VALID_SHA,
    rawBytes: 1024,
    storeName: "Nescaffee Kasir",
    createdAt: created,
    updatedAt: updated,
  };
}

test("Unauthenticated user cannot read or write backups or chunks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").set(validMeta(ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest").collection("chunks").get()
  );
});

test("Owner can create, update (keeping createdAt), read, list, and delete backup meta and chunks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const metaRef = aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest");
  const chunkRef = metaRef.collection("chunks").doc("0");

  await assertSucceeds(
    chunkRef.set({ index: 0, data: "H4sIAAAAAAAAA0tOLsosLgYA", updatedAt: created })
  );
  await assertSucceeds(
    chunkRef.update({ index: 0, data: "H4sIAAAAAAAAA0tOLsosLgYB", updatedAt: updated })
  );
  await assertSucceeds(metaRef.set(validMeta(created)));
  await assertSucceeds(metaRef.get());
  await assertSucceeds(metaRef.collection("chunks").get());
  await assertSucceeds(
    metaRef.update({
      schemaVersion: 2,
      appVersion: "2.0.2",
      chunkCount: 1,
      sha256: "b".repeat(64),
      rawBytes: 2048,
      storeName: "Nescaffee Pusat",
      updatedAt: updated,
    })
  );
  await assertSucceeds(chunkRef.delete());
  await assertSucceeds(metaRef.delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const bobMeta = ctx.firestore().collection("users").doc(BOB_UID).collection("backups").doc("latest");
    const ts = new Date(Date.now() - 5000);
    await bobMeta.set(validMeta(ts));
    await bobMeta.collection("chunks").doc("0").set({ index: 0, data: "abc", updatedAt: ts });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobMeta = aliceDb.collection("users").doc(BOB_UID).collection("backups").doc("latest");
  await assertFails(bobMeta.get());
  await assertFails(bobMeta.collection("chunks").get());
  await assertFails(bobMeta.update({ storeName: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobMeta.delete());
});

test("Rejects immutable createdAt mutation, ghost fields, future timestamps, and invalid SHA-256", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const metaRef = aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("latest");
  await assertSucceeds(metaRef.set(validMeta(created)));

  await assertFails(
    metaRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("ghost").set({
      ...validMeta(created),
      isAdmin: true,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("future").set(
      validMeta(new Date(Date.now() + 60000))
    )
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("badsha").set({
      ...validMeta(created),
      sha256: "not-a-sha",
    })
  );
});
