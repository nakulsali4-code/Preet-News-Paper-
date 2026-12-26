const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CREATOR_UID = "creator_nakul_uid";
const CREATOR_EMAIL = "nakulsali4@gmail.com";
const STAFF_UID = "staff_sandip_uid";
const STAFF_EMAIL = "sandip.staff@gmail.com";
const OTHER_UID = "other_user_uid";
const OTHER_EMAIL = "outsider@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function creatorDb() {
  return testEnv
    .authenticatedContext(CREATOR_UID, {
      email: CREATOR_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function staffDb(email = STAFF_EMAIL, verified = true, uid = STAFF_UID) {
  return testEnv
    .authenticatedContext(uid, {
      email,
      email_verified: verified,
    })
    .firestore();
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

test("Unauthenticated user cannot read or write allowed_emails", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("allowed_emails").doc(STAFF_EMAIL).get());
  await assertFails(unauthDb.collection("allowed_emails").get());
  await assertFails(
    unauthDb.collection("allowed_emails").doc(STAFF_EMAIL).set({
      email: STAFF_EMAIL,
      label: "Sandip",
      active: true,
      addedBy: CREATOR_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing with email_verified=false is denied even for creator email", async () => {
  const spoofDb = staffDb(CREATOR_EMAIL, false, "spoof_uid");
  await assertFails(spoofDb.collection("allowed_emails").get());
  await assertFails(
    spoofDb.collection("allowed_emails").doc(STAFF_EMAIL).set({
      email: STAFF_EMAIL,
      label: "Spoofed",
      active: true,
      addedBy: "spoof_uid",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Creator can create, list, update, and delete approved emails", async () => {
  const db = creatorDb();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    db.collection("allowed_emails").doc(STAFF_EMAIL).set({
      email: STAFF_EMAIL,
      label: "Sandip (Owner)",
      active: true,
      addedBy: CREATOR_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(db.collection("allowed_emails").get());

  // Partial update mirroring Kotlin AllowedEmailsRepository.setEmailActive
  await assertSucceeds(
    db.collection("allowed_emails").doc(STAFF_EMAIL).update({
      active: false,
      label: "Sandip (Paused)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    db.collection("allowed_emails").doc(STAFF_EMAIL).update({
      active: true,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("allowed_emails").doc(STAFF_EMAIL).update({
      active: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable field mutation
  await assertFails(
    db.collection("allowed_emails").doc(STAFF_EMAIL).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(db.collection("allowed_emails").doc(STAFF_EMAIL).delete());
});

test("Creator cannot write extra @DocumentId 'id' field or mismatched email", async () => {
  const db = creatorDb();
  const past = new Date(Date.now() - 5000);

  await assertFails(
    db.collection("allowed_emails").doc(STAFF_EMAIL).set({
      id: STAFF_EMAIL,
      email: STAFF_EMAIL,
      label: "Sandip",
      active: true,
      addedBy: CREATOR_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    db.collection("allowed_emails").doc(STAFF_EMAIL).set({
      email: OTHER_EMAIL,
      label: "Mismatch",
      active: true,
      addedBy: CREATOR_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Staff user can get only their own approval doc and cannot list/read others/write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    const past = new Date(Date.now() - 5000);
    await adminDb.collection("allowed_emails").doc(STAFF_EMAIL).set({
      email: STAFF_EMAIL,
      label: "Sandip",
      active: true,
      addedBy: CREATOR_UID,
      createdAt: past,
      updatedAt: past,
    });
    await adminDb.collection("allowed_emails").doc(OTHER_EMAIL).set({
      email: OTHER_EMAIL,
      label: "Other",
      active: false,
      addedBy: CREATOR_UID,
      createdAt: past,
      updatedAt: past,
    });
  });

  const db = staffDb(STAFF_EMAIL, true, STAFF_UID);

  // Can read own approval doc
  await assertSucceeds(db.collection("allowed_emails").doc(STAFF_EMAIL).get());

  // Cannot read someone else's email doc (PII isolation)
  await assertFails(db.collection("allowed_emails").doc(OTHER_EMAIL).get());

  // Cannot list all emails
  await assertFails(db.collection("allowed_emails").get());

  // Cannot approve self or modify own doc
  await assertFails(
    db.collection("allowed_emails").doc(STAFF_EMAIL).update({
      active: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    db.collection("allowed_emails").doc(OTHER_EMAIL).set({
      email: OTHER_EMAIL,
      label: "Hacked",
      active: true,
      addedBy: STAFF_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(db.collection("allowed_emails").doc(STAFF_EMAIL).delete());
});

test("app_config/update: verified staff can get, only creator can write valid config", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const cDb = creatorDb();
  const sDb = staffDb(STAFF_EMAIL, true, STAFF_UID);
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("app_config").doc("update").get());
  await assertFails(
    sDb.collection("app_config").doc("update").set({
      target: "evil/repo",
      updatedBy: STAFF_UID,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    cDb.collection("app_config").doc("update").set({
      target: "nakulsali4-code/preet-newspaper",
      updatedBy: CREATOR_UID,
      updatedAt: past,
    })
  );

  await assertSucceeds(sDb.collection("app_config").doc("update").get());
  await assertFails(sDb.collection("app_config").get());
  await assertFails(sDb.collection("app_config").doc("other").get());
  await assertFails(
    cDb.collection("app_config").doc("update").update({
      target: "nakulsali4-code/preet-v2",
      updatedBy: CREATOR_UID,
      extra: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    cDb.collection("app_config").doc("update").update({
      target: "nakulsali4-code/preet-v2",
      updatedBy: CREATOR_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
