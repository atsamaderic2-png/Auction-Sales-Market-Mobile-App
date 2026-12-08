package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.QrAndPrintUtils
import com.example.core.SecurityValidator
import com.example.data.model.AppConstants
import com.example.data.model.ServiceContract
import com.example.data.remote.DemoPersona
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldRich
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import okhttp3.OkHttpClient

private object DoualaImageLoaderHolder {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            instance ?: run {
                val okHttp = OkHttpClient.Builder()
                    .addInterceptor { chain ->
                        val req = chain.request().newBuilder()
                            .header("User-Agent", "AuctionMarketCameroon/1.0 (https://atsama-dr.vercel.app)")
                            .build()
                        chain.proceed(req)
                    }
                    .build()
                ImageLoader.Builder(context.applicationContext)
                    .okHttpClient(okHttp)
                    .crossfade(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

@Composable
fun DoualaNetworkImage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    caption: String? = null
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { DoualaImageLoaderHolder.get(context) }

    Box(modifier = modifier) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            imageLoader = imageLoader,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            alpha = alpha,
            modifier = Modifier.fillMaxSize(),
            loading = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldRich))),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = GoldBright,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }
            },
            error = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(EmeraldDeep, EmeraldRich))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.LocationCity, contentDescription = null, tint = GoldBright, modifier = Modifier.size(32.dp))
                        Text("Douala, Cameroun", color = GoldBright, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        )

        if (!caption.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = EmeraldDeep.copy(alpha = 0.82f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Default.LocationCity, contentDescription = null, tint = GoldBright, modifier = Modifier.size(14.dp))
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DemoRoleSwitcherBar(
    strings: AppStrings,
    activePersona: DemoPersona,
    onSelectPersona: (DemoPersona) -> Unit,
    onOpenKycTour: () -> Unit,
    onExitDemo: () -> Unit
) {
    Surface(
        color = GoldContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.demoModeBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldOnContainer,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = onOpenKycTour,
                        modifier = Modifier.testTag("demo_kyc_tour_btn")
                    ) {
                        Icon(Icons.Default.Badge, null, Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("KYC Demo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = onExitDemo,
                        modifier = Modifier.testTag("exit_demo_btn")
                    ) {
                        Text(strings.exitDemoToAuth, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = activePersona == DemoPersona.CLIENT,
                    onClick = { onSelectPersona(DemoPersona.CLIENT) },
                    label = { Text(strings.demoClientRole, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Default.Person, null, Modifier.size(15.dp)) },
                    modifier = Modifier.testTag("demo_role_client_chip")
                )
                FilterChip(
                    selected = activePersona == DemoPersona.COMPANY,
                    onClick = { onSelectPersona(DemoPersona.COMPANY) },
                    label = { Text(strings.demoCompanyRole, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Default.Business, null, Modifier.size(15.dp)) },
                    modifier = Modifier.testTag("demo_role_company_chip")
                )
                FilterChip(
                    selected = activePersona == DemoPersona.ADMIN,
                    onClick = { onSelectPersona(DemoPersona.ADMIN) },
                    label = { Text(strings.demoAdminRole, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Default.AdminPanelSettings, null, Modifier.size(15.dp)) },
                    modifier = Modifier.testTag("demo_role_admin_chip")
                )
            }
        }
    }
}

@Composable
fun LanguageToggleChip(
    language: AppLanguage,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
        modifier = modifier.testTag("language_toggle_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = "Language",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (language == AppLanguage.EN) "EN / FR" else "FR / EN",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun StatusPill(status: String) {
    val (bg, fg) = when (status.uppercase()) {
        "VERIFIED", "PAID_LEGALIZED", "SUCCESS", "APPROVED", "ACTIVE" ->
            StatusSuccess.copy(alpha = 0.14f) to StatusSuccess
        "AWAITING_PAYMENT", "PENDING", "PENDING_AI", "PENDING_PAYMENT", "RINGING" ->
            StatusWarning.copy(alpha = 0.16f) to StatusWarning
        "REJECTED", "CANCELLED", "FORFEITED", "FAILED", "DECLINED" ->
            StatusDanger.copy(alpha = 0.14f) to StatusDanger
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun CreatorFooter(strings: AppStrings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldDeep)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                Text(
                    text = AppConstants.FOOTER_CREATOR_NAME,
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldBright
                )
            }
            Text(
                text = "${AppConstants.FOOTER_CREATOR_EMAIL} • +237 ${AppConstants.FOOTER_CREATOR_PHONE}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f)
            )
            Text(
                text = AppConstants.FOOTER_WEBSITE_URL,
                style = MaterialTheme.typography.labelMedium,
                color = GoldBright,
                modifier = Modifier
                    .clickable {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppConstants.FOOTER_WEBSITE_URL)))
                    }
                    .padding(vertical = 2.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppConstants.FOOTER_WEBSITE_URL)))
                    },
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                    modifier = Modifier.weight(1f).testTag("footer_website_btn")
                ) {
                    Text(strings.footerWebsite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(AppConstants.FOOTER_APK_DOWNLOAD_URL)))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                    modifier = Modifier.weight(1f).testTag("footer_apk_download_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.footerDownloadApk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun PaymentCheckoutDialog(
    title: String,
    amountFcfa: Long,
    strings: AppStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmPayment: (method: String, maskedAccount: String) -> Unit
) {
    var selectedMethod by remember { mutableStateOf("MTN_MOMO") }
    var momoPhone by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }
    var cardHolder by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = QrAndPrintUtils.formatFcfa(amountFcfa),
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = selectedMethod == "MTN_MOMO",
                        onClick = { selectedMethod = "MTN_MOMO"; errorMsg = null },
                        label = { Text("MTN MoMo", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = selectedMethod == "ORANGE_MONEY",
                        onClick = { selectedMethod = "ORANGE_MONEY"; errorMsg = null },
                        label = { Text("Orange", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.AccountBalanceWallet, null, Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = selectedMethod == "CARD",
                        onClick = { selectedMethod = "CARD"; errorMsg = null },
                        label = { Text("Card", maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.CreditCard, null, Modifier.size(16.dp)) }
                    )
                }

                if (selectedMethod == "MTN_MOMO" || selectedMethod == "ORANGE_MONEY") {
                    val hint = if (selectedMethod == "MTN_MOMO") "+237 67X / 68X / 650-654" else "+237 69X / 655-659"
                    OutlinedTextField(
                        value = momoPhone,
                        onValueChange = { momoPhone = it },
                        label = { Text("${strings.phoneNumber} ($hint)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_momo_phone_input")
                    )
                } else {
                    OutlinedTextField(
                        value = cardHolder,
                        onValueChange = { cardHolder = it },
                        label = { Text("Cardholder Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cardNumber,
                        onValueChange = { cardNumber = it.filter { ch -> ch.isDigit() || ch == ' ' }.take(23) },
                        label = { Text("Card Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payment_card_number_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cardExpiry,
                            onValueChange = { cardExpiry = it.take(5) },
                            label = { Text("MM/YY") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cardCvv,
                            onValueChange = { cardCvv = it.filter(Char::isDigit).take(4) },
                            label = { Text("CVV") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Lock, null, modifier = Modifier.size(14.dp), tint = StatusSuccess)
                    Text(
                        "Encrypted & logged in Transaction Ledger",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    when (selectedMethod) {
                        "MTN_MOMO" -> {
                            if (!SecurityValidator.isValidMtnMomo(momoPhone)) {
                                errorMsg = "Enter a valid Cameroon MTN MoMo number (67x, 68x, 650-654)."
                            } else {
                                onConfirmPayment("MTN_MOMO", SecurityValidator.maskPaymentAccount("MTN_MOMO", momoPhone))
                            }
                        }
                        "ORANGE_MONEY" -> {
                            if (!SecurityValidator.isValidOrangeMoney(momoPhone)) {
                                errorMsg = "Enter a valid Cameroon Orange Money number (69x, 655-659)."
                            } else {
                                onConfirmPayment("ORANGE_MONEY", SecurityValidator.maskPaymentAccount("ORANGE_MONEY", momoPhone))
                            }
                        }
                        else -> {
                            if (cardHolder.isBlank() || !SecurityValidator.isValidLuhnCard(cardNumber) ||
                                !SecurityValidator.isValidCardExpiry(cardExpiry) || cardCvv.length !in 3..4
                            ) {
                                errorMsg = "Enter a valid Credit/Debit card (Luhn verified), MM/YY, and CVV."
                            } else {
                                onConfirmPayment("CARD", SecurityValidator.maskPaymentAccount("CARD", cardNumber))
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_payment_btn")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(strings.confirmPayment)
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun LegalContractQrDialog(
    contract: ServiceContract,
    strings: AppStrings,
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qrPayload = contract.qrPayload ?: "AUCTIONMARKET|CTR=${contract.id}|HASH=${contract.legalizedHash.orEmpty()}"
    val qrBitmap: Bitmap? = remember(qrPayload) { QrAndPrintUtils.generateQrBitmap(qrPayload, 480) }
    val contractText = remember(contract, lang) { QrAndPrintUtils.buildLegalContractText(contract, lang) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.QrCode2, null, tint = GoldPrimary)
                Text(strings.viewLegalContract, style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (qrBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(2.dp, GoldPrimary),
                        modifier = Modifier.padding(4.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Contract Scannable QR Code",
                            modifier = Modifier.size(180.dp).padding(10.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldContainer,
                    border = BorderStroke(1.dp, GoldPrimary)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = StatusSuccess, modifier = Modifier.size(16.dp))
                        Text(
                            "SIGNED • STAMPED • LEGALIZED",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldOnContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                HorizontalDivider()
                Text(
                    text = contractText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { QrAndPrintUtils.printLegalContract(context, contract, lang) },
                modifier = Modifier.testTag("print_legal_contract_btn")
            ) {
                Icon(Icons.Default.Print, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.printContract)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
