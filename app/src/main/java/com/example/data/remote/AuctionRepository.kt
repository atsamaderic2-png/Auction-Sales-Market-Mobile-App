package com.example.data.remote

import android.util.Log
import com.example.core.AppLanguage
import com.example.core.QrAndPrintUtils
import com.example.core.SecurityValidator
import com.example.data.model.AppConstants
import com.example.data.model.AppNotification
import com.example.data.model.AuctionBid
import com.example.data.model.CallSession
import com.example.data.model.CameroonCompanyRegistry
import com.example.data.model.ChatMessage
import com.example.data.model.ContractChat
import com.example.data.model.PaymentTransaction
import com.example.data.model.ProfileChangeRequest
import com.example.data.model.SeedCameroonRegistry
import com.example.data.model.ServiceContract
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AuctionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : IAuctionRepository {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> wrapFlow(path: String, op: OperationType, upstream: Flow<T>): Flow<T> = flow {
        val uid = requireUserId()
        emitAll(
            upstream.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, op, path)
                }
                throw error
            }
        )
    }

    // --- USER PROFILE & ONBOARDING ---
    override fun observeMyProfile(uid: String): Flow<UserProfile?> = wrapFlow(
        "users/$uid",
        OperationType.GET,
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
    )

    override suspend fun saveInitialProfileAndCompletePayment(
        profile: UserProfile,
        paymentMethod: String,
        maskedAccount: String,
        feeFcfa: Long
    ): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userDoc = db.collection("users").document(uid)
        val txDoc = db.collection("transactions").document("TX_${UUID.randomUUID().toString().take(12)}")
        val notifDoc = db.collection("notifications").document("N_${UUID.randomUUID().toString().take(12)}")
        val refCode = "TXN-CM-${System.currentTimeMillis().toString().takeLast(8)}"

        return try {
            val existing = userDoc.get().await()
            val batch = db.batch()
            val payload = mapOf(
                "userId" to uid,
                "accountType" to profile.accountType,
                "verificationStatus" to "VERIFIED",
                "name" to SecurityValidator.sanitizePlainText(profile.name, 120),
                "email" to SecurityValidator.sanitizePlainText(profile.email, 160),
                "phone" to SecurityValidator.sanitizePlainText(profile.phone, 30),
                "location" to SecurityValidator.sanitizePlainText(profile.location, 120),
                "cniNumber" to profile.cniNumber?.let { SecurityValidator.sanitizePlainText(it, 40) },
                "cniFrontHash" to profile.cniFrontHash,
                "cniBackHash" to profile.cniBackHash,
                "selfieHash" to profile.selfieHash,
                "aiConfidenceScore" to profile.aiConfidenceScore,
                "aiVerificationSummary" to SecurityValidator.sanitizePlainText(profile.aiVerificationSummary, 600),
                "companyCategory" to profile.companyCategory,
                "rccmNumber" to profile.rccmNumber,
                "poBox" to profile.poBox,
                "taxpayerNumber" to profile.taxpayerNumber,
                "representativeName" to profile.representativeName,
                "registrationFeePaid" to true,
                "preferredLanguage" to profile.preferredLanguage,
                "createdAt" to (existing.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            batch.set(userDoc, payload)

            val purpose = if (profile.accountType == "COMPANY") "COMPANY_REGISTRATION" else "CLIENT_REGISTRATION"
            batch.set(
                txDoc,
                mapOf(
                    "userId" to uid,
                    "userName" to SecurityValidator.sanitizePlainText(profile.name, 120),
                    "purpose" to purpose,
                    "amountFcfa" to feeFcfa,
                    "paymentMethod" to paymentMethod,
                    "maskedAccount" to maskedAccount,
                    "referenceCode" to refCode,
                    "status" to "SUCCESS",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                notifDoc,
                mapOf(
                    "targetUid" to uid,
                    "title" to "Account Verified & Activated",
                    "body" to "Your ${profile.accountType.lowercase()} account is verified. Payment $refCode (${QrAndPrintUtils.formatFcfa(feeFcfa)}) confirmed.",
                    "notifType" to "ACCOUNT_VERIFIED",
                    "readByUids" to emptyList<String>(),
                    "senderUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            val updated = userDoc.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: profile.copy(id = uid, userId = uid, verificationStatus = "VERIFIED", registrationFeePaid = true)
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDoc.path)
            Result.failure(e)
        }
    }

    override suspend fun updatePreferredLanguage(lang: AppLanguage): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "preferredLanguage" to lang.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- CAMEROON COMPANY REGISTRY VERIFICATION ---
    override suspend fun verifyCompanyInCameroonDatabase(
        name: String,
        category: String,
        rccmNumber: String,
        poBox: String,
        location: String,
        email: String,
        taxpayerNumber: String,
        representative: String
    ): Result<CameroonCompanyRegistry?> {
        val docId = SecurityValidator.normalizeIdKey(rccmNumber)
        val docRef = db.collection("cameroon_registry").document(docId)
        return try {
            val snap = docRef.get().await()
            val record = if (snap.exists()) {
                snap.toObject(CameroonCompanyRegistry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                // Check built-in official Cameroon registry mirror if not yet seeded in Firestore by Admin
                SeedCameroonRegistry.defaultCompanies.firstOrNull {
                    it.rccmNumber.equals(rccmNumber.trim(), ignoreCase = true)
                }
            }
            if (record != null && record.active) {
                val exactMatch = record.name.trim().equals(name.trim(), ignoreCase = true) &&
                    record.category.trim().equals(category.trim(), ignoreCase = true) &&
                    record.rccmNumber.trim().equals(rccmNumber.trim(), ignoreCase = true) &&
                    record.poBox.trim().equals(poBox.trim(), ignoreCase = true) &&
                    record.location.trim().equals(location.trim(), ignoreCase = true) &&
                    record.email.trim().equals(email.trim(), ignoreCase = true) &&
                    record.taxpayerNumber.trim().equals(taxpayerNumber.trim(), ignoreCase = true) &&
                    record.representative.trim().equals(representative.trim(), ignoreCase = true)
                Result.success(if (exactMatch) record else null)
            } else {
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            Result.failure(e)
        }
    }

    // --- CONTRACTS & LIVE AUCTION MARKET ---
    override fun observeOpenMarketContracts(categoryFilter: String?): Flow<List<ServiceContract>> {
        val baseQuery: Query = if (!categoryFilter.isNullOrBlank()) {
            db.collection("contracts")
                .whereEqualTo("status", "OPEN")
                .whereEqualTo("category", categoryFilter)
        } else {
            db.collection("contracts")
                .whereEqualTo("status", "OPEN")
        }
        return wrapFlow(
            "contracts",
            OperationType.LIST,
            baseQuery.snapshots().map { snap ->
                snap.toObjects(ServiceContract::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
        )
    }

    override fun observeMyCreatedContracts(uid: String): Flow<List<ServiceContract>> = wrapFlow(
        "contracts",
        OperationType.LIST,
        db.collection("contracts")
            .whereEqualTo("clientUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceContract::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    )

    override fun observeMyWonContracts(uid: String): Flow<List<ServiceContract>> = wrapFlow(
        "contracts",
        OperationType.LIST,
        db.collection("contracts")
            .whereEqualTo("highestBidderUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceContract::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    )

    override fun observeContractById(contractId: String): Flow<ServiceContract?> = wrapFlow(
        "contracts/$contractId",
        OperationType.GET,
        db.collection("contracts").document(contractId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(ServiceContract::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }
    )

    override fun observeContractBids(contractId: String): Flow<List<AuctionBid>> = wrapFlow(
        "contracts/$contractId/bids",
        OperationType.LIST,
        db.collection("contracts").document(contractId).collection("bids")
            .whereEqualTo("contractId", contractId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AuctionBid::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.amountFcfa }
            }
    )

    override suspend fun createServiceContract(
        profile: UserProfile,
        title: String,
        description: String,
        category: String,
        durationText: String,
        clientPayPackageFcfa: Long,
        auctionDeadlineMillis: Long
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val contractId = "CTR_${UUID.randomUUID().toString().take(12).uppercase()}"
        val docRef = db.collection("contracts").document(contractId)
        return try {
            val payload = mapOf(
                "clientUid" to uid,
                "clientName" to SecurityValidator.sanitizePlainText(profile.name, 120),
                "clientLocation" to SecurityValidator.sanitizePlainText(profile.location, 120),
                "clientCni" to SecurityValidator.sanitizePlainText(profile.cniNumber ?: profile.rccmNumber ?: "VERIFIED", 40),
                "title" to SecurityValidator.sanitizePlainText(title, 140),
                "description" to SecurityValidator.sanitizePlainText(description, 2500),
                "category" to category,
                "durationText" to SecurityValidator.sanitizePlainText(durationText, 80),
                "clientPayPackageFcfa" to clientPayPackageFcfa.coerceAtLeast(10_000L),
                "initialPriceFcfa" to AppConstants.CONTRACT_INITIAL_PRICE_FCFA,
                "currentPriceFcfa" to AppConstants.CONTRACT_INITIAL_PRICE_FCFA,
                "bidCount" to 0L,
                "auctionDeadlineMillis" to auctionDeadlineMillis,
                "status" to "OPEN",
                "winnerPaid" to false,
                "rejectedBidderUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(contractId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun placeBid(
        contract: ServiceContract,
        company: UserProfile,
        bidAmountFcfa: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val contractRef = db.collection("contracts").document(contract.id)
        val bidId = "BID_${UUID.randomUUID().toString().take(12)}"
        val bidRef = contractRef.collection("bids").document(bidId)
        return try {
            require(company.accountType == "COMPANY" && company.verificationStatus == "VERIFIED") {
                "Only verified companies can bid."
            }
            require(company.companyCategory == contract.category) {
                "Your company category does not match this contract market."
            }
            require(contract.status == "OPEN") { "Auction is no longer open." }
            require(System.currentTimeMillis() <= contract.auctionDeadlineMillis) { "Auction deadline has passed." }
            require(bidAmountFcfa > contract.currentPriceFcfa || (contract.bidCount == 0L && bidAmountFcfa >= 10_000L)) {
                "Bid must exceed current highest bid."
            }
            val effectiveBid = if (bidAmountFcfa <= contract.currentPriceFcfa) contract.currentPriceFcfa + 1_000L else bidAmountFcfa

            val previousHighestUid = contract.highestBidderUid
            db.runTransaction { tx ->
                val fresh = tx.get(contractRef)
                val currentPrice = fresh.getLong("currentPriceFcfa") ?: 10_000L
                val bidCount = fresh.getLong("bidCount") ?: 0L
                val status = fresh.getString("status") ?: "OPEN"
                if (status != "OPEN") throw IllegalStateException("Auction closed")
                if (effectiveBid <= currentPrice) throw IllegalStateException("Outbid by another company")

                tx.update(
                    contractRef,
                    mapOf(
                        "currentPriceFcfa" to effectiveBid,
                        "bidCount" to bidCount + 1L,
                        "highestBidderUid" to uid,
                        "highestBidderName" to company.name,
                        "highestBidderRccm" to (company.rccmNumber ?: "N/A"),
                        "highestBidderNiu" to (company.taxpayerNumber ?: "N/A"),
                        "highestBidderEmail" to company.email,
                        "highestBidderLocation" to company.location,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    bidRef,
                    mapOf(
                        "contractId" to contract.id,
                        "bidderUid" to uid,
                        "bidderName" to company.name,
                        "bidderCategory" to (company.companyCategory ?: contract.category),
                        "bidderRccm" to (company.rccmNumber ?: "N/A"),
                        "bidderNiu" to (company.taxpayerNumber ?: "N/A"),
                        "bidderEmail" to company.email,
                        "bidderLocation" to company.location,
                        "amountFcfa" to effectiveBid,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            if (!previousHighestUid.isNullOrBlank() && previousHighestUid != uid) {
                sendTargetedNotification(
                    targetUid = previousHighestUid,
                    title = "You were outbid on ${contract.title}",
                    body = "${company.name} placed a higher bid of ${QrAndPrintUtils.formatFcfa(effectiveBid)}.",
                    notifType = "OUTBID",
                    relatedContractId = contract.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, contractRef.path)
            Result.failure(e)
        }
    }

    override suspend fun concludeAuctionAwaitingPayment(contract: ServiceContract): Result<Unit> {
        requireUserId()
        val contractRef = db.collection("contracts").document(contract.id)
        return try {
            require(contract.bidCount > 0L && !contract.highestBidderUid.isNullOrBlank()) {
                "Cannot conclude auction without bids."
            }
            val payDeadline = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
            contractRef.update(
                mapOf(
                    "status" to "AWAITING_PAYMENT",
                    "paymentDeadlineMillis" to payDeadline,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            sendTargetedNotification(
                targetUid = contract.highestBidderUid,
                title = "Auction Won — Payment Required",
                body = "You won '${contract.title}' at ${QrAndPrintUtils.formatFcfa(contract.currentPriceFcfa)}. Complete payment to legalize and unlock chat.",
                notifType = "CONTRACT_WON",
                relatedContractId = contract.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, contractRef.path)
            Result.failure(e)
        }
    }

    override suspend fun payAndLegalizeContract(
        contract: ServiceContract,
        buyerProfile: UserProfile,
        paymentMethod: String,
        maskedAccount: String,
        lang: AppLanguage
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val contractRef = db.collection("contracts").document(contract.id)
        val chatRef = db.collection("chats").document(contract.id)
        val firstMsgRef = chatRef.collection("messages").document("MSG_CONTRACT_DOC")
        val txRef = db.collection("transactions").document("TX_${UUID.randomUUID().toString().take(12)}")
        val nowMillis = System.currentTimeMillis()
        val hash = SecurityValidator.sha256Hex("${contract.id}|${contract.clientUid}|$uid|${contract.currentPriceFcfa}|$nowMillis").take(24).uppercase()
        val qrPayload = "AUCTIONMARKET|CTR=${contract.id}|HASH=$hash|CLIENT=${contract.clientName}|COMPANY=${buyerProfile.name}|PRICE=${contract.currentPriceFcfa}"
        val refCode = "TXN-CTR-${nowMillis.toString().takeLast(8)}"

        return try {
            val legalizedContract = contract.copy(
                legalizedHash = hash,
                qrPayload = qrPayload,
                legalizedAtMillis = nowMillis,
                winnerPaid = true,
                status = "PAID_LEGALIZED"
            )
            val legalText = QrAndPrintUtils.buildLegalContractText(legalizedContract, lang)
            val participants = listOf(contract.clientUid, uid)

            val batch = db.batch()
            batch.update(
                contractRef,
                mapOf(
                    "status" to "PAID_LEGALIZED",
                    "winnerPaid" to true,
                    "legalizedHash" to hash,
                    "qrPayload" to qrPayload,
                    "legalizedAtMillis" to nowMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                chatRef,
                mapOf(
                    "contractId" to contract.id,
                    "clientUid" to contract.clientUid,
                    "clientName" to contract.clientName,
                    "companyUid" to uid,
                    "companyName" to buyerProfile.name,
                    "participantUids" to participants,
                    "contractTitle" to contract.title,
                    "lastMessage" to "Legalized Contract Document Issued (QR Verified)",
                    "lastUpdatedAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                firstMsgRef,
                mapOf(
                    "contractId" to contract.id,
                    "senderUid" to uid,
                    "senderName" to "AuctionMarket Legal Seal",
                    "messageType" to "CONTRACT_DOCUMENT",
                    "text" to legalText,
                    "participantUids" to participants,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "userName" to buyerProfile.name,
                    "purpose" to "CONTRACT_PURCHASE",
                    "contractId" to contract.id,
                    "amountFcfa" to contract.currentPriceFcfa,
                    "paymentMethod" to paymentMethod,
                    "maskedAccount" to maskedAccount,
                    "referenceCode" to refCode,
                    "status" to "SUCCESS",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            sendTargetedNotification(
                targetUid = contract.clientUid,
                title = "Contract Purchased & Legalized!",
                body = "${buyerProfile.name} paid ${QrAndPrintUtils.formatFcfa(contract.currentPriceFcfa)} for '${contract.title}'. Chat & Legal QR Contract are now live.",
                notifType = "CONTRACT_WON",
                relatedContractId = contract.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, contractRef.path)
            Result.failure(e)
        }
    }

    /**
     * Automatic cascade on non-payment: skips defaulted bidder(s) and awards to next highest distinct bidder.
     */
    override suspend fun cascadeUnpaidContractToNextHighestBidder(contract: ServiceContract): Result<String> {
        requireUserId()
        val contractRef = db.collection("contracts").document(contract.id)
        return try {
            val currentDefaultedUid = contract.highestBidderUid ?: return Result.failure(IllegalStateException("No bidder to cascade from"))
            val updatedRejected = (contract.rejectedBidderUids + currentDefaultedUid).distinct()

            val bidsSnap = contractRef.collection("bids")
                .whereEqualTo("contractId", contract.id)
                .get()
                .await()
            val allBids = bidsSnap.toObjects(AuctionBid::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.amountFcfa }

            val nextBid = allBids.firstOrNull { it.bidderUid !in updatedRejected }
            if (nextBid != null) {
                val newPayDeadline = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
                contractRef.update(
                    mapOf(
                        "status" to "AWAITING_PAYMENT",
                        "currentPriceFcfa" to nextBid.amountFcfa,
                        "highestBidderUid" to nextBid.bidderUid,
                        "highestBidderName" to nextBid.bidderName,
                        "highestBidderRccm" to nextBid.bidderRccm,
                        "highestBidderNiu" to nextBid.bidderNiu,
                        "highestBidderEmail" to nextBid.bidderEmail,
                        "highestBidderLocation" to nextBid.bidderLocation,
                        "rejectedBidderUids" to updatedRejected,
                        "paymentDeadlineMillis" to newPayDeadline,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                sendTargetedNotification(
                    targetUid = nextBid.bidderUid,
                    title = "Cascade Award: Contract '${contract.title}'",
                    body = "Previous winner failed to pay. You are now the next highest bidder at ${QrAndPrintUtils.formatFcfa(nextBid.amountFcfa)}. Complete payment to claim!",
                    notifType = "CASCADE_OFFER",
                    relatedContractId = contract.id
                )
                Result.success("Cascaded to ${nextBid.bidderName} (${QrAndPrintUtils.formatFcfa(nextBid.amountFcfa)})")
            } else {
                // No more eligible bidders -> reopen auction at 10,000 FCFA
                contractRef.update(
                    mapOf(
                        "status" to "OPEN",
                        "currentPriceFcfa" to AppConstants.CONTRACT_INITIAL_PRICE_FCFA,
                        "highestBidderUid" to "",
                        "highestBidderName" to "",
                        "highestBidderRccm" to "",
                        "highestBidderNiu" to "",
                        "highestBidderEmail" to "",
                        "highestBidderLocation" to "",
                        "rejectedBidderUids" to updatedRejected,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success("No other bidders remaining; contract reopened at 10,000 FCFA.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, contractRef.path)
            Result.failure(e)
        }
    }

    // --- CHATS & REAL-TIME MESSAGING ---
    override fun observeMyChats(uid: String): Flow<List<ContractChat>> = wrapFlow(
        "chats",
        OperationType.LIST,
        db.collection("chats")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ContractChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.lastUpdatedAt?.seconds ?: 0L }
            }
    )

    override fun observeChatMessages(contractId: String, uid: String): Flow<List<ChatMessage>> = wrapFlow(
        "chats/$contractId/messages",
        OperationType.LIST,
        db.collection("chats").document(contractId).collection("messages")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }
    )

    override suspend fun sendChatMessage(
        chat: ContractChat,
        senderName: String,
        text: String,
        messageType: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val clean = SecurityValidator.sanitizePlainText(text, 4000)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty"))
        val chatRef = db.collection("chats").document(chat.contractId)
        val msgRef = chatRef.collection("messages").document("MSG_${UUID.randomUUID().toString().take(12)}")
        return try {
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "contractId" to chat.contractId,
                    "senderUid" to uid,
                    "senderName" to senderName,
                    "messageType" to messageType,
                    "text" to clean,
                    "participantUids" to chat.participantUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                chatRef,
                mapOf(
                    "lastMessage" to clean.take(120),
                    "lastUpdatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, msgRef.path)
            Result.failure(e)
        }
    }

    // --- VOICE & VIDEO CALLS ---
    override fun observeMyCalls(uid: String): Flow<List<CallSession>> = wrapFlow(
        "calls",
        OperationType.LIST,
        db.collection("calls")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    )

    override suspend fun startCall(
        chat: ContractChat,
        callerName: String,
        callType: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val calleeUid = if (uid == chat.clientUid) chat.companyUid else chat.clientUid
        val calleeName = if (uid == chat.clientUid) chat.companyName else chat.clientName
        val callId = "CALL_${UUID.randomUUID().toString().take(12)}"
        val callRef = db.collection("calls").document(callId)
        return try {
            callRef.set(
                mapOf(
                    "contractId" to chat.contractId,
                    "callerUid" to uid,
                    "callerName" to callerName,
                    "calleeUid" to calleeUid,
                    "calleeName" to calleeName,
                    "participantUids" to chat.participantUids,
                    "callType" to callType,
                    "status" to "RINGING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendChatMessage(chat, callerName, "Started a $callType call", "CALL_EVENT")
            Result.success(callId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, callRef.path)
            Result.failure(e)
        }
    }

    override suspend fun updateCallStatus(callId: String, status: String): Result<Unit> {
        requireUserId()
        val callRef = db.collection("calls").document(callId)
        return try {
            callRef.update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, callRef.path)
            Result.failure(e)
        }
    }

    // --- TRANSACTIONS, NOTIFICATIONS & PROFILE CHANGE REQUESTS ---
    override fun observeMyTransactions(uid: String): Flow<List<PaymentTransaction>> = wrapFlow(
        "transactions",
        OperationType.LIST,
        db.collection("transactions")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    )

    override fun observeMyNotifications(uid: String): Flow<List<AppNotification>> = wrapFlow(
        "notifications",
        OperationType.LIST,
        db.collection("notifications")
            .whereIn("targetUid", listOf(uid, "ALL"))
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    )

    override suspend fun markNotificationRead(notif: AppNotification): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (uid in notif.readByUids) return Result.success(Unit)
        val docRef = db.collection("notifications").document(notif.id)
        return try {
            docRef.update("readByUids", FieldValue.arrayUnion(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override fun observeMyProfileChangeRequests(uid: String): Flow<List<ProfileChangeRequest>> = wrapFlow(
        "profile_change_requests",
        OperationType.LIST,
        db.collection("profile_change_requests")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ProfileChangeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
    )

    override suspend fun submitProfileChangeRequest(
        currentProfile: UserProfile,
        newName: String,
        newPhone: String,
        newLocation: String,
        newEmail: String,
        newRepresentative: String?,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val reqId = "REQ_${UUID.randomUUID().toString().take(12)}"
        val docRef = db.collection("profile_change_requests").document(reqId)
        return try {
            val payload = mapOf(
                "userId" to uid,
                "currentName" to currentProfile.name,
                "requestedName" to SecurityValidator.sanitizePlainText(newName, 120),
                "requestedPhone" to SecurityValidator.sanitizePlainText(newPhone, 30),
                "requestedLocation" to SecurityValidator.sanitizePlainText(newLocation, 120),
                "requestedEmail" to SecurityValidator.sanitizePlainText(newEmail, 160),
                "requestedRepresentative" to newRepresentative?.takeIf { it.isNotBlank() }?.let { SecurityValidator.sanitizePlainText(it, 120) },
                "reason" to SecurityValidator.sanitizePlainText(reason, 500),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun sendTargetedNotification(
        targetUid: String,
        title: String,
        body: String,
        notifType: String,
        relatedContractId: String? = null
    ) {
        val senderUid = auth.currentUser?.uid ?: return
        val docRef = db.collection("notifications").document("N_${UUID.randomUUID().toString().take(12)}")
        try {
            val payload = mapOf(
                "targetUid" to targetUid,
                "title" to title.take(120),
                "body" to body.take(1000),
                "notifType" to notifType,
                "relatedContractId" to relatedContractId,
                "readByUids" to emptyList<String>(),
                "senderUid" to senderUid,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
        } catch (e: Exception) {
            Log.w("AuctionRepo", "Failed to write notification", e)
        }
    }
}
