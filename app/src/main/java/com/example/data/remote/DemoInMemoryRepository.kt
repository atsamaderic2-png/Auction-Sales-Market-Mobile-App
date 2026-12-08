package com.example.data.remote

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
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.util.Date
import java.util.UUID

enum class DemoPersona(val uid: String) {
    CLIENT("DEMO_CLIENT_DLA_01"),
    COMPANY("DEMO_COMPANY_DLA_02"),
    ADMIN("DEMO_ADMIN_DLA_00")
}

/**
 * Interactive in-memory repository seeded with Douala, Cameroon showcase data so any user
 * can explore Client, Company, Auction, Auto-Cascade, QR Contract, Chat, Calls, and Admin features.
 */
class DemoInMemoryRepository : IAuctionRepository, IAdminRepository {

    private val nowMs = System.currentTimeMillis()
    private fun tsOffset(minutesAgo: Long): Timestamp =
        Timestamp(Date(nowMs - minutesAgo * 60_000L))

    private val _activePersona = MutableStateFlow(DemoPersona.COMPANY)
    val activePersona = _activePersona.asStateFlow()

    fun setPersona(persona: DemoPersona) {
        _activePersona.value = persona
    }

    private fun currentActorUid(): String = _activePersona.value.uid

    private val _users = MutableStateFlow(
        listOf(
            UserProfile(
                id = DemoPersona.CLIENT.uid,
                userId = DemoPersona.CLIENT.uid,
                accountType = "CLIENT",
                verificationStatus = "VERIFIED",
                name = "Marc Eyenga",
                email = "marc.eyenga@douala-client.cm",
                phone = "+237 677 12 34 56",
                location = "Bonanjo, Douala",
                cniNumber = "CM-DLA-98451203",
                cniFrontHash = "SHA256-CNI-FRONT-DLA",
                cniBackHash = "SHA256-CNI-BACK-DLA",
                selfieHash = "SHA256-SELFIE-DLA",
                aiConfidenceScore = 97L,
                aiVerificationSummary = "AI Biometric Match Verified (97% confidence) — CNI & Live Selfie confirmed.",
                registrationFeePaid = true,
                preferredLanguage = "EN",
                createdAt = tsOffset(1440),
                updatedAt = tsOffset(120)
            ),
            UserProfile(
                id = DemoPersona.COMPANY.uid,
                userId = DemoPersona.COMPANY.uid,
                accountType = "COMPANY",
                verificationStatus = "VERIFIED",
                name = "KamerTech Solutions SARL",
                email = "contact@kamertech.cm",
                phone = "+237 699 45 78 10",
                location = "Akwa, Douala",
                aiConfidenceScore = 100L,
                aiVerificationSummary = "Cameroon RCCM/NIU Registry Verified (RC/DLA/2021/B/1045)",
                companyCategory = "IT & Software Development",
                rccmNumber = "RC/DLA/2021/B/1045",
                poBox = "BP 4521 Douala",
                taxpayerNumber = "M042112345678A",
                representativeName = "Jean-Paul Mbarga",
                registrationFeePaid = true,
                preferredLanguage = "EN",
                createdAt = tsOffset(1400),
                updatedAt = tsOffset(90)
            ),
            UserProfile(
                id = DemoPersona.ADMIN.uid,
                userId = DemoPersona.ADMIN.uid,
                accountType = "COMPANY",
                verificationStatus = "VERIFIED",
                name = AppConstants.FOOTER_CREATOR_NAME,
                email = AppConstants.ADMIN_EMAIL,
                phone = "+237 ${AppConstants.FOOTER_CREATOR_PHONE}",
                location = "Douala",
                aiConfidenceScore = 100L,
                aiVerificationSummary = "Platform Administrator (Cameroon Verified)",
                companyCategory = "IT & Software Development",
                rccmNumber = "RC/DLA/2024/A/0001",
                poBox = "BP 1000 Douala",
                taxpayerNumber = "M012400000001A",
                representativeName = AppConstants.FOOTER_CREATOR_NAME,
                registrationFeePaid = true,
                preferredLanguage = "EN",
                createdAt = tsOffset(2000),
                updatedAt = tsOffset(10)
            )
        )
    )

    private val _registry = MutableStateFlow(SeedCameroonRegistry.defaultCompanies)

    private val legalizedCtr = ServiceContract(
        id = "CTR_DLA_004",
        clientUid = DemoPersona.CLIENT.uid,
        clientName = "Marc Eyenga",
        clientLocation = "Bonanjo, Douala",
        clientCni = "CM-DLA-98451203",
        title = "Douala Grand Mall Smart Parking & Ticketing App",
        description = "Design, deploy, and maintain a contactless QR & Mobile Money parking barrier platform for Douala Grand Mall (Bonapriso).",
        category = "IT & Software Development",
        durationText = "90 Days",
        clientPayPackageFcfa = 3_500_000L,
        initialPriceFcfa = 10_000L,
        currentPriceFcfa = 120_000L,
        bidCount = 4L,
        highestBidderUid = DemoPersona.COMPANY.uid,
        highestBidderName = "KamerTech Solutions SARL",
        highestBidderRccm = "RC/DLA/2021/B/1045",
        highestBidderNiu = "M042112345678A",
        highestBidderEmail = "contact@kamertech.cm",
        highestBidderLocation = "Akwa, Douala",
        auctionDeadlineMillis = nowMs - 3_600_000L,
        status = "PAID_LEGALIZED",
        winnerPaid = true,
        legalizedHash = "DLA94F8E21B7C0A34E918B22",
        qrPayload = "AUCTIONMARKET|CTR=CTR_DLA_004|HASH=DLA94F8E21B7C0A34E918B22|CLIENT=Marc Eyenga|COMPANY=KamerTech Solutions SARL|PRICE=120000",
        legalizedAtMillis = nowMs - 1_800_000L,
        createdAt = tsOffset(600),
        updatedAt = tsOffset(30)
    )

