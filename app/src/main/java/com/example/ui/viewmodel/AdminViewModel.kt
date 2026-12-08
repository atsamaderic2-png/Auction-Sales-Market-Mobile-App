package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppNotification
import com.example.data.model.CameroonCompanyRegistry
import com.example.data.model.ChatMessage
import com.example.data.model.ContractChat
import com.example.data.model.PaymentTransaction
import com.example.data.model.ProfileChangeRequest
import com.example.data.model.ServiceContract
import com.example.data.model.UserProfile
import com.example.data.remote.IAdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminRepo: IAdminRepository
) : ViewModel() {

    private companion object {
        const val TAG = "AdminViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val isAdmin: Boolean = adminRepo.isCurrentUserAdmin()

    private fun <T> Flow<T>.toAdminStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Admin stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Admin query failed"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), initial)

    val allUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isAdmin) adminRepo.observeAllUsers().toAdminStateFlow() else MutableStateFlow(UiState.Success(emptyList()))

    val allRegistryState: StateFlow<UiState<List<CameroonCompanyRegistry>>> =
        if (isAdmin) adminRepo.observeAllRegistry().toAdminStateFlow() else MutableStateFlow(UiState.Success(emptyList()))

    val allContractsState: StateFlow<UiState<List<ServiceContract>>> =
        if (isAdmin) adminRepo.observeAllContracts().toAdminStateFlow() else MutableStateFlow(UiState.Success(emptyList()))

    val allTransactionsState: StateFlow<UiState<List<PaymentTransaction>>> =
        if (isAdmin) adminRepo.observeAllTransactions().toAdminStateFlow() else MutableStateFlow(UiState.Success(emptyList()))

    val allChatsState: StateFlow<UiState<List<ContractChat>>> =
        if (isAdmin) adminRepo.observeAllChats().toAdminStateFlow() else MutableStateFlow(UiState.Success(emptyList()))

    val allChangeRequestsState: StateFlow<UiState<List<ProfileChangeRequest>>> =
        if (isAdmin) adminRepo.observeAllChangeRequests().toAdminStateFlow() else MutableStateFlow(UiState.Success(emptyList()))

    val allNotificationsState: StateFlow<UiState<List<AppNotification>>> =
        if (isAdmin) adminRepo.observeAllNotifications().toAdminStateFlow() else MutableStateFlow(UiState.Success(emptyList()))

    private val _inspectedChatId = MutableStateFlow<String?>(null)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val inspectedMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _inspectedChatId.flatMapLatest { id ->
            if (!isAdmin || id.isNullOrBlank()) flowOf(emptyList()) else adminRepo.observeAdminChatMessages(id)
        }.toAdminStateFlow(UiState.Success(emptyList()))

    private val _adminMessage = MutableStateFlow<String?>(null)
    val adminMessage: StateFlow<String?> = _adminMessage.asStateFlow()

    fun clearAdminMessage() {
        _adminMessage.value = null
    }

    fun inspectChat(contractId: String?) {
        _inspectedChatId.value = contractId
    }

    fun seedRegistry() {
        viewModelScope.launch {
            adminRepo.seedCameroonRegistry().fold(
                onSuccess = { count -> _adminMessage.value = "Seeded $count Cameroon companies." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Seed failed" }
            )
        }
    }

    fun upsertRegistryCompany(company: CameroonCompanyRegistry) {
        viewModelScope.launch {
            adminRepo.upsertRegistryCompany(company).fold(
                onSuccess = { _adminMessage.value = "Registry entry saved." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Save failed" }
            )
        }
    }

    fun deleteRegistryCompany(id: String) {
        viewModelScope.launch {
            adminRepo.deleteRegistryCompany(id).fold(
                onSuccess = { _adminMessage.value = "Registry entry deleted." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun upsertUser(profile: UserProfile) {
        viewModelScope.launch {
            adminRepo.upsertUserByAdmin(profile).fold(
                onSuccess = { _adminMessage.value = "User record saved." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "User update failed" }
            )
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            adminRepo.deleteUserByAdmin(userId).fold(
                onSuccess = { _adminMessage.value = "User deleted." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun resolveChangeRequest(req: ProfileChangeRequest, approve: Boolean, note: String) {
        viewModelScope.launch {
            adminRepo.resolveProfileChangeRequest(req, approve, note).fold(
                onSuccess = { _adminMessage.value = if (approve) "Request approved & user updated." else "Request rejected." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Failed" }
            )
        }
    }

    fun updateContractStatus(contractId: String, status: String) {
        viewModelScope.launch {
            adminRepo.updateContractStatusByAdmin(contractId, status).fold(
                onSuccess = { _adminMessage.value = "Contract status updated to $status." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Update failed" }
            )
        }
    }

    fun deleteContract(contractId: String) {
        viewModelScope.launch {
            adminRepo.deleteContractByAdmin(contractId).fold(
                onSuccess = { _adminMessage.value = "Contract deleted." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun addTransaction(tx: PaymentTransaction) {
        viewModelScope.launch {
            adminRepo.addTransactionByAdmin(tx).fold(
                onSuccess = { _adminMessage.value = "Transaction added." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Add failed" }
            )
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            adminRepo.deleteTransactionByAdmin(txId).fold(
                onSuccess = { _adminMessage.value = "Transaction deleted." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun deleteMessage(contractId: String, msgId: String) {
        viewModelScope.launch {
            adminRepo.deleteChatMessageByAdmin(contractId, msgId).fold(
                onSuccess = { _adminMessage.value = "Message deleted." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Delete failed" }
            )
        }
    }

    fun sendNotification(targetUid: String, title: String, body: String) {
        viewModelScope.launch {
            adminRepo.sendAdminNotification(targetUid, title, body).fold(
                onSuccess = { _adminMessage.value = "Notification sent!" },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Send failed" }
            )
        }
    }

    fun deleteNotification(notifId: String) {
        viewModelScope.launch {
            adminRepo.deleteNotificationByAdmin(notifId).fold(
                onSuccess = { _adminMessage.value = "Notification deleted." },
                onFailure = { _adminMessage.value = it.localizedMessage ?: "Delete failed" }
            )
        }
    }
}
