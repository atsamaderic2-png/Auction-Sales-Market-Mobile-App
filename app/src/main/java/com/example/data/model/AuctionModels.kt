package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object AppConstants {
    const val ADMIN_EMAIL = "atsamaderic2@gmail.com"
    const val CLIENT_FEE_FCFA = 5_000L
    const val COMPANY_FEE_FCFA = 10_000L
    const val CONTRACT_INITIAL_PRICE_FCFA = 10_000L
    const val FOOTER_CREATOR_NAME = "Atsama Owona Jules Deric"
    const val FOOTER_CREATOR_EMAIL = "atsamaderic2@gmail.com"
    const val FOOTER_CREATOR_PHONE = "6 78 07 05 24"
    const val FOOTER_WEBSITE_URL = "https://atsama-dr.vercel.app"
    const val FOOTER_APK_DOWNLOAD_URL = "https://atsama-dr.vercel.app/auctionmarket-latest.apk"

    // Authentic photography of Douala, Cameroon (Wikimedia Commons)
    const val DOUALA_BONANJO_SKYLINE_URL = "https://upload.wikimedia.org/wikipedia/commons/9/99/Douala.JPG"
    const val DOUALA_NOUVELLE_LIBERTE_URL = "https://upload.wikimedia.org/wikipedia/commons/6/67/Statue_de_la_nouvelle_liberte_Douala.jpg"
    const val DOUALA_BONANJO_PLAZA_URL = "https://upload.wikimedia.org/wikipedia/commons/f/fd/Rond_Point_Bonanjo_Douala.jpg"
    const val DOUALA_GRAND_MALL_URL = "https://upload.wikimedia.org/wikipedia/commons/d/db/Douala_Grand_Mall.jpg"
    const val DOUALA_BONANJO_STREET_URL = "https://upload.wikimedia.org/wikipedia/commons/8/86/Bonanjo_douala.jpg"

    fun doualaPhotoForCategory(category: String): String = when {
        category.contains("IT", ignoreCase = true) -> DOUALA_BONANJO_SKYLINE_URL
        category.contains("Construction", ignoreCase = true) -> DOUALA_NOUVELLE_LIBERTE_URL
        category.contains("Solar", ignoreCase = true) -> DOUALA_GRAND_MALL_URL
        category.contains("Security", ignoreCase = true) -> DOUALA_BONANJO_PLAZA_URL
        else -> DOUALA_BONANJO_STREET_URL
    }

    val SERVICE_CATEGORIES = listOf(
        "IT & Software Development",
        "Construction & Civil Engineering",
        "Electrical & Plumbing",
        "Solar & Renewable Energy",
        "Security & Surveillance",
        "Logistics & Transport",
        "Cleaning & Facility Management",
        "Catering & Corporate Events",
        "Legal, Tax & Accounting",
        "Marketing & Consulting"
    )

    val CAMEROON_CITIES = listOf(
        "Douala",
        "Yaoundé",
        "Bafoussam",
        "Garoua",
        "Bamenda",
        "Limbe",
        "Kribi",
        "Maroua",
        "Ngaoundéré",
        "Bertoua"
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountType: String = "CLIENT", // CLIENT or COMPANY
    val verificationStatus: String = "PENDING_AI", // PENDING_AI, PENDING_PAYMENT, VERIFIED, REJECTED
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val cniNumber: String? = null,
    val cniFrontHash: String? = null,
    val cniBackHash: String? = null,
    val selfieHash: String? = null,
    val aiConfidenceScore: Long = 0L,
    val aiVerificationSummary: String = "",
    val companyCategory: String? = null,
    val rccmNumber: String? = null,
    val poBox: String? = null,
    val taxpayerNumber: String? = null,
    val representativeName: String? = null,
    val registrationFeePaid: Boolean = false,
    val preferredLanguage: String = "EN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CameroonCompanyRegistry(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "",
    val rccmNumber: String = "",
    val poBox: String = "",
    val location: String = "",
    val email: String = "",
    val taxpayerNumber: String = "",
    val representative: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceContract(
    @DocumentId val id: String = "",
    val clientUid: String = "",
    val clientName: String = "",
    val clientLocation: String = "",
    val clientCni: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val durationText: String = "",
    val clientPayPackageFcfa: Long = 0L,
    val initialPriceFcfa: Long = AppConstants.CONTRACT_INITIAL_PRICE_FCFA,
    val currentPriceFcfa: Long = AppConstants.CONTRACT_INITIAL_PRICE_FCFA,
    val bidCount: Long = 0L,
    val highestBidderUid: String? = null,
    val highestBidderName: String? = null,
    val highestBidderRccm: String? = null,
    val highestBidderNiu: String? = null,
    val highestBidderEmail: String? = null,
    val highestBidderLocation: String? = null,
    val auctionDeadlineMillis: Long = 0L,
    val status: String = "OPEN", // OPEN, AWAITING_PAYMENT, PAID_LEGALIZED, CANCELLED
    val winnerPaid: Boolean = false,
    val paymentDeadlineMillis: Long? = null,
    val rejectedBidderUids: List<String> = emptyList(),
    val legalizedHash: String? = null,
    val qrPayload: String? = null,
    val legalizedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuctionBid(
    @DocumentId val id: String = "",
    val contractId: String = "",
    val bidderUid: String = "",
    val bidderName: String = "",
    val bidderCategory: String = "",
    val bidderRccm: String = "",
    val bidderNiu: String = "",
    val bidderEmail: String = "",
    val bidderLocation: String = "",
    val amountFcfa: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE, OUTBID, WON_AWAITING_PAYMENT, PAID, FORFEITED
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContractChat(
    @DocumentId val id: String = "",
    val contractId: String = "",
    val clientUid: String = "",
    val clientName: String = "",
    val companyUid: String = "",
    val companyName: String = "",
    val participantUids: List<String> = emptyList(),
    val contractTitle: String = "",
    val lastMessage: String = "",
    @ServerTimestamp val lastUpdatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val contractId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val messageType: String = "TEXT", // CONTRACT_DOCUMENT, TEXT, CALL_EVENT
    val text: String = "",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val contractId: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val calleeUid: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val callType: String = "VOICE", // VOICE, VIDEO
    val status: String = "RINGING", // RINGING, CONNECTED, ENDED, DECLINED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val purpose: String = "", // CLIENT_REGISTRATION, COMPANY_REGISTRATION, CONTRACT_PURCHASE
    val contractId: String? = null,
    val amountFcfa: Long = 0L,
    val paymentMethod: String = "MTN_MOMO", // CARD, MTN_MOMO, ORANGE_MONEY
    val maskedAccount: String = "",
    val referenceCode: String = "",
    val status: String = "SUCCESS",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val title: String = "",
    val body: String = "",
    val notifType: String = "ADMIN_BROADCAST",
    val relatedContractId: String? = null,
    val readByUids: List<String> = emptyList(),
    val senderUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfileChangeRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currentName: String = "",
    val requestedName: String = "",
    val requestedPhone: String = "",
    val requestedLocation: String = "",
    val requestedEmail: String = "",
    val requestedRepresentative: String? = null,
    val reason: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object SeedCameroonRegistry {
    val defaultCompanies = listOf(
        CameroonCompanyRegistry(
            id = "RC_DLA_2021_B_1045",
            name = "KamerTech Solutions SARL",
            category = "IT & Software Development",
            rccmNumber = "RC/DLA/2021/B/1045",
            poBox = "BP 4521 Douala",
            location = "Douala",
            email = "contact@kamertech.cm",
            taxpayerNumber = "M042112345678A",
            representative = "Jean-Paul Mbarga",
            active = true
        ),
        CameroonCompanyRegistry(
            id = "RC_YAO_2019_B_2871",
            name = "BatiCam Construction SA",
            category = "Construction & Civil Engineering",
            rccmNumber = "RC/YAO/2019/B/2871",
            poBox = "BP 1120 Yaoundé",
            location = "Yaoundé",
            email = "direction@baticam.cm",
            taxpayerNumber = "M081987654321B",
            representative = "Hélène Ngo Biyong",
            active = true
        ),
        CameroonCompanyRegistry(
            id = "RC_DLA_2022_B_3319",
            name = "Solaire Energie Cameroun",
            category = "Solar & Renewable Energy",
            rccmNumber = "RC/DLA/2022/B/3319",
            poBox = "BP 8804 Douala",
            location = "Douala",
            email = "info@solairecm.com",
            taxpayerNumber = "M052299887766C",
            representative = "Samuel Fotso",
            active = true
        ),
        CameroonCompanyRegistry(
            id = "RC_YAO_2020_B_5512",
            name = "Vigilance Pro Sécurité",
            category = "Security & Surveillance",
            rccmNumber = "RC/YAO/2020/B/5512",
            poBox = "BP 3090 Yaoundé",
            location = "Yaoundé",
            email = "ops@vigilancepro.cm",
            taxpayerNumber = "M022044556677D",
            representative = "Amadou Bello",
            active = true
        ),
        CameroonCompanyRegistry(
            id = "RC_BAF_2023_B_0914",
            name = "Ouest Logistique Express",
            category = "Logistics & Transport",
            rccmNumber = "RC/BAF/2023/B/0914",
            poBox = "BP 712 Bafoussam",
            location = "Bafoussam",
            email = "dispatch@ouestlog.cm",
            taxpayerNumber = "M012311223344E",
            representative = "Clarisse Tchoupo",
            active = true
        )
    )
}
