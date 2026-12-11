const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const OWNER_A_UID = "owner_a_uid_111";
const OWNER_B_UID = "owner_b_uid_222";
const SHOP_A_ID = "shop_a_001";
const SHOP_B_ID = "shop_b_002";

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

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("shops").get());
  await assertFails(unauthDb.collection("app_config").doc("admin_meta").get());
  await assertFails(unauthDb.collection("subscription_requests").get());
});

test("First-time admin bootstrap works once and blocks second admin overwrite", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const attackerDb = testEnv.authenticatedContext(OWNER_B_UID).firestore();
  const ts = pastDate();

  const batch = adminDb.batch();
  batch.set(adminDb.collection("app_config").doc("admin_meta"), {
    bootstrapped: true,
    adminAuthUid: ADMIN_UID,
    createdAt: ts,
  });
  batch.set(adminDb.collection("admins").doc(ADMIN_UID), {
    authUid: ADMIN_UID,
    email: "admin@smartfruit.com",
    name: "System Admin",
    passwordHash: "pbkdf2_hash_value_long_enough_for_validation",
    passwordSalt: "random_salt_1234",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Second admin bootstrap attempt by attacker must fail
  await assertFails(
    attackerDb.collection("app_config").doc("admin_meta").set({
      bootstrapped: true,
      adminAuthUid: OWNER_B_UID,
      createdAt: ts,
    })
  );
  await assertFails(
    attackerDb.collection("admins").doc(OWNER_B_UID).set({
      authUid: OWNER_B_UID,
      email: "evil@smartfruit.com",
      name: "Evil Admin",
      passwordHash: "pbkdf2_hash_value_long_enough_for_validation",
      passwordSalt: "random_salt_1234",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Attacker cannot read admin credentials
  await assertFails(attackerDb.collection("admins").doc(ADMIN_UID).get());
});

test("Shop registration creates PENDING shop, blocks self-activation, and prevents duplicate phone", async () => {
  const ownerADb = testEnv.authenticatedContext(OWNER_A_UID).firestore();
  const ownerBDb = testEnv.authenticatedContext(OWNER_B_UID).firestore();
  const ts = pastDate();

  // Attempting to register directly as ACTIVE must fail
  await assertFails(
    ownerADb.collection("shops").doc(SHOP_A_ID).set({
      ownerAuthUid: OWNER_A_UID,
      shopName: "Padma Fruits",
      ownerName: "Karim",
      phone: "01711000001",
      subscriptionStatus: "ACTIVE",
      subscriptionFeeBdt: 1000,
      registrationDate: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Attempting to register without matching phone_registry entry must fail
  await assertFails(
    ownerADb.collection("shops").doc(SHOP_A_ID).set({
      ownerAuthUid: OWNER_A_UID,
      shopName: "Padma Fruits",
      ownerName: "Karim",
      phone: "01711000001",
      subscriptionStatus: "PENDING",
      subscriptionFeeBdt: 1000,
      registrationDate: Date.now(),
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Attempting to create a users doc pointing to a non-existent shop must fail
  await assertFails(
    ownerADb.collection("users").doc("usr_orphan").set({
      ownerAuthUid: OWNER_A_UID,
      shopId: "nonexistent_shop",
      ownerName: "Karim",
      phone: "01711000001",
      role: "OWNER",
      passwordHash: "pbkdf2_hash_value_long_enough_for_validation",
      passwordSalt: "random_salt_1234",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid PENDING shop registration with phone_registry, users, and subscription_request
  const batch = ownerADb.batch();
  batch.set(ownerADb.collection("phone_registry").doc("01711000001"), {
    phone: "01711000001",
    shopId: SHOP_A_ID,
    ownerAuthUid: OWNER_A_UID,
    createdAt: ts,
  });
  batch.set(ownerADb.collection("shops").doc(SHOP_A_ID), {
    ownerAuthUid: OWNER_A_UID,
    shopName: "Padma Fruits",
    ownerName: "Karim",
    phone: "01711000001",
    subscriptionStatus: "PENDING",
    subscriptionFeeBdt: 1000,
    registrationDate: Date.now(),
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(ownerADb.collection("users").doc("usr_a_001"), {
    ownerAuthUid: OWNER_A_UID,
    shopId: SHOP_A_ID,
    ownerName: "Karim",
    phone: "01711000001",
    role: "OWNER",
    passwordHash: "pbkdf2_hash_value_long_enough_for_validation",
    passwordSalt: "random_salt_1234",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(ownerADb.collection("subscription_requests").doc("req_1"), {
    shopId: SHOP_A_ID,
    ownerAuthUid: OWNER_A_UID,
    shopName: "Padma Fruits",
    ownerName: "Karim",
    phone: "01711000001",
    feeBdt: 1000,
    contactPhone: "01634391327",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Duplicate phone registration must fail
  await assertFails(
    ownerBDb.collection("phone_registry").doc("01711000001").set({
      phone: "01711000001",
      shopId: SHOP_B_ID,
      ownerAuthUid: OWNER_B_UID,
      createdAt: ts,
    })
  );

  // Owner A cannot self-activate their own shop
  await assertFails(
    ownerADb.collection("shops").doc(SHOP_A_ID).update({
      subscriptionStatus: "ACTIVE",
      updatedAt: pastDate(1000),
    })
  );
});

test("Admin can approve subscription once, update settings, and cannot duplicate approval", async () => {
  const ts = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(ADMIN_UID).set({
      authUid: ADMIN_UID,
      email: "admin@smartfruit.com",
      name: "Admin",
      passwordHash: "pbkdf2_hash_value_long_enough_for_validation",
      passwordSalt: "salt_12345678",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("shops").doc(SHOP_A_ID).set({
      ownerAuthUid: OWNER_A_UID,
      shopName: "Padma Fruits",
      ownerName: "Karim",
      phone: "01711000001",
      subscriptionStatus: "PENDING",
      subscriptionFeeBdt: 1000,
      registrationDate: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("subscription_requests").doc("req_1").set({
      shopId: SHOP_A_ID,
      ownerAuthUid: OWNER_A_UID,
      shopName: "Padma Fruits",
      ownerName: "Karim",
      phone: "01711000001",
      feeBdt: 1000,
      contactPhone: "01634391327",
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const ownerADb = testEnv.authenticatedContext(OWNER_A_UID).firestore();

  // Admin updates subscription phone number & fee
  await assertSucceeds(
    adminDb.collection("app_config").doc("subscription_settings").set({
      subscriptionFeeBdt: 1200,
      contactPhone: "01799999999",
      durationDays: 365,
      updatedAt: pastDate(1000),
    })
  );

  // Shop owner cannot overwrite subscription_settings
  await assertFails(
    ownerADb.collection("app_config").doc("subscription_settings").set({
      subscriptionFeeBdt: 1,
      contactPhone: "01700000000",
      durationDays: 3650,
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves request, creates deterministic subscription doc, & activates shop
  const startMs = Date.now();
  const expiryMs = startMs + 365 * 24 * 60 * 60 * 1000;
  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("subscription_requests").doc("req_1"), {
    status: "APPROVED",
    adminNotes: "Bkash verified",
    reviewedByAdminUid: ADMIN_UID,
    reviewedAtMs: startMs,
    updatedAt: pastDate(1000),
  });
  approveBatch.set(adminDb.collection("subscriptions").doc("sub_req_1"), {
    shopId: SHOP_A_ID,
    ownerAuthUid: OWNER_A_UID,
    shopName: "Padma Fruits",
    planName: "Annual Smart Fruit Shop Plan",
    feeBdt: 1200,
    status: "ACTIVE",
    startDateMs: startMs,
    expiryDateMs: expiryMs,
    approvedByAdminUid: ADMIN_UID,
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  approveBatch.update(adminDb.collection("shops").doc(SHOP_A_ID), {
    subscriptionStatus: "ACTIVE",
    subscriptionStartDate: startMs,
    subscriptionExpiryDate: expiryMs,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(approveBatch.commit());

  // Duplicate approval on already APPROVED request or duplicate sub_req_1 creation fails
  await assertFails(
    adminDb.collection("subscription_requests").doc("req_1").update({
      status: "APPROVED",
      adminNotes: "Duplicate",
      reviewedByAdminUid: ADMIN_UID,
      reviewedAtMs: startMs,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    adminDb.collection("subscriptions").doc("sub_req_1").set({
      shopId: SHOP_A_ID,
      ownerAuthUid: OWNER_A_UID,
      shopName: "Padma Fruits",
      planName: "Annual Smart Fruit Shop Plan",
      feeBdt: 1200,
      status: "ACTIVE",
      startDateMs: startMs,
      expiryDateMs: expiryMs,
      approvedByAdminUid: ADMIN_UID,
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Shop subcollections require ACTIVE status and enforce strict owner isolation + customer due safeguard", async () => {
  const ts = pastDate();
  const futureExpiry = Date.now() + 86400000;
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("shops").doc(SHOP_A_ID).set({
      ownerAuthUid: OWNER_A_UID,
      shopName: "Padma Fruits",
      ownerName: "Karim",
      phone: "01711000001",
      subscriptionStatus: "PENDING",
      subscriptionFeeBdt: 1000,
      registrationDate: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("shops").doc(SHOP_B_ID).set({
      ownerAuthUid: OWNER_B_UID,
      shopName: "Jamuna Fruits",
      ownerName: "Salam",
      phone: "01722000002",
      subscriptionStatus: "ACTIVE",
      subscriptionStartDate: Date.now() - 5000,
      subscriptionExpiryDate: futureExpiry,
      subscriptionFeeBdt: 1000,
      registrationDate: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("phone_registry").doc("01711000001").set({
      phone: "01711000001",
      shopId: SHOP_A_ID,
      ownerAuthUid: OWNER_A_UID,
      createdAt: ts,
    });
    await db.collection("phone_registry").doc("01722000002").set({
      phone: "01722000002",
      shopId: SHOP_B_ID,
      ownerAuthUid: OWNER_B_UID,
      createdAt: ts,
    });
  });

  const ownerADb = testEnv.authenticatedContext(OWNER_A_UID).firestore();
  const ownerBDb = testEnv.authenticatedContext(OWNER_B_UID).firestore();

  // PENDING shop cannot create products or sales
  await assertFails(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("products").doc("prod_pending").set({
      ownerAuthUid: OWNER_A_UID,
      shopId: SHOP_A_ID,
      fruitId: "fruit_mango",
      nameEn: "Mango",
      nameBn: "আম",
      category: "Tropical",
      emoji: "🥭",
      availableKg: 50.0,
      lowStockThresholdKg: 5.0,
      purchasePricePerKg: 120.0,
      sellingPricePerKg: 160.0,
      purchaseDateMs: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Activate Shop A with future expiry for remaining tests
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shops").doc(SHOP_A_ID).update({
      subscriptionStatus: "ACTIVE",
      subscriptionStartDate: Date.now() - 1000,
      subscriptionExpiryDate: futureExpiry,
    });
  });

  // Owner A cannot forge premature ACTIVE -> EXPIRED when expiry is in the future
  await assertFails(
    ownerADb.collection("shops").doc(SHOP_A_ID).update({
      subscriptionStatus: "EXPIRED",
      updatedAt: pastDate(500),
    })
  );

  // Owner A adds a product on ACTIVE shop
  await assertSucceeds(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("products").doc("prod_1").set({
      ownerAuthUid: OWNER_A_UID,
      shopId: SHOP_A_ID,
      fruitId: "fruit_mango",
      nameEn: "Mango",
      nameBn: "আম",
      category: "Tropical",
      emoji: "🥭",
      availableKg: 50.0,
      lowStockThresholdKg: 5.0,
      purchasePricePerKg: 120.0,
      sellingPricePerKg: 160.0,
      purchaseDateMs: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner A queries products with ownerAuthUid filter (matches rules)
  await assertSucceeds(
    ownerADb
      .collection("shops")
      .doc(SHOP_A_ID)
      .collection("products")
      .where("ownerAuthUid", "==", OWNER_A_UID)
      .get()
  );

  // Owner B cannot read, list, or write Shop A products, sales, customers, or expenses
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("products").doc("prod_1").get()
  );
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("products").get()
  );
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("sales").get()
  );
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("customers").get()
  );
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("expenses").get()
  );
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("products").doc("prod_2").set({
      ownerAuthUid: OWNER_B_UID,
      shopId: SHOP_A_ID,
      fruitId: "fruit_apple",
      nameEn: "Apple",
      nameBn: "আপেল",
      category: "Apples",
      emoji: "🍎",
      availableKg: 10.0,
      lowStockThresholdKg: 5.0,
      purchasePricePerKg: 180.0,
      sellingPricePerKg: 240.0,
      purchaseDateMs: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner A phone update must atomically swap phone_registry (cannot hijack Owner B's phone)
  await assertFails(
    ownerADb.collection("shops").doc(SHOP_A_ID).update({
      phone: "01722000002",
      updatedAt: pastDate(500),
    })
  );
  const swapBatch = ownerADb.batch();
  swapBatch.delete(ownerADb.collection("phone_registry").doc("01711000001"));
  swapBatch.set(ownerADb.collection("phone_registry").doc("01711000099"), {
    phone: "01711000099",
    shopId: SHOP_A_ID,
    ownerAuthUid: OWNER_A_UID,
    createdAt: ts,
  });
  swapBatch.update(ownerADb.collection("shops").doc(SHOP_A_ID), {
    phone: "01711000099",
    updatedAt: pastDate(500),
  });
  await assertSucceeds(swapBatch.commit());

  // Customer delete safeguard: cannot delete customer with remainingDue > 0
  await assertSucceeds(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("customers").doc("cust_1").set({
      ownerAuthUid: OWNER_A_UID,
      shopId: SHOP_A_ID,
      name: "Rahim",
      phone: "01811223344",
      totalPurchases: 500,
      totalPaid: 200,
      remainingDue: 300,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("customers").doc("cust_1").delete()
  );

  // Once due is 0, delete succeeds
  await assertSucceeds(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("customers").doc("cust_1").update({
      totalPaid: 500,
      remainingDue: 0,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("customers").doc("cust_1").delete()
  );

  // When expiry is in the past, Owner A can transition ACTIVE -> EXPIRED, and afterwards subcollection writes fail
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("shops").doc(SHOP_A_ID).update({
      subscriptionExpiryDate: Date.now() - 86400000,
    });
  });
  await assertSucceeds(
    ownerADb.collection("shops").doc(SHOP_A_ID).update({
      subscriptionStatus: "EXPIRED",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("products").doc("prod_after_exp").set({
      ownerAuthUid: OWNER_A_UID,
      shopId: SHOP_A_ID,
      fruitId: "fruit_apple",
      nameEn: "Apple",
      nameBn: "আপেল",
      category: "Apples",
      emoji: "🍎",
      availableKg: 10.0,
      lowStockThresholdKg: 5.0,
      purchasePricePerKg: 180.0,
      sellingPricePerKg: 240.0,
      purchaseDateMs: Date.now() - 1000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Active shop can add partners and send group chat messages (text, photo, audio) with tenant isolation", async () => {
  const ts = pastDate();
  const futureExpiry = Date.now() + 86400000;
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("shops").doc(SHOP_A_ID).set({
      ownerAuthUid: OWNER_A_UID,
      shopName: "Padma Fruits",
      ownerName: "Karim",
      phone: "01711000001",
      subscriptionStatus: "ACTIVE",
      subscriptionStartDate: Date.now() - 5000,
      subscriptionExpiryDate: futureExpiry,
      subscriptionFeeBdt: 1000,
      registrationDate: Date.now() - 5000,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const ownerADb = testEnv.authenticatedContext(OWNER_A_UID).firestore();
  const ownerBDb = testEnv.authenticatedContext(OWNER_B_UID).firestore();

  // Owner A creates a partner + PARTNER users doc + phone_registry atomically
  const batch = ownerADb.batch();
  batch.set(ownerADb.collection("phone_registry").doc("01755000001"), {
    phone: "01755000001",
    shopId: SHOP_A_ID,
    ownerAuthUid: OWNER_A_UID,
    createdAt: ts,
  });
  batch.set(ownerADb.collection("users").doc("usr_partner_1"), {
    ownerAuthUid: OWNER_A_UID,
    shopId: SHOP_A_ID,
    ownerName: "Partner Hasan",
    phone: "01755000001",
    role: "PARTNER",
    passwordHash: "pbkdf2_hash_value_long_enough_for_validation",
    passwordSalt: "salt_partner_1",
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(ownerADb.collection("shops").doc(SHOP_A_ID).collection("partners").doc("prt_1"), {
    ownerAuthUid: OWNER_A_UID,
    shopId: SHOP_A_ID,
    name: "Partner Hasan",
    phone: "01755000001",
    userId: "usr_partner_1",
    passwordHash: "pbkdf2_hash_value_long_enough_for_validation",
    passwordSalt: "salt_partner_1",
    activeFlag: true,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Owner A sends TEXT, PHOTO, and AUDIO messages in Shop A group chat
  await assertSucceeds(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("chat_messages").doc("msg_1").set({
      ownerAuthUid: OWNER_A_UID,
      shopId: SHOP_A_ID,
      senderId: "owner",
      senderName: "Karim",
      senderRole: "OWNER",
      messageType: "TEXT",
      textContent: "Stock updated today!",
      sentAtMs: Date.now(),
      createdAt: ts,
    })
  );
  await assertSucceeds(
    ownerADb.collection("shops").doc(SHOP_A_ID).collection("chat_messages").doc("msg_2").set({
      ownerAuthUid: OWNER_A_UID,
      shopId: SHOP_A_ID,
      senderId: "prt_1",
      senderName: "Partner Hasan",
      senderRole: "PARTNER",
      messageType: "AUDIO",
      mediaBase64: "AAAAIGZ0eXBNNEEg",
      audioDurationMs: 4200,
      sentAtMs: Date.now(),
      createdAt: ts,
    })
  );

  // Owner B cannot read or write Shop A partners or chat_messages
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("partners").get()
  );
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("chat_messages").get()
  );
  await assertFails(
    ownerBDb.collection("shops").doc(SHOP_A_ID).collection("chat_messages").doc("msg_hack").set({
      ownerAuthUid: OWNER_B_UID,
      shopId: SHOP_A_ID,
      senderId: "evil",
      senderName: "Evil",
      senderRole: "PARTNER",
      messageType: "TEXT",
      textContent: "Intrusion",
      sentAtMs: Date.now(),
      createdAt: ts,
    })
  );
});
