package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLanguage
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
import com.example.data.model.ServiceContract
import com.example.data.model.UserProfile
import com.example.data.remote.AiKycResult
import com.example.data.remote.AiVerificationRepository
import com.example.data.remote.DemoInMemoryRepository
import com.example.data.remote.DemoPersona
import com.example.data.remote.IAuctionRepository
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiKycUiState {
    data object Idle : AiKycUiState
    data object Loading : AiKycUiState
    data class Verified(val result: AiKycResult, val frontHash: String, val backHash: String, val selfieHash: String) : AiKycUiState
    data class Rejected(val result: AiKycResult) : AiKycUiState
    data class Error(val message: String) : AiKycUiState
}

sealed interface RegistryCheckState {
    data object Idle : RegistryCheckState
    data object Checking : RegistryCheckState
    data class Matched(val company: CameroonCompanyRegistry) : RegistryCheckState
    data object NotMatched : RegistryCheckState
    data class Error(val message: String) : RegistryCheckState
}

class MainViewModel(
    private val repo: IAuctionRepository,
    private val aiRepo: AiVerificationRepository,
    initialUserId: String,
    val isDemoMode: Boolean = false
) : ViewModel() {

    private val _activeUid = MutableStateFlow(initialUserId)
    val activeUid: StateFlow<String> = _activeUid.asStateFlow()
    val currentUserId: String get() = _activeUid.value

    fun switchDemoPersona(persona: DemoPersona) {
        if (repo is DemoInMemoryRepository) {
            repo.setPersona(persona)
            _activeUid.value = persona.uid
            _categoryFilter.value = null
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = initial
            )

    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.EN) AppLanguage.FR else AppLanguage.EN
        _language.value = next
        viewModelScope.launch {
            repo.updatePreferredLanguage(next)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
    }

    private val _categoryFilter = MutableStateFlow<String?>(null)
    val categoryFilter: StateFlow<String?> = _categoryFilter.asStateFlow()

    fun setCategoryFilter(category: String?) {
        _categoryFilter.value = category
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myProfileState: StateFlow<UiState<UserProfile?>> =
        _activeUid.flatMapLatest { uid -> repo.observeMyProfile(uid) }.toUiStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val openMarketState: StateFlow<UiState<List<ServiceContract>>> =
        _categoryFilter.flatMapLatest { filter ->
            repo.observeOpenMarketContracts(filter)
        }.toUiStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myCreatedContractsState: StateFlow<UiState<List<ServiceContract>>> =
        _activeUid.flatMapLatest { uid -> repo.observeMyCreatedContracts(uid) }.toUiStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myWonContractsState: StateFlow<UiState<List<ServiceContract>>> =
        _activeUid.flatMapLatest { uid -> repo.observeMyWonContracts(uid) }.toUiStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myChatsState: StateFlow<UiState<List<ContractChat>>> =
        _activeUid.flatMapLatest { uid -> repo.observeMyChats(uid) }.toUiStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myCallsState: StateFlow<UiState<List<CallSession>>> =
        _activeUid.flatMapLatest { uid -> repo.observeMyCalls(uid) }.toUiStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myTransactionsState: StateFlow<UiState<List<PaymentTransaction>>> =
        _activeUid.flatMapLatest { uid -> repo.observeMyTransactions(uid) }.toUiStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myNotificationsState: StateFlow<UiState<List<AppNotification>>> =
        _activeUid.flatMapLatest { uid -> repo.observeMyNotifications(uid) }.toUiStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val myChangeRequestsState: StateFlow<UiState<List<ProfileChangeRequest>>> =
        _activeUid.flatMapLatest { uid -> repo.observeMyProfileChangeRequests(uid) }.toUiStateFlow()

    private val _selectedContractId = MutableStateFlow<String?>(null)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedContractBidsState: StateFlow<UiState<List<AuctionBid>>> =
        _selectedContractId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else repo.observeContractBids(id)
        }.toUiStateFlow(UiState.Success(emptyList()))

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedContractState: StateFlow<UiState<ServiceContract?>> =
        _selectedContractId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else repo.observeContractById(id)
        }.toUiStateFlow(UiState.Success(null))

    fun selectContract(contractId: String?) {
        _selectedContractId.value = contractId
    }

    private val _activeChatContractId = MutableStateFlow<String?>(null)
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeChatMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _activeChatContractId.flatMapLatest { contractId ->
            if (contractId.isNullOrBlank()) flowOf(emptyList())
            else _activeUid.flatMapLatest { uid -> repo.observeChatMessages(contractId, uid) }
        }.toUiStateFlow(UiState.Success(emptyList()))

    fun selectChat(contractId: String?) {
        _activeChatContractId.value = contractId
    }

    private val _aiKycState = MutableStateFlow<AiKycUiState>(AiKycUiState.Idle)
    val aiKycState: StateFlow<AiKycUiState> = _aiKycState.asStateFlow()

    private val _registryState = MutableStateFlow<RegistryCheckState>(RegistryCheckState.Idle)
    val registryState: StateFlow<RegistryCheckState> = _registryState.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(msg: String) {
        _statusBanner.value = msg
    }

    fun resetOnboardingStates() {
        _aiKycState.value = AiKycUiState.Idle
        _registryState.value = RegistryCheckState.Idle
    }

    fun verifyClientKycWithAi(
        context: Context,
        claimedName: String,
        cniNumber: String,
        frontUri: Uri,
        backUri: Uri,
        selfieUri: Uri?,
        selfieBitmapDirect: Bitmap?
    ) {
        viewModelScope.launch {
            _aiKycState.value = AiKycUiState.Loading
            val frontDecoded = aiRepo.decodeScaledBitmap(context, frontUri)
            val backDecoded = aiRepo.decodeScaledBitmap(context, backUri)
            val selfiePair = when {
                selfieBitmapDirect != null -> {
                    val out = java.io.ByteArrayOutputStream()
                    selfieBitmapDirect.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    selfieBitmapDirect to out.toByteArray()
                }
                selfieUri != null -> aiRepo.decodeScaledBitmap(context, selfieUri)
                else -> null
            }
            if (frontDecoded == null || backDecoded == null || selfiePair == null) {
                _aiKycState.value = AiKycUiState.Error("Could not decode CNI or selfie image.")
                return@launch
            }
            val result = aiRepo.verifyClientIdentity(
                claimedName = claimedName,
                claimedCniNumber = cniNumber,
                cniFrontBitmap = frontDecoded.first,
                cniBackBitmap = backDecoded.first,
                selfieBitmap = selfiePair.first
            )
            result.fold(
                onSuccess = { kyc ->
                    if (kyc.isMatch && kyc.confidenceScore >= 65) {
                        _aiKycState.value = AiKycUiState.Verified(
                            result = kyc,
                            frontHash = SecurityValidator.sha256Hex(frontDecoded.second),
                            backHash = SecurityValidator.sha256Hex(backDecoded.second),
                            selfieHash = SecurityValidator.sha256Hex(selfiePair.second)
                        )
                    } else {
                        _aiKycState.value = AiKycUiState.Rejected(kyc)
                    }
                },
                onFailure = { err ->
                    _aiKycState.value = AiKycUiState.Error(err.localizedMessage ?: "AI verification failed.")
                }
            )
        }
    }

    fun runDemoSampleAiVerification(claimedName: String, cniNumber: String) {
        if (!isDemoMode) return
        viewModelScope.launch {
            _aiKycState.value = AiKycUiState.Loading
            kotlinx.coroutines.delay(550L)
            val result = AiKycResult(
                isMatch = true,
                confidenceScore = 96,
                cniDetected = true,
                summaryEn = "Demo AI Inspection: CNI portrait & live selfie match verified for $claimedName ($cniNumber).",
                summaryFr = "Inspection IA Démo : Correspondance portrait CNI & selfie confirmée pour $claimedName ($cniNumber)."
            )
            _aiKycState.value = AiKycUiState.Verified(
                result = result,
                frontHash = SecurityValidator.sha256Hex("DEMO-FRONT-$cniNumber"),
                backHash = SecurityValidator.sha256Hex("DEMO-BACK-$cniNumber"),
                selfieHash = SecurityValidator.sha256Hex("DEMO-SELFIE-$claimedName")
            )
        }
    }

    fun checkCompanyInCameroonRegistry(
        name: String,
        category: String,
        rccm: String,
        poBox: String,
        location: String,
        email: String,
        taxpayerNumber: String,
        representative: String
    ) {
        viewModelScope.launch {
            _registryState.value = RegistryCheckState.Checking
            repo.verifyCompanyInCameroonDatabase(
                name, category, rccm, poBox, location, email, taxpayerNumber, representative
            ).fold(
                onSuccess = { match ->
                    _registryState.value = if (match != null) {
                        RegistryCheckState.Matched(match)
                    } else {
                        RegistryCheckState.NotMatched
                    }
                },
                onFailure = { err ->
                    _registryState.value = RegistryCheckState.Error(err.localizedMessage ?: "Registry lookup failed")
                }
            )
        }
    }

    fun completeClientRegistrationPayment(
        name: String,
        cniNumber: String,
        phone: String,
        email: String,
        location: String,
        verifiedKyc: AiKycUiState.Verified,
        paymentMethod: String,
        maskedAccount: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            val profile = UserProfile(
                userId = currentUserId,
                accountType = "CLIENT",
                verificationStatus = "VERIFIED",
                name = name,
                email = email,
                phone = phone,
                location = location,
                cniNumber = cniNumber,
                cniFrontHash = verifiedKyc.frontHash,
                cniBackHash = verifiedKyc.backHash,
                selfieHash = verifiedKyc.selfieHash,
                aiConfidenceScore = verifiedKyc.result.confidenceScore.toLong(),
                aiVerificationSummary = if (_language.value == AppLanguage.FR) verifiedKyc.result.summaryFr else verifiedKyc.result.summaryEn,
                registrationFeePaid = true,
                preferredLanguage = _language.value.name
            )
            repo.saveInitialProfileAndCompletePayment(
                profile = profile,
                paymentMethod = paymentMethod,
                maskedAccount = maskedAccount,
                feeFcfa = AppConstants.CLIENT_FEE_FCFA
            ).fold(
                onSuccess = { _statusBanner.value = "Client account verified and activated!" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Registration failed" }
            )
            _busy.value = false
        }
    }

    fun completeCompanyRegistrationPayment(
        matchedCompany: CameroonCompanyRegistry,
        phone: String,
        paymentMethod: String,
        maskedAccount: String
    ) {
        viewModelScope.launch {
            _busy.value = true
            val profile = UserProfile(
                userId = currentUserId,
                accountType = "COMPANY",
                verificationStatus = "VERIFIED",
                name = matchedCompany.name,
                email = matchedCompany.email,
                phone = phone,
                location = matchedCompany.location,
                aiConfidenceScore = 100L,
                aiVerificationSummary = "Cameroon RCCM/NIU Registry Verified (${matchedCompany.rccmNumber})",
                companyCategory = matchedCompany.category,
                rccmNumber = matchedCompany.rccmNumber,
                poBox = matchedCompany.poBox,
                taxpayerNumber = matchedCompany.taxpayerNumber,
                representativeName = matchedCompany.representative,
                registrationFeePaid = true,
                preferredLanguage = _language.value.name
            )
            repo.saveInitialProfileAndCompletePayment(
                profile = profile,
                paymentMethod = paymentMethod,
                maskedAccount = maskedAccount,
                feeFcfa = AppConstants.COMPANY_FEE_FCFA
            ).fold(
                onSuccess = { _statusBanner.value = "Company account verified and activated!" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Company registration failed" }
            )
            _busy.value = false
        }
    }

    fun createContract(
        profile: UserProfile,
        title: String,
        description: String,
        category: String,
        durationText: String,
        clientPayPackageFcfa: Long,
        auctionDeadlineMillis: Long,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repo.createServiceContract(
                profile, title, description, category, durationText, clientPayPackageFcfa, auctionDeadlineMillis
            ).fold(
                onSuccess = {
                    _statusBanner.value = "Contract published to $category live auction market (Initial price: 10,000 FCFA)!"
                    onDone()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Failed to post contract" }
            )
            _busy.value = false
        }
    }

    fun placeBid(contract: ServiceContract, company: UserProfile, bidAmount: Long) {
        viewModelScope.launch {
            _busy.value = true
            repo.placeBid(contract, company, bidAmount).fold(
                onSuccess = { _statusBanner.value = "Bid placed successfully!" },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Bid rejected" }
            )
            _busy.value = false
        }
    }

    fun concludeAuction(contract: ServiceContract) {
        viewModelScope.launch {
            _busy.value = true
            repo.concludeAuctionAwaitingPayment(contract).fold(
                onSuccess = { _statusBanner.value = "Auction concluded. Highest bidder notified for payment." },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Could not conclude auction" }
            )
            _busy.value = false
        }
    }

    fun payAndLegalizeContract(
        contract: ServiceContract,
        buyerProfile: UserProfile,
        paymentMethod: String,
        maskedAccount: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repo.payAndLegalizeContract(contract, buyerProfile, paymentMethod, maskedAccount, _language.value).fold(
                onSuccess = {
                    _statusBanner.value = "Contract paid, signed, stamped & legalized! Chat unlocked."
                    onSuccess()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Payment failed" }
            )
            _busy.value = false
        }
    }

    fun triggerNonPaymentCascade(contract: ServiceContract) {
        viewModelScope.launch {
            _busy.value = true
            repo.cascadeUnpaidContractToNextHighestBidder(contract).fold(
                onSuccess = { msg -> _statusBanner.value = msg },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Cascade failed" }
            )
            _busy.value = false
        }
    }

    fun sendChatMessage(chat: ContractChat, senderName: String, text: String) {
        viewModelScope.launch {
            repo.sendChatMessage(chat, senderName, text).onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to send message"
            }
        }
    }

    fun startCall(chat: ContractChat, callerName: String, callType: String, onCallCreated: (String) -> Unit) {
        viewModelScope.launch {
            repo.startCall(chat, callerName, callType).fold(
                onSuccess = onCallCreated,
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Failed to start call" }
            )
        }
    }

    fun updateCallStatus(callId: String, status: String) {
        viewModelScope.launch {
            repo.updateCallStatus(callId, status)
        }
    }

    fun markNotificationRead(notif: AppNotification) {
        viewModelScope.launch {
            repo.markNotificationRead(notif)
        }
    }

    fun submitProfileChangeRequest(
        currentProfile: UserProfile,
        newName: String,
        newPhone: String,
        newLocation: String,
        newEmail: String,
        newRepresentative: String?,
        reason: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            repo.submitProfileChangeRequest(
                currentProfile, newName, newPhone, newLocation, newEmail, newRepresentative, reason
            ).fold(
                onSuccess = {
                    _statusBanner.value = "Modification request submitted for Admin validation."
                    onDone()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Request failed" }
            )
            _busy.value = false
        }
    }
}
