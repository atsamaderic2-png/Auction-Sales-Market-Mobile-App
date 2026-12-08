package com.example.data.remote

import com.example.core.SecurityValidator
import com.example.data.model.AppConstants
import com.example.data.model.AppNotification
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
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : IAdminRepository {
    private fun requireAdminSession(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must be signed in.")
    }

    private fun <T> wrapAdminFlow(path: String, upstream: Flow<T>): Flow<T> = flow {
        val uid = requireAdminSession()
        emitAll(
            upstream.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val ex = firestoreError ?: (error as? Exception)
                if (ex != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(ex, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    override fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(AppConstants.ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    // --- OBSERVE ALL TABLES ---
    override fun observeAllUsers(): Flow<List<UserProfile>> = wrapAdminFlow(
        "users",
        db.collection("users").snapshots().map { snap ->
            snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    override fun observeAllRegistry(): Flow<List<CameroonCompanyRegistry>> = wrapAdminFlow(
        "cameroon_registry",
        db.collection("cameroon_registry").snapshots().map { snap ->
            snap.toObjects(CameroonCompanyRegistry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.name }
        }
    )

    override fun observeAllContracts(): Flow<List<ServiceContract>> = wrapAdminFlow(
        "contracts",
        db.collection("contracts").snapshots().map { snap ->
            snap.toObjects(ServiceContract::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    override fun observeAllTransactions(): Flow<List<PaymentTransaction>> = wrapAdminFlow(
        "transactions",
        db.collection("transactions").snapshots().map { snap ->
            snap.toObjects(PaymentTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    override fun observeAllChats(): Flow<List<ContractChat>> = wrapAdminFlow(
        "chats",
        db.collection("chats").snapshots().map { snap ->
            snap.toObjects(ContractChat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.lastUpdatedAt?.seconds ?: 0L }
        }
    )

    override fun observeAllChangeRequests(): Flow<List<ProfileChangeRequest>> = wrapAdminFlow(
        "profile_change_requests",
        db.collection("profile_change_requests").snapshots().map { snap ->
            snap.toObjects(ProfileChangeRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    override fun observeAllNotifications(): Flow<List<AppNotification>> = wrapAdminFlow(
        "notifications",
        db.collection("notifications").snapshots().map { snap ->
            snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    override fun observeAdminChatMessages(contractId: String): Flow<List<ChatMessage>> = wrapAdminFlow(
        "chats/$contractId/messages",
        db.collection("chats").document(contractId).collection("messages").snapshots().map { snap ->
            snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt?.seconds ?: 0L }
        }
    )

    // --- SEED & CRUD CAMEROON COMPANY REGISTRY ---
    override suspend fun seedCameroonRegistry(): Result<Int> {
        return try {
            requireAdminSession()
            val batch = db.batch()
            SeedCameroonRegistry.defaultCompanies.forEach { company ->
                val docRef = db.collection("cameroon_registry").document(company.id)
                batch.set(
                    docRef,
                    mapOf(
                        "name" to company.name,
                        "category" to company.category,
                        "rccmNumber" to company.rccmNumber,
                        "poBox" to company.poBox,
                        "location" to company.location,
                        "email" to company.email,
                        "taxpayerNumber" to company.taxpayerNumber,
                        "representative" to company.representative,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(SeedCameroonRegistry.defaultCompanies.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "cameroon_registry")
            Result.failure(e)
        }
    }

    override suspend fun upsertRegistryCompany(company: CameroonCompanyRegistry): Result<Unit> {
        val docId = if (company.id.isNotBlank()) company.id else SecurityValidator.normalizeIdKey(company.rccmNumber)
        val docRef = db.collection("cameroon_registry").document(docId)
        return try {
            requireAdminSession()
            val snap = docRef.get().await()
            docRef.set(
                mapOf(
                    "name" to SecurityValidator.sanitizePlainText(company.name, 140),
                    "category" to company.category,
                    "rccmNumber" to SecurityValidator.sanitizePlainText(company.rccmNumber, 60),
                    "poBox" to SecurityValidator.sanitizePlainText(company.poBox, 60),
                    "location" to SecurityValidator.sanitizePlainText(company.location, 120),
                    "email" to SecurityValidator.sanitizePlainText(company.email, 160),
                    "taxpayerNumber" to SecurityValidator.sanitizePlainText(company.taxpayerNumber, 60),
                    "representative" to SecurityValidator.sanitizePlainText(company.representative, 120),
                    "active" to company.active,
                    "createdAt" to (snap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteRegistryCompany(registryId: String): Result<Unit> {
        val docRef = db.collection("cameroon_registry").document(registryId)
        return try {
            requireAdminSession()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- ADMIN CRUD: USERS & PROFILE MODIFICATION VALIDATION ---
    override suspend fun upsertUserByAdmin(profile: UserProfile): Result<Unit> {
        val uidKey = profile.userId.ifBlank { profile.id }.ifBlank { "USR_${UUID.randomUUID().toString().take(10)}" }
        val docRef = db.collection("users").document(uidKey)
        return try {
            requireAdminSession()
            val snap = docRef.get().await()
            val payload = mapOf(
                "userId" to uidKey,
                "accountType" to profile.accountType,
                "verificationStatus" to profile.verificationStatus,
                "name" to SecurityValidator.sanitizePlainText(profile.name, 120),
                "email" to SecurityValidator.sanitizePlainText(profile.email, 160),
                "phone" to SecurityValidator.sanitizePlainText(profile.phone, 30),
                "location" to SecurityValidator.sanitizePlainText(profile.location, 120),
                "cniNumber" to profile.cniNumber,
                "aiConfidenceScore" to profile.aiConfidenceScore,
                "aiVerificationSummary" to profile.aiVerificationSummary.ifBlank { "Admin Managed" },
                "companyCategory" to profile.companyCategory,
                "rccmNumber" to profile.rccmNumber,
                "poBox" to profile.poBox,
                "taxpayerNumber" to profile.taxpayerNumber,
                "representativeName" to profile.representativeName,
                "registrationFeePaid" to profile.registrationFeePaid,
                "preferredLanguage" to profile.preferredLanguage.ifBlank { "EN" },
                "createdAt" to (snap.getTimestamp("createdAt") ?: FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteUserByAdmin(userId: String): Result<Unit> {
        val docRef = db.collection("users").document(userId)
        return try {
            requireAdminSession()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun resolveProfileChangeRequest(
        req: ProfileChangeRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val adminUid = requireAdminSession()
        val reqRef = db.collection("profile_change_requests").document(req.id)
        val userRef = db.collection("users").document(req.userId)
        val notifRef = db.collection("notifications").document("N_${UUID.randomUUID().toString().take(12)}")
        return try {
            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to if (approve) "APPROVED" else "REJECTED",
                    "adminNote" to SecurityValidator.sanitizePlainText(adminNote, 500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                val userUpdates = mutableMapOf<String, Any>(
                    "name" to req.requestedName,
                    "phone" to req.requestedPhone,
                    "location" to req.requestedLocation,
                    "email" to req.requestedEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!req.requestedRepresentative.isNullOrBlank()) {
                    userUpdates["representativeName"] = req.requestedRepresentative
                }
                batch.update(userRef, userUpdates)
            }
            batch.set(
                notifRef,
                mapOf(
                    "targetUid" to req.userId,
                    "title" to if (approve) "Profile Update Approved" else "Profile Update Rejected",
                    "body" to if (approve) "Admin validated your profile changes. ($adminNote)" else "Admin declined your profile change request: $adminNote",
                    "notifType" to "ACCOUNT_VERIFIED",
                    "readByUids" to emptyList<String>(),
                    "senderUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqRef.path)
            Result.failure(e)
        }
    }

    // --- ADMIN CRUD: CONTRACTS, TRANSACTIONS, MESSAGES & NOTIFICATIONS ---
    override suspend fun updateContractStatusByAdmin(contractId: String, newStatus: String): Result<Unit> {
        val docRef = db.collection("contracts").document(contractId)
        return try {
            requireAdminSession()
            docRef.update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteContractByAdmin(contractId: String): Result<Unit> {
        val docRef = db.collection("contracts").document(contractId)
        return try {
            requireAdminSession()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun addTransactionByAdmin(tx: PaymentTransaction): Result<Unit> {
        val txId = tx.id.ifBlank { "TX_ADM_${UUID.randomUUID().toString().take(10)}" }
        val docRef = db.collection("transactions").document(txId)
        return try {
            requireAdminSession()
            val payload = mapOf(
                "userId" to tx.userId,
                "userName" to tx.userName,
                "purpose" to tx.purpose,
                "contractId" to tx.contractId,
                "amountFcfa" to tx.amountFcfa,
                "paymentMethod" to tx.paymentMethod,
                "maskedAccount" to tx.maskedAccount,
                "referenceCode" to tx.referenceCode,
                "status" to tx.status,
                "createdAt" to FieldValue.serverTimestamp()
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

    override suspend fun deleteTransactionByAdmin(txId: String): Result<Unit> {
        val docRef = db.collection("transactions").document(txId)
        return try {
            requireAdminSession()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteChatMessageByAdmin(contractId: String, messageId: String): Result<Unit> {
        val docRef = db.collection("chats").document(contractId).collection("messages").document(messageId)
        return try {
            requireAdminSession()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun sendAdminNotification(targetUid: String, title: String, body: String): Result<Unit> {
        val adminUid = requireAdminSession()
        val notifRef = db.collection("notifications").document("N_ADM_${UUID.randomUUID().toString().take(10)}")
        return try {
            notifRef.set(
                mapOf(
                    "targetUid" to targetUid.ifBlank { "ALL" },
                    "title" to SecurityValidator.sanitizePlainText(title, 120),
                    "body" to SecurityValidator.sanitizePlainText(body, 1000),
                    "notifType" to "ADMIN_BROADCAST",
                    "readByUids" to emptyList<String>(),
                    "senderUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, notifRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteNotificationByAdmin(notifId: String): Result<Unit> {
        val docRef = db.collection("notifications").document(notifId)
        return try {
            requireAdminSession()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }
}
