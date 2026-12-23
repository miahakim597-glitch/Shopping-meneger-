const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "FlV9o9TyHGS1UbdpXPbkbL3khZe2";
const OTHER_UID = "unauthorized_user_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot read or write profile or backups", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").doc(SUPER_ADMIN_UID).collection("backups").get());
  await assertFails(
    unauthDb.collection("shops").doc(SUPER_ADMIN_UID).collection("profile").doc("main").set({
      ownerUid: SUPER_ADMIN_UID,
      shopName: "HAKIM SHOP MANAGER",
      language: "bn",
      currency: "৳",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Non-Super-Admin authenticated user is denied even under their own UID", async () => {
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(
    otherDb.collection("shops").doc(OTHER_UID).collection("profile").doc("main").set({
      ownerUid: OTHER_UID,
      shopName: "HAKIM SHOP MANAGER",
      language: "bn",
      currency: "৳",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(otherDb.collection("shops").doc(SUPER_ADMIN_UID).collection("backups").get());
});

test("Super Admin UID can create and update shop profile and cloud backups", async () => {
  const adminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("shops").doc(SUPER_ADMIN_UID).collection("profile").doc("main").set({
      ownerUid: SUPER_ADMIN_UID,
      shopName: "HAKIM SHOP MANAGER",
      ownerEmail: "miahakim597@gmail.com",
      language: "bn",
      currency: "৳",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("shops").doc(SUPER_ADMIN_UID).collection("profile").doc("main").update({
      language: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    adminDb.collection("shops").doc(SUPER_ADMIN_UID).collection("backups").doc("backup_001").set({
      ownerUid: SUPER_ADMIN_UID,
      fileName: "hakim_backup_001.json",
      recordCount: 12,
      checksum: "abc123456789",
      summary: { products: 5, sales: 7 },
      snapshot: { version: 1 },
      appVersion: "1.0",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    adminDb.collection("shops").doc(SUPER_ADMIN_UID).collection("backups").get()
  );

  // Reject wrong business name
  await assertFails(
    adminDb.collection("shops").doc(SUPER_ADMIN_UID).collection("profile").doc("main").update({
      shopName: "OTHER SHOP",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    adminDb.collection("shops").doc(SUPER_ADMIN_UID).collection("backups").doc("backup_002").set({
      ownerUid: SUPER_ADMIN_UID,
      fileName: "hakim_backup_002.json",
      recordCount: 1,
      checksum: "abc123456789",
      summary: {},
      snapshot: {},
      ghostField: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});
