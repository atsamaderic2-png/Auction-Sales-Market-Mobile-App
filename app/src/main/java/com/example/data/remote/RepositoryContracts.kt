package com.example.data.remote

import com.example.core.AppLanguage
import com.example.data.model.AppNotification
import com.example.data.model.AuctionBid
import com.example.data.model.CallSession
import com.example.data.model.CameroonCompanyRegistry
import com.example.data.model.ChatMessage
import com.example.data.model.ContractChat
import com.example.data.model.PaymentTransaction
import com.example.data.model.ProfileChangeRequest
import com.example.data.model.ServiceContract
import com.example.data.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface IAuctionRepository {
    fun observeMyProfile(uid: String): Flow<UserProfile?>

    suspend fun saveInitialProfileAndCompletePayment(
        profile: UserProfile,
        paymentMethod: String,
        maskedAccount: String,
        feeFcfa: Long
    ): Result<UserProfile>

    suspend fun updatePreferredLanguage(lang: AppLanguage): Result<Unit>

    suspend fun verifyCompanyInCameroonDatabase(
        name: String,
        category: String,
        rccmNumber: String,
        poBox: String,
        location: String,
        email: String,
        taxpayerNumber: String,
        representative: String
    ): Result<CameroonCompanyRegistry?>

    fun observeOpenMarketContracts(categoryFilter: String? = null): Flow<List<ServiceContract>>
    fun observeMyCreatedContracts(uid: String): Flow<List<ServiceContract>>
    fun observeMyWonContracts(uid: String): Flow<List<ServiceContract>>
    fun observeContractById(contractId: String): Flow<ServiceContract?>
    fun observeContractBids(contractId: String): Flow<List<AuctionBid>>

    suspend fun createServiceContract(
        profile: UserProfile,
        title: String,
        description: String,
        category: String,
        durationText: String,
        clientPayPackageFcfa: Long,
        auctionDeadlineMillis: Long
    ): Result<String>

    suspend fun placeBid(
        contract: ServiceContract,
        company: UserProfile,
        bidAmountFcfa: Long
    ): Result<Unit>

    suspend fun concludeAuctionAwaitingPayment(contract: ServiceContract): Result<Unit>

    suspend fun payAndLegalizeContract(
        contract: ServiceContract,
        buyerProfile: UserProfile,
        paymentMethod: String,
        maskedAccount: String,
        lang: AppLanguage
    ): Result<Unit>

    suspend fun cascadeUnpaidContractToNextHighestBidder(contract: ServiceContract): Result<String>

    fun observeMyChats(uid: String): Flow<List<ContractChat>>
    fun observeChatMessages(contractId: String, uid: String): Flow<List<ChatMessage>>

    suspend fun sendChatMessage(
        chat: ContractChat,
        senderName: String,
        text: String,
        messageType: String = "TEXT"
    ): Result<Unit>

    fun observeMyCalls(uid: String): Flow<List<CallSession>>

    suspend fun startCall(
        chat: ContractChat,
        callerName: String,
        callType: String
    ): Result<String>

    suspend fun updateCallStatus(callId: String, status: String): Result<Unit>

    fun observeMyTransactions(uid: String): Flow<List<PaymentTransaction>>
    fun observeMyNotifications(uid: String): Flow<List<AppNotification>>
    suspend fun markNotificationRead(notif: AppNotification): Result<Unit>
    fun observeMyProfileChangeRequests(uid: String): Flow<List<ProfileChangeRequest>>

    suspend fun submitProfileChangeRequest(
        currentProfile: UserProfile,
        newName: String,
        newPhone: String,
        newLocation: String,
        newEmail: String,
        newRepresentative: String?,
        reason: String
    ): Result<Unit>
}

interface IAdminRepository {
    fun isCurrentUserAdmin(): Boolean
    fun observeAllUsers(): Flow<List<UserProfile>>
    fun observeAllRegistry(): Flow<List<CameroonCompanyRegistry>>
    fun observeAllContracts(): Flow<List<ServiceContract>>
    fun observeAllTransactions(): Flow<List<PaymentTransaction>>
    fun observeAllChats(): Flow<List<ContractChat>>
    fun observeAllChangeRequests(): Flow<List<ProfileChangeRequest>>
    fun observeAllNotifications(): Flow<List<AppNotification>>
    fun observeAdminChatMessages(contractId: String): Flow<List<ChatMessage>>

    suspend fun seedCameroonRegistry(): Result<Int>
    suspend fun upsertRegistryCompany(company: CameroonCompanyRegistry): Result<Unit>
    suspend fun deleteRegistryCompany(registryId: String): Result<Unit>
    suspend fun upsertUserByAdmin(profile: UserProfile): Result<Unit>
    suspend fun deleteUserByAdmin(userId: String): Result<Unit>
    suspend fun resolveProfileChangeRequest(req: ProfileChangeRequest, approve: Boolean, adminNote: String): Result<Unit>
    suspend fun updateContractStatusByAdmin(contractId: String, newStatus: String): Result<Unit>
    suspend fun deleteContractByAdmin(contractId: String): Result<Unit>
    suspend fun addTransactionByAdmin(tx: PaymentTransaction): Result<Unit>
    suspend fun deleteTransactionByAdmin(txId: String): Result<Unit>
    suspend fun deleteChatMessageByAdmin(contractId: String, messageId: String): Result<Unit>
    suspend fun sendAdminNotification(targetUid: String, title: String, body: String): Result<Unit>
    suspend fun deleteNotificationByAdmin(notifId: String): Result<Unit>
}