    private val _contracts = MutableStateFlow(
        listOf(
            ServiceContract(
                id = "CTR_DLA_001",
                clientUid = DemoPersona.CLIENT.uid,
                clientName = "Marc Eyenga",
                clientLocation = "Bonanjo, Douala",
                clientCni = "CM-DLA-98451203",
                title = "Bonanjo Corporate Fibre & Cloud ERP Rollout",
                description = "Full deployment of multi-branch accounting ERP and redundant fibre failover across 3 offices in Bonanjo & Akwa, Douala.",
                category = "IT & Software Development",
                durationText = "45 Days",
                clientPayPackageFcfa = 2_500_000L,
                initialPriceFcfa = 10_000L,
                currentPriceFcfa = 45_000L,
                bidCount = 3L,
                highestBidderUid = "DEMO_COMP_OTHER",
                highestBidderName = "Douala CyberSec SARL",
                highestBidderRccm = "RC/DLA/2020/B/7721",
                highestBidderNiu = "M092055443322K",
                highestBidderEmail = "bids@cybersec-dla.cm",
                highestBidderLocation = "Bonapriso, Douala",
                auctionDeadlineMillis = nowMs + 18L * 3_600_000L,
                status = "OPEN",
                winnerPaid = false,
                createdAt = tsOffset(180),
                updatedAt = tsOffset(15)
            ),
            ServiceContract(
                id = "CTR_DLA_003",
                clientUid = DemoPersona.CLIENT.uid,
                clientName = "Marc Eyenga",
                clientLocation = "Bonanjo, Douala",
                clientCni = "CM-DLA-98451203",
                title = "Port of Douala Customs Portal Security Audit",
                description = "Penetration testing, firewall hardening, and ISO 27001 readiness audit for freight forwarding operations near Port Autonome de Douala.",
                category = "IT & Software Development",
                durationText = "30 Days",
                clientPayPackageFcfa = 1_800_000L,
                initialPriceFcfa = 10_000L,
                currentPriceFcfa = 85_000L,
                bidCount = 3L,
                highestBidderUid = DemoPersona.COMPANY.uid,
                highestBidderName = "KamerTech Solutions SARL",
                highestBidderRccm = "RC/DLA/2021/B/1045",
                highestBidderNiu = "M042112345678A",
                highestBidderEmail = "contact@kamertech.cm",
                highestBidderLocation = "Akwa, Douala",
                auctionDeadlineMillis = nowMs - 600_000L,
                status = "AWAITING_PAYMENT",
                winnerPaid = false,
                paymentDeadlineMillis = nowMs + 23L * 3_600_000L,
                createdAt = tsOffset(300),
                updatedAt = tsOffset(10)
            ),
            ServiceContract(
                id = "CTR_DLA_002",
                clientUid = DemoPersona.CLIENT.uid,
                clientName = "Marc Eyenga",
                clientLocation = "Akwa, Douala",
                clientCni = "CM-DLA-98451203",
                title = "Akwa Medical Center 25kVA Hybrid Solar Grid",
                description = "Supply & commissioning of 25kVA solar hybrid inverter bank with lithium backup for a 24/7 clinic in Akwa, Douala.",
                category = "Solar & Renewable Energy",
                durationText = "21 Days",
                clientPayPackageFcfa = 4_200_000L,
                initialPriceFcfa = 10_000L,
                currentPriceFcfa = 10_000L,
                bidCount = 0L,
                auctionDeadlineMillis = nowMs + 36L * 3_600_000L,
                status = "OPEN",
                winnerPaid = false,
                createdAt = tsOffset(90),
                updatedAt = tsOffset(90)
            ),
            ServiceContract(
                id = "CTR_DLA_005",
                clientUid = DemoPersona.CLIENT.uid,
                clientName = "Marc Eyenga",
                clientLocation = "Bonabéri, Douala",
                clientCni = "CM-DLA-98451203",
                title = "Bonabéri Warehouse Structural Reinforcement",
                description = "Industrial steel truss inspection, concrete slab resurfacing, and drainage overhaul near Pont sur le Wouri, Bonabéri.",
                category = "Construction & Civil Engineering",
                durationText = "60 Days",
                clientPayPackageFcfa = 8_500_000L,
                initialPriceFcfa = 10_000L,
                currentPriceFcfa = 35_000L,
                bidCount = 2L,
                highestBidderUid = "DEMO_BATI_UID",
                highestBidderName = "BatiCam Construction SA",
                highestBidderRccm = "RC/YAO/2019/B/2871",
                highestBidderNiu = "M081987654321B",
                highestBidderEmail = "direction@baticam.cm",
                highestBidderLocation = "Douala",
                auctionDeadlineMillis = nowMs + 48L * 3_600_000L,
                status = "OPEN",
                winnerPaid = false,
                createdAt = tsOffset(240),
                updatedAt = tsOffset(45)
            ),
            legalizedCtr
        )
    )

