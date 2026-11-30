const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_office_uid";
const BOB_UID = "bob_office_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const defaultEmpPerms = {
  canCreateOrder: true,
  canDispatchWa: true,
  canViewCommission: true,
  canViewCustomers: true,
  canCancelOwnOrder: false,
};

const defaultDrvPerms = {
  canAcceptOrder: true,
  canRejectOrder: true,
  canMarkDelivered: true,
  canViewEarnings: true,
  canSeeCustomerPhone: true,
  canUseWhatsApp: true,
};

const defaultCustPerms = {
  canPlaceOrder: true,
  canNegotiatePrice: true,
  canUseMap: true,
  canViewHistory: true,
};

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("office")
      .set({
        userId: ALICE_UID,
        ownerUser: "atef",
        ownerPin: "8080",
        ownerPhone: "201274823330",
        baseFare: 10,
        perKmFare: 5,
        orderSeq: 1,
        empDefaultPerms: defaultEmpPerms,
        drvDefaultPerms: defaultDrvPerms,
        custDefaultPerms: defaultCustPerms,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("OfficeSettings: owner create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  const settingsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("office");

  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      ownerUser: "atef",
      ownerPin: "8080",
      ownerPhone: "201274823330",
      baseFare: 10,
      perKmFare: 5,
      orderSeq: 1,
      empDefaultPerms: defaultEmpPerms,
      drvDefaultPerms: defaultDrvPerms,
      custDefaultPerms: defaultCustPerms,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update on fare settings succeeds
  await assertSucceeds(
    settingsRef.update({
      baseFare: 15,
      perKmFare: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field rejected
  await assertFails(
    settingsRef.update({
      ghostAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or write Alice's settings
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("office")
      .get()
  );
});

test("Customers, Employees, and Drivers: Kotlin-mirrored create, update, and invalid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Customer create (omits optional customPerms)
  const custRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("customers")
    .doc("cust_1");
  await assertSucceeds(
    custRef.set({
      userId: ALICE_UID,
      name: "أحمد علي",
      phone: "201112223334",
      address: "المعادي",
      activeAccount: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer update with customPerms
  await assertSucceeds(
    custRef.update({
      activeAccount: false,
      customPerms: defaultCustPerms,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject storing `@DocumentId` `id` field inside document
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customers")
      .doc("cust_2")
      .set({
        id: "cust_2",
        userId: ALICE_UID,
        name: "سعيد",
        phone: "201112223335",
        address: "الجيزة",
        activeAccount: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Employee create & partial status toggle
  const empRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("employees")
    .doc("emp_1");
  await assertSucceeds(
    empRef.set({
      userId: ALICE_UID,
      name: "محمود حسن",
      phone: "201012345678",
      address: "القاهرة",
      notes: "موظف أول",
      pin: "1234",
      photoBase64: "",
      activeAccount: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    empRef.update({
      activeAccount: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Driver create & cross-user read denial
  const drvRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("drivers")
    .doc("drv_1");
  await assertSucceeds(
    drvRef.set({
      userId: ALICE_UID,
      name: "إبراهيم سعيد",
      phone: "201098765432",
      car: "موتوسيكل",
      address: "الجيزة",
      pin: "",
      photoBase64: "",
      activeAccount: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("drivers").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("drivers").get()
  );
});

test("DeliveryOrders: lifecycle transitions, terminal state locking, and query parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const orderRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("orders")
    .doc("order_1");

  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      orderNumber: 1,
      source: "customer",
      customerId: "cust_1",
      customerName: "أحمد علي",
      customerPhone: "201112223334",
      customerAddress: "المعادي",
      employeeId: "",
      driverId: "",
      fromLocation: "المعادي",
      toLocation: "التجمع الخامس",
      pickupCoords: "29.96,31.25",
      dropoffCoords: "30.01,31.43",
      distanceKm: 12.5,
      customerOffer: 72.5,
      fairPrice: 72.5,
      total: 72.5,
      driverShare: 36.25,
      employeeShare: 18.13,
      ownerShare: 18.13,
      notes: "توصيل سريع",
      negotiationStatus: "طلب عميل جديد",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Assign employee and driver
  await assertSucceeds(
    orderRef.update({
      employeeId: "emp_1",
      driverId: "drv_1",
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Driver accepts
  await assertSucceeds(
    orderRef.update({
      driverId: "drv_1",
      status: "accepted",
      negotiationStatus: "تم قبول السعر",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Mark delivered (terminal)
  await assertSucceeds(
    orderRef.update({
      status: "delivered",
      negotiationStatus: "تم التسليم",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Subsequent updates to terminal order must fail
  await assertFails(
    orderRef.update({
      status: "pending",
      negotiationStatus: "إعادة فتح",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("order_future")
      .set({
        userId: ALICE_UID,
        orderNumber: 2,
        source: "owner",
        customerId: "",
        customerName: "عميل",
        customerPhone: "",
        customerAddress: "",
        employeeId: "",
        driverId: "",
        fromLocation: "أ",
        toLocation: "ب",
        pickupCoords: "",
        dropoffCoords: "",
        distanceKm: 5,
        customerOffer: 35,
        fairPrice: 35,
        total: 35,
        driverShare: 17.5,
        employeeShare: 8.75,
        ownerShare: 8.75,
        notes: "",
        negotiationStatus: "قيد المفاوضة",
        status: "pending",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});
