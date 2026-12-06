const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_contractor_1";
const BOB_UID = "bob_contractor_2";
const ADMIN_UID = "admin_amr_1";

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

test("Unauthenticated user cannot read or write WIRs or soil tests", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("wirs").get());
  await assertFails(unauth.collection("soil_tests").get());
  await assertFails(
    unauth.collection("wirs").doc("wir_1").set({
      userId: ALICE_UID,
      memberUids: [ALICE_UID],
      reqNo: "P1-KH-0001",
      projectId: "P1",
      companyId: "الخليج",
      targetType: "ROAD_SEGMENT",
      roadCode: "SR2",
      element: "Right",
      layerCode: "g1",
      fromStationM: 40,
      toStationM: 160,
      status: "SUBMITTED",
      overallOutcome: "PENDING",
      attemptNo: 1,
      version: 1,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile prevents self-escalation to SUPER_ADMIN or active contractor", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Self-assigning SUPER_ADMIN must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      affiliation: "CONTRACTOR_COMPANY",
      entityName: "شركة الفتح",
      role: "SUPER_ADMIN",
      companyId: "الفتح",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid pending contractor registration succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      affiliation: "CONTRACTOR_COMPANY",
      entityName: "شركة الفتح",
      role: "CONTRACTOR",
      companyId: "الفتح",
      active: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Updating own role/active fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      active: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Verified admin email can activate user and read profiles; spoofed unverified email fails", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      affiliation: "CONTRACTOR_COMPANY",
      entityName: "شركة الفتح",
      role: "CONTRACTOR",
      companyId: "الفتح",
      active: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const spoofedAdmin = testEnv.authenticatedContext("spoof_1", {
    email: "amerhussine9@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdmin.collection("users").doc(ALICE_UID).get());

  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: "amerhussine9@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(realAdmin.collection("users").doc(ALICE_UID).update({
    active: true,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Contractor WIR create, partial update, terminal lock, and cross-company isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Valid create (no @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("wirs").doc("wir_101").set({
      userId: ALICE_UID,
      memberUids: [ALICE_UID],
      reqNo: "P1-KH-0101",
      projectId: "P1",
      companyId: "الخليج",
      targetType: "ROAD_SEGMENT",
      roadCode: "SR2",
      element: "Right",
      layerCode: "g1",
      layerDepthM: 0.25,
      fromStationM: 40,
      toStationM: 160,
      widthM: 7.0,
      inspectionDescription: "دمك - مساحة",
      status: "SUBMITTED",
      overallOutcome: "PENDING",
      attemptNo: 1,
      version: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shadow field "id" rejected
  await assertFails(
    aliceDb.collection("wirs").doc("wir_102").set({
      id: "wir_102",
      userId: ALICE_UID,
      memberUids: [ALICE_UID],
      reqNo: "P1-KH-0102",
      projectId: "P1",
      companyId: "الخليج",
      targetType: "ROAD_SEGMENT",
      roadCode: "SR2",
      element: "Right",
      layerCode: "g1",
      fromStationM: 160,
      toStationM: 280,
      status: "SUBMITTED",
      overallOutcome: "PENDING",
      attemptNo: 1,
      version: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid station range (to <= from) rejected
  await assertFails(
    aliceDb.collection("wirs").doc("wir_103").set({
      userId: ALICE_UID,
      memberUids: [ALICE_UID],
      reqNo: "P1-KH-0103",
      projectId: "P1",
      companyId: "الخليج",
      targetType: "ROAD_SEGMENT",
      roadCode: "SR2",
      element: "Right",
      layerCode: "g1",
      fromStationM: 200,
      toStationM: 100,
      status: "SUBMITTED",
      overallOutcome: "PENDING",
      attemptNo: 1,
      version: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot get, list unfiltered, or update Alice's WIR
  await assertFails(bobDb.collection("wirs").doc("wir_101").get());
  await assertFails(bobDb.collection("wirs").get());
  await assertFails(bobDb.collection("wirs").doc("wir_101").update({
    status: "DECIDED",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Alice's scoped query succeeds
  await assertSucceeds(aliceDb.collection("wirs").where("memberUids", "array-contains", ALICE_UID).get());

  // Transition to DECIDED succeeds, then terminal lock blocks further updates
  await assertSucceeds(
    aliceDb.collection("wirs").doc("wir_101").update({
      status: "DECIDED",
      overallOutcome: "APPROVED",
      version: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("wirs").doc("wir_101").update({
      overallOutcome: "NOT_APPROVED",
      version: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Audit logs are strictly append-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      entity: "WIR",
      entityId: "wir_101",
      action: "SUBMIT",
      actorRole: "CONTRACTOR",
      summary: "Submitted WIR SR2 0+040 to 0+160",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").update({ summary: "tampered" }));
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").delete());
});

test("Soil tests and lab tests enforce ownership and immutable records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("lab_tests").doc("lab_1").set({
      userId: ALICE_UID,
      memberUids: [ALICE_UID],
      testNo: "LAB-G1-01",
      materialName: "تربة زلطية - طبقة أولى",
      layerCode: "g1",
      mdd: 2.12,
      omc: 8.5,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("soil_tests").doc("soil_1").set({
      userId: ALICE_UID,
      memberUids: [ALICE_UID],
      testNo: "SC-001",
      wirId: "wir_101",
      companyId: "الخليج",
      roadCode: "SR2",
      layerCode: "g1",
      stationM: 120.0,
      dryDensity: 2.09,
      moisturePct: 8.2,
      mdd: 2.12,
      compactionPct: 98.58,
      requiredPct: 98.0,
      passed: true,
      oversizeCorrected: false,
      operatorName: "م. أحمد",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("soil_tests").doc("soil_1").get());
  await assertFails(aliceDb.collection("soil_tests").doc("soil_1").update({ passed: false }));
});