    private val _bidsByContract = MutableStateFlow(
        mapOf(
            "CTR_DLA_001" to listOf(
                AuctionBid("B1", "CTR_DLA_001", "DEMO_COMP_OTHER", "Douala CyberSec SARL", "IT & Software Development", "RC/DLA/2020/B/7721", "M092055443322K", "bids@cybersec-dla.cm", "Bonapriso, Douala", 45_000L, "ACTIVE", tsOffset(15)),
                AuctionBid("B2", "CTR_DLA_001", DemoPersona.COMPANY.uid, "KamerTech Solutions SARL", "IT & Software Development", "RC/DLA/2021/B/1045", "M042112345678A", "contact@kamertech.cm", "Akwa, Douala", 30_000L, "OUTBID", tsOffset(40)),
                AuctionBid("B3", "CTR_DLA_001", "DEMO_COMP_OTHER", "Douala CyberSec SARL", "IT & Software Development", "RC/DLA/2020/B/7721", "M092055443322K", "bids@cybersec-dla.cm", "Bonapriso, Douala", 15_000L, "OUTBID", tsOffset(90))
            ),
            "CTR_DLA_003" to listOf(
                AuctionBid("B4", "CTR_DLA_003", DemoPersona.COMPANY.uid, "KamerTech Solutions SARL", "IT & Software Development", "RC/DLA/2021/B/1045", "M042112345678A", "contact@kamertech.cm", "Akwa, Douala", 85_000L, "WON_AWAITING_PAYMENT", tsOffset(10)),
                AuctionBid("B5", "CTR_DLA_003", "DEMO_COMP_OTHER", "Douala CyberSec SARL", "IT & Software Development", "RC/DLA/2020/B/7721", "M092055443322K", "bids@cybersec-dla.cm", "Bonapriso, Douala", 70_000L, "OUTBID", tsOffset(35)),
                AuctionBid("B6", "CTR_DLA_003", "DEMO_NET_UID", "Wouri Cloud Networks", "IT & Software Development", "RC/DLA/2023/B/4410", "M062300112233F", "ops@wouricloud.cm", "Deido, Douala", 50_000L, "OUTBID", tsOffset(65))
            ),
            "CTR_DLA_004" to listOf(
                AuctionBid("B7", "CTR_DLA_004", DemoPersona.COMPANY.uid, "KamerTech Solutions SARL", "IT & Software Development", "RC/DLA/2021/B/1045", "M042112345678A", "contact@kamertech.cm", "Akwa, Douala", 120_000L, "PAID", tsOffset(30))
            )
        )
    )

    private val _chats = MutableStateFlow(
        listOf(
            ContractChat(
                id = "CTR_DLA_004",
                contractId = "CTR_DLA_004",
                clientUid = DemoPersona.CLIENT.uid,
                clientName = "Marc Eyenga",
                companyUid = DemoPersona.COMPANY.uid,
                companyName = "KamerTech Solutions SARL",
                participantUids = listOf(DemoPersona.CLIENT.uid, DemoPersona.COMPANY.uid),
                contractTitle = "Douala Grand Mall Smart Parking & Ticketing App",
                lastMessage = "Site inspection at Douala Grand Mall confirmed for 10:00 AM.",
                lastUpdatedAt = tsOffset(12),
                createdAt = tsOffset(30)
            )
        )
    )

    private val _messagesByChat = MutableStateFlow(
        mapOf(
            "CTR_DLA_004" to listOf(
                ChatMessage(
                    id = "MSG_CONTRACT_DOC",
                    contractId = "CTR_DLA_004",
                    senderUid = DemoPersona.COMPANY.uid,
                    senderName = "AuctionMarket Legal Seal",
                    messageType = "CONTRACT_DOCUMENT",
                    text = QrAndPrintUtils.buildLegalContractText(legalizedCtr, AppLanguage.EN),
                    participantUids = listOf(DemoPersona.CLIENT.uid, DemoPersona.COMPANY.uid),
                    createdAt = tsOffset(30)
                ),
                ChatMessage(
                    id = "MSG_002",
                    contractId = "CTR_DLA_004",
                    senderUid = DemoPersona.CLIENT.uid,
                    senderName = "Marc Eyenga",
                    messageType = "TEXT",
                    text = "Welcome KamerTech! Contract is legalized. When can your engineers inspect the Bonapriso mall entry gates?",
                    participantUids = listOf(DemoPersona.CLIENT.uid, DemoPersona.COMPANY.uid),
                    createdAt = tsOffset(18)
                ),
                ChatMessage(
                    id = "MSG_003",
                    contractId = "CTR_DLA_004",
                    senderUid = DemoPersona.COMPANY.uid,
                    senderName = "KamerTech Solutions SARL",
                    messageType = "TEXT",
                    text = "Site inspection at Douala Grand Mall confirmed for 10:00 AM.",
                    participantUids = listOf(DemoPersona.CLIENT.uid, DemoPersona.COMPANY.uid),
                    createdAt = tsOffset(12)
                )
            )
        )
    )

