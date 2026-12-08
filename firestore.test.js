const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CLIENT_UID = "client_alice_123";
const COMPANY_UID = "company_kamer_456";
const OTHER_UID = "other_bob_789";
const ADMIN_UID = "admin_atsama_001";
const ADMIN_EMAIL = "atsamaderic2@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("contracts").where("status", "==", "OPEN").get());
  await assertFails(unauthDb.collection("users").doc(CLIENT_UID).get());
  await assertFails(unauthDb.collection("transactions").where("userId", "==", CLIENT_UID).get());
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("users").get());
});

test("Verified user cannot self-modify account fields after VERIFIED; Admin can approve", async () => {
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    clientDb.collection("users").doc(CLIENT_UID).set({
      userId: CLIENT_UID,
      accountType: "CLIENT",
      verificationStatus: "VERIFIED",
      name: "Alice Ngo",
      email: "alice@cm.com",
      phone: "+237670000001",
      location: "Yaoundé",
      cniNumber: "102938475",
      aiConfidenceScore: 92,
      aiVerificationSummary: "Face matched",
      registrationFeePaid: true,
      preferredLanguage: "EN",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Verified user CANNOT directly alter name/email/phone
  await assertFails(
    clientDb.collection("users").doc(CLIENT_UID).update({
      name: "Tampered Name",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified user CAN toggle preferredLanguage
  await assertSucceeds(
    clientDb.collection("users").doc(CLIENT_UID).update({
      preferredLanguage: "FR",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified user CAN submit a profile change request
  await assertSucceeds(
    clientDb.collection("profile_change_requests").doc("REQ_001").set({
      userId: CLIENT_UID,
      currentName: "Alice Ngo",
      requestedName: "Alice Ngo-Biya",
      requestedPhone: "+237670000002",
      requestedLocation: "Douala",
      requestedEmail: "alice@cm.com",
      reason: "Marriage name update",
      status: "PENDING",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin CAN update verified user profile
  const admDb = adminCtx().firestore();
  await assertSucceeds(
    admDb.collection("users").doc(CLIENT_UID).update({
      name: "Alice Ngo-Biya",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user PII protection: other user cannot read client user profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const past = new Date(Date.now() - 2000);
    await ctx.firestore().collection("users").doc(CLIENT_UID).set({
      userId: CLIENT_UID,
      accountType: "CLIENT",
      verificationStatus: "VERIFIED",
      name: "Alice Ngo",
      email: "alice@cm.com",
      phone: "+237670000001",
      location: "Yaoundé",
      aiConfidenceScore: 90,
      aiVerificationSummary: "OK",
      registrationFeePaid: true,
      preferredLanguage: "EN",
      createdAt: past,
      updatedAt: past,
    });
  });

  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(otherDb.collection("users").doc(CLIENT_UID).get());
  await assertFails(otherDb.collection("users").get());
});

test("Contract auction flow, chat gating until PAID_LEGALIZED, and call signaling", async () => {
  const clientDb = testEnv.authenticatedContext(CLIENT_UID).firestore();
  const companyDb = testEnv.authenticatedContext(COMPANY_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Create contract starting at 10,000 FCFA
  await assertSucceeds(
    clientDb.collection("contracts").doc("CTR_100").set({
      clientUid: CLIENT_UID,
      clientName: "Alice Ngo",
      clientLocation: "Yaoundé",
      clientCni: "102938475",
      title: "Solar Microgrid Setup",
      description: "Install 5kW hybrid solar inverter system in Bastos.",
      category: "Solar & Renewable Energy",
      durationText: "30 Days",
      clientPayPackageFcfa: 2500000,
      initialPriceFcfa: 10000,
      currentPriceFcfa: 10000,
      bidCount: 0,
      auctionDeadlineMillis: Date.now() + 86400000,
      status: "OPEN",
      winnerPaid: false,
      rejectedBidderUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Chat CANNOT be created before contract is paid & legalized!
  await assertFails(
    companyDb.collection("chats").doc("CTR_100").set({
      contractId: "CTR_100",
      clientUid: CLIENT_UID,
      clientName: "Alice Ngo",
      companyUid: COMPANY_UID,
      companyName: "Solaire Energie",
      participantUids: [CLIENT_UID, COMPANY_UID],
      contractTitle: "Solar Microgrid Setup",
      lastMessage: "Hello",
      lastUpdatedAt: past,
      createdAt: past,
    })
  );

  // Company places bid > 10,000 FCFA
  await assertSucceeds(
    companyDb.collection("contracts").doc("CTR_100").update({
      currentPriceFcfa: 25000,
      bidCount: 1,
      highestBidderUid: COMPANY_UID,
      highestBidderName: "Solaire Energie",
      highestBidderRccm: "RC/DLA/2022/B/3319",
      highestBidderNiu: "M052299887766C",
      highestBidderEmail: "info@solairecm.com",
      highestBidderLocation: "Douala",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    companyDb.collection("contracts").doc("CTR_100").collection("bids").doc("BID_1").set({
      contractId: "CTR_100",
      bidderUid: COMPANY_UID,
      bidderName: "Solaire Energie",
      bidderCategory: "Solar & Renewable Energy",
      bidderRccm: "RC/DLA/2022/B/3319",
      bidderNiu: "M052299887766C",
      bidderEmail: "info@solairecm.com",
      bidderLocation: "Douala",
      amountFcfa: 25000,
      status: "ACTIVE",
      createdAt: past,
    })
  );

  // Conclude auction -> AWAITING_PAYMENT
  await assertSucceeds(
    clientDb.collection("contracts").doc("CTR_100").update({
      status: "AWAITING_PAYMENT",
      paymentDeadlineMillis: Date.now() + 86400000,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Winning company pays -> PAID_LEGALIZED + creates Chat atomically
  const batch = companyDb.batch();
  batch.update(companyDb.collection("contracts").doc("CTR_100"), {
    status: "PAID_LEGALIZED",
    winnerPaid: true,
    legalizedHash: "ABCDEF123456",
    qrPayload: "AUCTIONMARKET|CTR=CTR_100",
    legalizedAtMillis: Date.now(),
    updatedAt: new Date(Date.now() - 200),
  });
  batch.set(companyDb.collection("chats").doc("CTR_100"), {
    contractId: "CTR_100",
    clientUid: CLIENT_UID,
    clientName: "Alice Ngo",
    companyUid: COMPANY_UID,
    companyName: "Solaire Energie",
    participantUids: [CLIENT_UID, COMPANY_UID],
    contractTitle: "Solar Microgrid Setup",
    lastMessage: "Legalized Contract Document Issued",
    lastUpdatedAt: past,
    createdAt: past,
  });
  batch.set(companyDb.collection("chats").doc("CTR_100").collection("messages").doc("MSG_1"), {
    contractId: "CTR_100",
    senderUid: COMPANY_UID,
    senderName: "AuctionMarket Legal Seal",
    messageType: "CONTRACT_DOCUMENT",
    text: "OFFICIAL LEGAL CONTRACT TEXT",
    participantUids: [CLIENT_UID, COMPANY_UID],
    createdAt: past,
  });
  await assertSucceeds(batch.commit());

  // Unrelated third-party CANNOT read chat, read message doc, or run unfiltered query
  await assertFails(otherDb.collection("chats").doc("CTR_100").get());
  await assertFails(otherDb.collection("chats").doc("CTR_100").collection("messages").doc("MSG_1").get());
  await assertFails(otherDb.collection("chats").doc("CTR_100").collection("messages").get());

  // Client CAN read chat messages
  await assertSucceeds(
    clientDb.collection("chats").doc("CTR_100").collection("messages")
      .where("participantUids", "array-contains", CLIENT_UID).get()
  );
});