    private val _calls = MutableStateFlow<List<CallSession>>(emptyList())

    private val _transactions = MutableStateFlow(
        listOf(
            PaymentTransaction("TX_DLA_01", DemoPersona.CLIENT.uid, "Marc Eyenga", "CLIENT_REGISTRATION", null, 5_000L, "MTN_MOMO", "MTN ****3456", "TXN-CM-901245", "SUCCESS", tsOffset(1440)),
            PaymentTransaction("TX_DLA_02", DemoPersona.COMPANY.uid, "KamerTech Solutions SARL", "COMPANY_REGISTRATION", null, 10_000L, "ORANGE_MONEY", "OM ****7810", "TXN-CM-901388", "SUCCESS", tsOffset(1400)),
            PaymentTransaction("TX_DLA_03", DemoPersona.COMPANY.uid, "KamerTech Solutions SARL", "CONTRACT_PURCHASE", "CTR_DLA_004", 120_000L, "CARD", "CARD ****4242", "TXN-CTR-440219", "SUCCESS", tsOffset(30))
        )
    )

    private val _notifications = MutableStateFlow(
        listOf(
            AppNotification(
                id = "NOTIF_DEMO_1",
                targetUid = "ALL",
                title = "Welcome to Douala Service Contract Market",
                body = "Demo Mode Active: Switch between Client, Company, and Admin roles above to test bidding, auto-cascade, QR contracts, chat, calls, and database governance.",
                notifType = "ADMIN_BROADCAST",
                readByUids = emptyList(),
                senderUid = DemoPersona.ADMIN.uid,
                createdAt = tsOffset(5)
            ),
            AppNotification(
                id = "NOTIF_DEMO_2",
                targetUid = DemoPersona.CLIENT.uid,
                title = "Contract Purchased & Legalized!",
                body = "KamerTech Solutions SARL paid 120,000 FCFA for 'Douala Grand Mall Smart Parking & Ticketing App'. Chat & QR Contract unlocked.",
                notifType = "CONTRACT_WON",
                relatedContractId = "CTR_DLA_004",
                readByUids = emptyList(),
                senderUid = DemoPersona.COMPANY.uid,
                createdAt = tsOffset(30)
            ),
            AppNotification(
                id = "NOTIF_DEMO_3",
                targetUid = DemoPersona.COMPANY.uid,
                title = "Action Required: Won Port of Douala Contract",
                body = "You lead 'Port of Douala Customs Portal Security Audit' at 85,000 FCFA. Pay now or test Auto-Cascade to the 2nd highest bidder.",
                notifType = "CONTRACT_WON",
                relatedContractId = "CTR_DLA_003",
                readByUids = emptyList(),
                senderUid = DemoPersona.CLIENT.uid,
                createdAt = tsOffset(10)
            )
        )
    )

    private val _changeRequests = MutableStateFlow(
        listOf(
            ProfileChangeRequest(
                id = "REQ_DEMO_1",
                userId = DemoPersona.CLIENT.uid,
                currentName = "Marc Eyenga",
                requestedName = "Marc Eyenga Ndongo",
                requestedPhone = "+237 677 12 34 99",
                requestedLocation = "Bonapriso, Douala",
                requestedEmail = "marc.eyenga@douala-client.cm",
                reason = "Updated business office street from Bonanjo to Bonapriso.",
                status = "PENDING",
                createdAt = tsOffset(25),
                updatedAt = tsOffset(25)
            )
        )
    )

    override fun observeMyProfile(uid: String): Flow<UserProfile?> =
        _users.map { list -> list.firstOrNull { it.userId == uid || it.id == uid } }

    override suspend fun saveInitialProfileAndCompletePayment(
        profile: UserProfile,
        paymentMethod: String,
        maskedAccount: String,
        feeFcfa: Long
    ): Result<UserProfile> {
        val uid = currentActorUid()
        val updated = profile.copy(
            id = uid,
            userId = uid,
            verificationStatus = "VERIFIED",
            registrationFeePaid = true,
            updatedAt = Timestamp.now(),
            createdAt = profile.createdAt ?: Timestamp.now()
        )
        _users.value = _users.value.filterNot { it.userId == uid } + updated
        val purpose = if (profile.accountType == "COMPANY") "COMPANY_REGISTRATION" else "CLIENT_REGISTRATION"
        val refCode = "TXN-DEMO-${System.currentTimeMillis().toString().takeLast(6)}"
        _transactions.value = listOf(
            PaymentTransaction("TX_${UUID.randomUUID().toString().take(8)}", uid, updated.name, purpose, null, feeFcfa, paymentMethod, maskedAccount, refCode, "SUCCESS", Timestamp.now())
        ) + _transactions.value
        return Result.success(updated)
    }

    override suspend fun updatePreferredLanguage(lang: AppLanguage): Result<Unit> {
        val uid = currentActorUid()
        _users.value = _users.value.map { if (it.userId == uid) it.copy(preferredLanguage = lang.name) else it }
        return Result.success(Unit)
    }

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
        val match = _registry.value.firstOrNull { record ->
            record.active &&
                record.name.trim().equals(name.trim(), ignoreCase = true) &&
                record.category.trim().equals(category.trim(), ignoreCase = true) &&
                record.rccmNumber.trim().equals(rccmNumber.trim(), ignoreCase = true) &&
                record.poBox.trim().equals(poBox.trim(), ignoreCase = true) &&
                record.location.trim().equals(location.trim(), ignoreCase = true) &&
                record.email.trim().equals(email.trim(), ignoreCase = true) &&
                record.taxpayerNumber.trim().equals(taxpayerNumber.trim(), ignoreCase = true) &&
                record.representative.trim().equals(representative.trim(), ignoreCase = true)
        }
        return Result.success(match)
    }

    override fun observeOpenMarketContracts(categoryFilter: String?): Flow<List<ServiceContract>> =
        _contracts.map { list ->
            list.filter {
                it.status == "OPEN" && (categoryFilter.isNullOrBlank() || it.category == categoryFilter)
            }
        }

    override fun observeMyCreatedContracts(uid: String): Flow<List<ServiceContract>> =
        _contracts.map { list -> list.filter { it.clientUid == uid } }

    override fun observeMyWonContracts(uid: String): Flow<List<ServiceContract>> =
        _contracts.map { list -> list.filter { it.highestBidderUid == uid } }

    override fun observeContractById(contractId: String): Flow<ServiceContract?> =
        _contracts.map { list -> list.firstOrNull { it.id == contractId } }

    override fun observeContractBids(contractId: String): Flow<List<AuctionBid>> =
        _bidsByContract.map { map -> map[contractId].orEmpty().sortedByDescending { it.amountFcfa } }

    override suspend fun createServiceContract(
        profile: UserProfile,
        title: String,
        description: String,
        category: String,
        durationText: String,
        clientPayPackageFcfa: Long,
        auctionDeadlineMillis: Long
    ): Result<String> {
        val id = "CTR_DLA_${System.currentTimeMillis().toString().takeLast(4)}"
        val newContract = ServiceContract(
            id = id,
            clientUid = profile.userId,
            clientName = SecurityValidator.sanitizePlainText(profile.name, 120),
            clientLocation = SecurityValidator.sanitizePlainText(profile.location, 120),
            clientCni = SecurityValidator.sanitizePlainText(profile.cniNumber ?: profile.rccmNumber ?: "VERIFIED", 40),
            title = SecurityValidator.sanitizePlainText(title, 140),
            description = SecurityValidator.sanitizePlainText(description, 2500),
            category = category,
            durationText = SecurityValidator.sanitizePlainText(durationText, 80),
            clientPayPackageFcfa = clientPayPackageFcfa.coerceAtLeast(10_000L),
            initialPriceFcfa = AppConstants.CONTRACT_INITIAL_PRICE_FCFA,
            currentPriceFcfa = AppConstants.CONTRACT_INITIAL_PRICE_FCFA,
            bidCount = 0L,
            auctionDeadlineMillis = auctionDeadlineMillis,
            status = "OPEN",
            winnerPaid = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _contracts.value = listOf(newContract) + _contracts.value
        return Result.success(id)
    }

    override suspend fun placeBid(
        contract: ServiceContract,
        company: UserProfile,
        bidAmountFcfa: Long
    ): Result<Unit> {
        if (company.accountType != "COMPANY" || company.companyCategory != contract.category) {
            return Result.failure(IllegalArgumentException("Switch to a verified company in '${contract.category}' to bid."))
        }
        val effectiveBid = if (bidAmountFcfa <= contract.currentPriceFcfa) contract.currentPriceFcfa + 5_000L else bidAmountFcfa
        val newBid = AuctionBid(
            id = "BID_${UUID.randomUUID().toString().take(8)}",
            contractId = contract.id,
            bidderUid = company.userId,
            bidderName = company.name,
            bidderCategory = company.companyCategory ?: contract.category,
            bidderRccm = company.rccmNumber ?: "N/A",
            bidderNiu = company.taxpayerNumber ?: "N/A",
            bidderEmail = company.email,
            bidderLocation = company.location,
            amountFcfa = effectiveBid,
            status = "ACTIVE",
            createdAt = Timestamp.now()
        )
        _contracts.value = _contracts.value.map {
            if (it.id == contract.id) {
                it.copy(
                    currentPriceFcfa = effectiveBid,
                    bidCount = it.bidCount + 1L,
                    highestBidderUid = company.userId,
                    highestBidderName = company.name,
                    highestBidderRccm = company.rccmNumber,
                    highestBidderNiu = company.taxpayerNumber,
                    highestBidderEmail = company.email,
                    highestBidderLocation = company.location,
                    updatedAt = Timestamp.now()
                )
            } else it
        }
        val existingBids = _bidsByContract.value[contract.id].orEmpty().map { it.copy(status = "OUTBID") }
        _bidsByContract.value = _bidsByContract.value + (contract.id to (listOf(newBid) + existingBids))
        return Result.success(Unit)
    }

    override suspend fun concludeAuctionAwaitingPayment(contract: ServiceContract): Result<Unit> {
        _contracts.value = _contracts.value.map {
            if (it.id == contract.id) {
                it.copy(
                    status = "AWAITING_PAYMENT",
                    paymentDeadlineMillis = System.currentTimeMillis() + 24L * 3_600_000L,
                    updatedAt = Timestamp.now()
                )
            } else it
        }
        return Result.success(Unit)
    }

    override suspend fun payAndLegalizeContract(
        contract: ServiceContract,
        buyerProfile: UserProfile,
        paymentMethod: String,
        maskedAccount: String,
        lang: AppLanguage
    ): Result<Unit> {
        val nowMillis = System.currentTimeMillis()
        val hash = SecurityValidator.sha256Hex("${contract.id}|${buyerProfile.userId}|$nowMillis").take(24).uppercase()
        val qrPayload = "AUCTIONMARKET|CTR=${contract.id}|HASH=$hash|CLIENT=${contract.clientName}|COMPANY=${buyerProfile.name}|PRICE=${contract.currentPriceFcfa}"
        val legalized = contract.copy(
            status = "PAID_LEGALIZED",
            winnerPaid = true,
            highestBidderUid = buyerProfile.userId,
            highestBidderName = buyerProfile.name,
            legalizedHash = hash,
            qrPayload = qrPayload,
            legalizedAtMillis = nowMillis,
            updatedAt = Timestamp.now()
        )
        _contracts.value = _contracts.value.map { if (it.id == contract.id) legalized else it }

        val participants = listOf(contract.clientUid, buyerProfile.userId).distinct()
        val chat = ContractChat(
            id = contract.id,
            contractId = contract.id,
            clientUid = contract.clientUid,
            clientName = contract.clientName,
            companyUid = buyerProfile.userId,
            companyName = buyerProfile.name,
            participantUids = participants,
            contractTitle = contract.title,
            lastMessage = "Legalized Contract Document Issued (QR Verified)",
            lastUpdatedAt = Timestamp.now(),
            createdAt = Timestamp.now()
        )
        _chats.value = listOf(chat) + _chats.value.filterNot { it.contractId == contract.id }

        val firstMsg = ChatMessage(
            id = "MSG_CONTRACT_DOC",
            contractId = contract.id,
            senderUid = buyerProfile.userId,
            senderName = "AuctionMarket Legal Seal",
            messageType = "CONTRACT_DOCUMENT",
            text = QrAndPrintUtils.buildLegalContractText(legalized, lang),
            participantUids = participants,
            createdAt = Timestamp.now()
        )
        _messagesByChat.value = _messagesByChat.value + (contract.id to listOf(firstMsg))

        _transactions.value = listOf(
            PaymentTransaction(
                id = "TX_${UUID.randomUUID().toString().take(8)}",
                userId = buyerProfile.userId,
                userName = buyerProfile.name,
                purpose = "CONTRACT_PURCHASE",
                contractId = contract.id,
                amountFcfa = contract.currentPriceFcfa,
                paymentMethod = paymentMethod,
                maskedAccount = maskedAccount,
                referenceCode = "TXN-CTR-${nowMillis.toString().takeLast(6)}",
                status = "SUCCESS",
                createdAt = Timestamp.now()
            )
        ) + _transactions.value

        _notifications.value = listOf(
            AppNotification(
                id = "N_${UUID.randomUUID().toString().take(8)}",
                targetUid = contract.clientUid,
                title = "Contract Purchased & Legalized!",
                body = "${buyerProfile.name} paid ${QrAndPrintUtils.formatFcfa(contract.currentPriceFcfa)} for '${contract.title}'. Chat & Legal QR Contract are live.",
                notifType = "CONTRACT_WON",
                relatedContractId = contract.id,
                senderUid = buyerProfile.userId,
                createdAt = Timestamp.now()
            )
        ) + _notifications.value
        return Result.success(Unit)
    }

    override suspend fun cascadeUnpaidContractToNextHighestBidder(contract: ServiceContract): Result<String> {
        val defaultedUid = contract.highestBidderUid ?: return Result.failure(IllegalStateException("No bidder to cascade from"))
        val updatedRejected = (contract.rejectedBidderUids + defaultedUid).distinct()
        val bids = _bidsByContract.value[contract.id].orEmpty().sortedByDescending { it.amountFcfa }
        val nextBid = bids.firstOrNull { it.bidderUid !in updatedRejected }
        return if (nextBid != null) {
            _contracts.value = _contracts.value.map {
                if (it.id == contract.id) {
                    it.copy(
                        status = "AWAITING_PAYMENT",
                        currentPriceFcfa = nextBid.amountFcfa,
                        highestBidderUid = nextBid.bidderUid,
                        highestBidderName = nextBid.bidderName,
                        highestBidderRccm = nextBid.bidderRccm,
                        highestBidderNiu = nextBid.bidderNiu,
                        highestBidderEmail = nextBid.bidderEmail,
                        highestBidderLocation = nextBid.bidderLocation,
                        rejectedBidderUids = updatedRejected,
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
            Result.success("Cascaded to ${nextBid.bidderName} (${QrAndPrintUtils.formatFcfa(nextBid.amountFcfa)})")
        } else {
            _contracts.value = _contracts.value.map {
                if (it.id == contract.id) {
                    it.copy(
                        status = "OPEN",
                        currentPriceFcfa = AppConstants.CONTRACT_INITIAL_PRICE_FCFA,
                        highestBidderUid = "",
                        highestBidderName = "",
                        highestBidderRccm = "",
                        highestBidderNiu = "",
                        highestBidderEmail = "",
                        highestBidderLocation = "",
                        rejectedBidderUids = updatedRejected,
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
            Result.success("No other bidders remaining; contract reopened at 10,000 FCFA.")
        }
    }

    override fun observeMyChats(uid: String): Flow<List<ContractChat>> =
        _chats.map { list ->
            if (_activePersona.value == DemoPersona.ADMIN) list
            else list.filter { uid in it.participantUids }
        }

    override fun observeChatMessages(contractId: String, uid: String): Flow<List<ChatMessage>> =
        _messagesByChat.map { map -> map[contractId].orEmpty() }

    override suspend fun sendChatMessage(
        chat: ContractChat,
        senderName: String,
        text: String,
        messageType: String
    ): Result<Unit> {
        val clean = SecurityValidator.sanitizePlainText(text, 4000)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Empty message"))
        val msg = ChatMessage(
            id = "MSG_${UUID.randomUUID().toString().take(8)}",
            contractId = chat.contractId,
            senderUid = currentActorUid(),
            senderName = senderName,
            messageType = messageType,
            text = clean,
            participantUids = chat.participantUids,
            createdAt = Timestamp.now()
        )
        _messagesByChat.value = _messagesByChat.value + (chat.contractId to (_messagesByChat.value[chat.contractId].orEmpty() + msg))
        _chats.value = _chats.value.map {
            if (it.contractId == chat.contractId) it.copy(lastMessage = clean.take(120), lastUpdatedAt = Timestamp.now()) else it
        }
        return Result.success(Unit)
    }

    override fun observeMyCalls(uid: String): Flow<List<CallSession>> =
        _calls.map { list -> list.filter { uid in it.participantUids || _activePersona.value == DemoPersona.ADMIN } }

    override suspend fun startCall(chat: ContractChat, callerName: String, callType: String): Result<String> {
        val uid = currentActorUid()
        val calleeUid = if (uid == chat.clientUid) chat.companyUid else chat.clientUid
        val calleeName = if (uid == chat.clientUid) chat.companyName else chat.clientName
        val id = "CALL_${UUID.randomUUID().toString().take(8)}"
        val session = CallSession(
            id = id,
            contractId = chat.contractId,
            callerUid = uid,
            callerName = callerName,
            calleeUid = calleeUid,
            calleeName = calleeName,
            participantUids = chat.participantUids,
            callType = callType,
            status = "CONNECTED",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _calls.value = listOf(session) + _calls.value
        sendChatMessage(chat, callerName, "Started a $callType call", "CALL_EVENT")
        return Result.success(id)
    }

    override suspend fun updateCallStatus(callId: String, status: String): Result<Unit> {
        _calls.value = _calls.value.map { if (it.id == callId) it.copy(status = status, updatedAt = Timestamp.now()) else it }
        return Result.success(Unit)
    }

    override fun observeMyTransactions(uid: String): Flow<List<PaymentTransaction>> =
        _transactions.map { list ->
            if (_activePersona.value == DemoPersona.ADMIN) list
            else list.filter { it.userId == uid }
        }

    override fun observeMyNotifications(uid: String): Flow<List<AppNotification>> =
        _notifications.map { list ->
            if (_activePersona.value == DemoPersona.ADMIN) list
            else list.filter { it.targetUid == uid || it.targetUid == "ALL" }
        }

    override suspend fun markNotificationRead(notif: AppNotification): Result<Unit> {
        val uid = currentActorUid()
        _notifications.value = _notifications.value.map {
            if (it.id == notif.id && uid !in it.readByUids) it.copy(readByUids = it.readByUids + uid) else it
        }
        return Result.success(Unit)
    }

    override fun observeMyProfileChangeRequests(uid: String): Flow<List<ProfileChangeRequest>> =
        _changeRequests.map { list -> list.filter { it.userId == uid } }

    override suspend fun submitProfileChangeRequest(
        currentProfile: UserProfile,
        newName: String,
        newPhone: String,
        newLocation: String,
        newEmail: String,
        newRepresentative: String?,
        reason: String
    ): Result<Unit> {
        val req = ProfileChangeRequest(
            id = "REQ_${UUID.randomUUID().toString().take(8)}",
            userId = currentProfile.userId,
            currentName = currentProfile.name,
            requestedName = newName,
            requestedPhone = newPhone,
            requestedLocation = newLocation,
            requestedEmail = newEmail,
            requestedRepresentative = newRepresentative,
            reason = reason,
            status = "PENDING",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _changeRequests.value = listOf(req) + _changeRequests.value
        return Result.success(Unit)
    }

    // --- ADMIN METHODS (Always unlocked in Demo Mode) ---
    override fun isCurrentUserAdmin(): Boolean = true
    override fun observeAllUsers(): Flow<List<UserProfile>> = _users.asStateFlow()
    override fun observeAllRegistry(): Flow<List<CameroonCompanyRegistry>> = _registry.asStateFlow()
    override fun observeAllContracts(): Flow<List<ServiceContract>> = _contracts.asStateFlow()
    override fun observeAllTransactions(): Flow<List<PaymentTransaction>> = _transactions.asStateFlow()
    override fun observeAllChats(): Flow<List<ContractChat>> = _chats.asStateFlow()
    override fun observeAllChangeRequests(): Flow<List<ProfileChangeRequest>> = _changeRequests.asStateFlow()
    override fun observeAllNotifications(): Flow<List<AppNotification>> = _notifications.asStateFlow()
    override fun observeAdminChatMessages(contractId: String): Flow<List<ChatMessage>> =
        _messagesByChat.map { it[contractId].orEmpty() }

    override suspend fun seedCameroonRegistry(): Result<Int> {
        _registry.value = (SeedCameroonRegistry.defaultCompanies + _registry.value).distinctBy { it.rccmNumber }
        return Result.success(SeedCameroonRegistry.defaultCompanies.size)
    }

    override suspend fun upsertRegistryCompany(company: CameroonCompanyRegistry): Result<Unit> {
        val id = company.id.ifBlank { SecurityValidator.normalizeIdKey(company.rccmNumber) }
        val saved = company.copy(id = id, updatedAt = Timestamp.now())
        _registry.value = _registry.value.filterNot { it.id == id } + saved
        return Result.success(Unit)
    }

    override suspend fun deleteRegistryCompany(registryId: String): Result<Unit> {
        _registry.value = _registry.value.filterNot { it.id == registryId }
        return Result.success(Unit)
    }

    override suspend fun upsertUserByAdmin(profile: UserProfile): Result<Unit> {
        val uid = profile.userId.ifBlank { profile.id }.ifBlank { "USR_${UUID.randomUUID().toString().take(8)}" }
        val saved = profile.copy(id = uid, userId = uid, updatedAt = Timestamp.now())
        _users.value = _users.value.filterNot { it.userId == uid || it.id == uid } + saved
        return Result.success(Unit)
    }

    override suspend fun deleteUserByAdmin(userId: String): Result<Unit> {
        _users.value = _users.value.filterNot { it.userId == userId || it.id == userId }
        return Result.success(Unit)
    }

    override suspend fun resolveProfileChangeRequest(
        req: ProfileChangeRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        _changeRequests.value = _changeRequests.value.map {
            if (it.id == req.id) it.copy(status = if (approve) "APPROVED" else "REJECTED", adminNote = adminNote, updatedAt = Timestamp.now())
            else it
        }
        if (approve) {
            _users.value = _users.value.map { u ->
                if (u.userId == req.userId) {
                    u.copy(
                        name = req.requestedName,
                        phone = req.requestedPhone,
                        location = req.requestedLocation,
                        email = req.requestedEmail,
                        representativeName = req.requestedRepresentative ?: u.representativeName,
                        updatedAt = Timestamp.now()
                    )
                } else u
            }
        }
        _notifications.value = listOf(
            AppNotification(
                id = "N_${UUID.randomUUID().toString().take(8)}",
                targetUid = req.userId,
                title = if (approve) "Profile Update Approved" else "Profile Update Rejected",
                body = if (approve) "Admin validated your profile changes ($adminNote)." else "Admin declined profile change: $adminNote",
                notifType = "ACCOUNT_VERIFIED",
                senderUid = DemoPersona.ADMIN.uid,
                createdAt = Timestamp.now()
            )
        ) + _notifications.value
        return Result.success(Unit)
    }

    override suspend fun updateContractStatusByAdmin(contractId: String, newStatus: String): Result<Unit> {
        _contracts.value = _contracts.value.map {
            if (it.id == contractId) it.copy(status = newStatus, updatedAt = Timestamp.now()) else it
        }
        return Result.success(Unit)
    }

    override suspend fun deleteContractByAdmin(contractId: String): Result<Unit> {
        _contracts.value = _contracts.value.filterNot { it.id == contractId }
        return Result.success(Unit)
    }

    override suspend fun addTransactionByAdmin(tx: PaymentTransaction): Result<Unit> {
        val id = tx.id.ifBlank { "TX_ADM_${UUID.randomUUID().toString().take(8)}" }
        _transactions.value = listOf(tx.copy(id = id, createdAt = Timestamp.now())) + _transactions.value
        return Result.success(Unit)
    }

    override suspend fun deleteTransactionByAdmin(txId: String): Result<Unit> {
        _transactions.value = _transactions.value.filterNot { it.id == txId }
        return Result.success(Unit)
    }

    override suspend fun deleteChatMessageByAdmin(contractId: String, messageId: String): Result<Unit> {
        _messagesByChat.value = _messagesByChat.value + (
            contractId to _messagesByChat.value[contractId].orEmpty().filterNot { it.id == messageId }
        )
        return Result.success(Unit)
    }

    override suspend fun sendAdminNotification(targetUid: String, title: String, body: String): Result<Unit> {
        _notifications.value = listOf(
            AppNotification(
                id = "N_ADM_${UUID.randomUUID().toString().take(8)}",
                targetUid = targetUid.ifBlank { "ALL" },
                title = title,
                body = body,
                notifType = "ADMIN_BROADCAST",
                senderUid = DemoPersona.ADMIN.uid,
                createdAt = Timestamp.now()
            )
        ) + _notifications.value
        return Result.success(Unit)
    }

    override suspend fun deleteNotificationByAdmin(notifId: String): Result<Unit> {
        _notifications.value = _notifications.value.filterNot { it.id == notifId }
        return Result.success(Unit)
    }
}
