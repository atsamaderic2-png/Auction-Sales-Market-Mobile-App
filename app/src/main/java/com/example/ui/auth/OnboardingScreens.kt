package com.example.ui.auth

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.core.AppLanguage
import com.example.core.SecurityValidator
import com.example.core.stringsFor
import com.example.data.model.AppConstants
import com.example.data.model.SeedCameroonRegistry
import com.example.ui.components.CreatorFooter
import com.example.ui.components.DoualaNetworkImage
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.PaymentCheckoutDialog
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.viewmodel.AiKycUiState
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.RegistryCheckState

private enum class OnboardingMode { CHOOSER, CLIENT_FORM, COMPANY_FORM }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    viewModel: MainViewModel,
    language: AppLanguage,
    defaultEmail: String,
    defaultName: String,
    aiKycState: AiKycUiState,
    registryState: RegistryCheckState,
    isBusy: Boolean,
    onEnterDemoMode: (() -> Unit)? = null,
    onBackToDemo: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = remember(language) { stringsFor(language) }

    var mode by remember { mutableStateOf(OnboardingMode.CHOOSER) }

    if (mode != OnboardingMode.CHOOSER || onBackToDemo != null) {
        BackHandler {
            if (mode != OnboardingMode.CHOOSER) {
                mode = OnboardingMode.CHOOSER
                viewModel.resetOnboardingStates()
            } else {
                onBackToDemo?.invoke()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (mode != OnboardingMode.CHOOSER || onBackToDemo != null) {
                        IconButton(onClick = {
                            if (mode != OnboardingMode.CHOOSER) {
                                mode = OnboardingMode.CHOOSER
                                viewModel.resetOnboardingStates()
                            } else {
                                onBackToDemo?.invoke()
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Text(
                        text = when (mode) {
                            OnboardingMode.CHOOSER -> strings.chooseAccountType
                            OnboardingMode.CLIENT_FORM -> strings.clientAccountTitle
                            OnboardingMode.COMPANY_FORM -> strings.companyAccountTitle
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LanguageToggleChip(language = language, onToggle = viewModel::toggleLanguage)
                    if (onBackToDemo != null) {
                        TextButton(onClick = onBackToDemo) {
                            Text("Demo")
                        }
                    } else {
                        TextButton(onClick = { signOutUser(credentialManager, scope) }) {
                            Text(strings.signOut)
                        }
                    }
                }
            }

            when (mode) {
                OnboardingMode.CHOOSER -> {
                    DoualaNetworkImage(
                        imageUrl = AppConstants.DOUALA_NOUVELLE_LIBERTE_URL,
                        contentDescription = "La Nouvelle Liberté Monument, Douala, Cameroon",
                        caption = "La Nouvelle Liberté • Douala",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )

                    if (onEnterDemoMode != null) {
                        Button(
                            onClick = onEnterDemoMode,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding_enter_demo_btn")
                        ) {
                            Text(strings.launchClientDemo, fontWeight = FontWeight.Bold)
                        }
                    }

                    AccountTypeOptionCard(
                        icon = Icons.Default.Person,
                        title = strings.clientAccountTitle,
                        subtitle = strings.clientAccountDesc,
                        badge = "5,000 FCFA + AI KYC",
                        testTag = "select_client_account_card",
                        onClick = { mode = OnboardingMode.CLIENT_FORM }
                    )

                    AccountTypeOptionCard(
                        icon = Icons.Default.Business,
                        title = strings.companyAccountTitle,
                        subtitle = strings.companyAccountDesc,
                        badge = "10,000 FCFA + RCCM",
                        testTag = "select_company_account_card",
                        onClick = { mode = OnboardingMode.COMPANY_FORM }
                    )
                }

                OnboardingMode.CLIENT_FORM -> {
                    ClientKycRegistrationForm(
                        viewModel = viewModel,
                        language = language,
                        defaultEmail = defaultEmail,
                        defaultName = defaultName,
                        aiKycState = aiKycState,
                        isBusy = isBusy
                    )
                }

                OnboardingMode.COMPANY_FORM -> {
                    CompanyRegistryRegistrationForm(
                        viewModel = viewModel,
                        language = language,
                        defaultEmail = defaultEmail,
                        registryState = registryState,
                        isBusy = isBusy
                    )
                }
            }

            CreatorFooter(strings = strings)
        }
    }
}

@Composable
private fun AccountTypeOptionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, GoldPrimary.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldDeep,
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientKycRegistrationForm(
    viewModel: MainViewModel,
    language: AppLanguage,
    defaultEmail: String,
    defaultName: String,
    aiKycState: AiKycUiState,
    isBusy: Boolean
) {
    val context = LocalContext.current
    val strings = remember(language) { stringsFor(language) }

    var name by remember { mutableStateOf(defaultName) }
    var cniNumber by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(defaultEmail) }
    var location by remember { mutableStateOf("Yaoundé") }
    var locationExpanded by remember { mutableStateOf(false) }

    var cniFrontUri by remember { mutableStateOf<Uri?>(null) }
    var cniBackUri by remember { mutableStateOf<Uri?>(null) }
    var selfieUri by remember { mutableStateOf<Uri?>(null) }
    var selfieBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }

    val frontPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cniFrontUri = uri
    }
    val backPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cniBackUri = uri
    }
    val selfieGalleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selfieUri = uri
            selfieBitmap = null
        }
    }
    val selfieCameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            selfieBitmap = bmp
            selfieUri = null
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            selfieCameraLauncher.launch(null)
        } else {
            validationError = "Camera permission denied. You can also choose a selfie from your Photo Picker."
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (viewModel.isDemoMode) {
                OutlinedButton(
                    onClick = {
                        name = "Marc Eyenga"
                        cniNumber = "CM-DLA-98451203"
                        phone = "+237 677 12 34 56"
                        email = "marc.eyenga@douala-client.cm"
                        location = "Douala"
                        viewModel.runDemoSampleAiVerification("Marc Eyenga", "CM-DLA-98451203")
                    },
                    modifier = Modifier.fillMaxWidth().testTag("demo_autofill_kyc_btn")
                ) {
                    Icon(Icons.Default.Verified, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.fillDemoKycSample)
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.fullName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("client_name_input")
            )
            OutlinedTextField(
                value = cniNumber,
                onValueChange = { cniNumber = it },
                label = { Text(strings.cniNumber) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("client_cni_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(strings.phoneNumber) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("client_phone_input")
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(strings.emailAddress) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("client_email_input")
            )

            ExposedDropdownMenuBox(
                expanded = locationExpanded,
                onExpandedChange = { locationExpanded = !locationExpanded }
            ) {
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(strings.locationCity) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = locationExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = locationExpanded,
                    onDismissRequest = { locationExpanded = false }
                ) {
                    AppConstants.CAMEROON_CITIES.forEach { city ->
                        DropdownMenuItem(
                            text = { Text(city) },
                            onClick = {
                                location = city
                                locationExpanded = false
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        frontPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).testTag("pick_cni_front_btn")
                ) {
                    Icon(
                        if (cniFrontUri != null) Icons.Default.CheckCircle else Icons.Default.Badge,
                        null,
                        tint = if (cniFrontUri != null) StatusSuccess else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.pickCniFront, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        backPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).testTag("pick_cni_back_btn")
                ) {
                    Icon(
                        if (cniBackUri != null) Icons.Default.CheckCircle else Icons.Default.Badge,
                        null,
                        tint = if (cniBackUri != null) StatusSuccess else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(strings.pickCniBack, maxLines = 1)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                        if (granted) selfieCameraLauncher.launch(null)
                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                    modifier = Modifier.weight(1f).testTag("capture_selfie_btn")
                ) {
                    Icon(Icons.Default.CameraAlt, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.captureSelfie, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        selfieGalleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).testTag("pick_selfie_gallery_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.pickSelfieGallery, maxLines = 1)
                }
            }

            if (selfieBitmap != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        bitmap = selfieBitmap!!.asImageBitmap(),
                        contentDescription = "Captured Selfie",
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Text("Live Selfie Ready", color = StatusSuccess, style = MaterialTheme.typography.labelLarge)
                }
            } else if (selfieUri != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Face, null, tint = StatusSuccess)
                    Text("Selfie Photo Selected", color = StatusSuccess, style = MaterialTheme.typography.labelLarge)
                }
            }

            if (validationError != null) {
                Text(validationError!!, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    validationError = null
                    when {
                        name.trim().length < 2 || SecurityValidator.hasSuspiciousInjection(name) ->
                            validationError = "Enter a valid full name."
                        !SecurityValidator.isValidCni(cniNumber) ->
                            validationError = "Enter a valid CNI number (6-25 alphanumeric characters)."
                        !SecurityValidator.isValidPhone(phone) ->
                            validationError = "Enter a valid Cameroon phone number."
                        !SecurityValidator.isValidEmail(email) ->
                            validationError = "Enter a valid email address."
                        cniFrontUri == null || cniBackUri == null ->
                            validationError = "Please upload both CNI Front and CNI Back photos."
                        selfieBitmap == null && selfieUri == null ->
                            validationError = "Please capture or select a live selfie."
                        else -> viewModel.verifyClientKycWithAi(
                            context = context,
                            claimedName = name.trim(),
                            cniNumber = cniNumber.trim(),
                            frontUri = cniFrontUri!!,
                            backUri = cniBackUri!!,
                            selfieUri = selfieUri,
                            selfieBitmapDirect = selfieBitmap
                        )
                    }
                },
                enabled = aiKycState !is AiKycUiState.Loading && !isBusy,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_ai_kyc_btn")
            ) {
                if (aiKycState is AiKycUiState.Loading) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.aiVerifyingTitle)
                } else {
                    Text(strings.runAiVerification)
                }
            }

            when (aiKycState) {
                is AiKycUiState.Verified -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusSuccess.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusSuccess)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Verified, null, tint = StatusSuccess)
                                Text(
                                    "${strings.aiMatchPassed} (${aiKycState.result.confidenceScore}%)",
                                    color = StatusSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                if (language == AppLanguage.FR) aiKycState.result.summaryFr else aiKycState.result.summaryEn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = { showPaymentDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                                modifier = Modifier.fillMaxWidth().testTag("client_pay_5000_btn")
                            ) {
                                Text(strings.pay5000Title, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                is AiKycUiState.Rejected -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusDanger.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusDanger)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.ErrorOutline, null, tint = StatusDanger)
                                Text(
                                    "${strings.aiMatchFailed} (${aiKycState.result.confidenceScore}%)",
                                    color = StatusDanger,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                if (language == AppLanguage.FR) aiKycState.result.summaryFr else aiKycState.result.summaryEn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                is AiKycUiState.Error -> {
                    Text(aiKycState.message, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
                }

                else -> Unit
            }
        }
    }

    if (showPaymentDialog && aiKycState is AiKycUiState.Verified) {
        PaymentCheckoutDialog(
            title = strings.pay5000Title,
            amountFcfa = AppConstants.CLIENT_FEE_FCFA,
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showPaymentDialog = false },
            onConfirmPayment = { method, masked ->
                viewModel.completeClientRegistrationPayment(
                    name = name.trim(),
                    cniNumber = cniNumber.trim(),
                    phone = phone.trim(),
                    email = email.trim(),
                    location = location.trim(),
                    verifiedKyc = aiKycState,
                    paymentMethod = method,
                    maskedAccount = masked
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompanyRegistryRegistrationForm(
    viewModel: MainViewModel,
    language: AppLanguage,
    defaultEmail: String,
    registryState: RegistryCheckState,
    isBusy: Boolean
) {
    val strings = remember(language) { stringsFor(language) }

    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AppConstants.SERVICE_CATEGORIES.first()) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var rccm by remember { mutableStateOf("") }
    var poBox by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("Douala") }
    var email by remember { mutableStateOf(defaultEmail) }
    var taxpayerNumber by remember { mutableStateOf("") }
    var representative by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+237 6") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showReferenceDialog by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(
                onClick = { showReferenceDialog = true },
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.Info, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.sampleRegistryHint)
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.companyName) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("company_name_input")
            )

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = !categoryExpanded }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.serviceCategory) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                        .testTag("company_category_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    AppConstants.SERVICE_CATEGORIES.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = rccm,
                onValueChange = { rccm = it },
                label = { Text("${strings.rccmNumber} (e.g. RC/DLA/2021/B/1045)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("company_rccm_input")
            )
            OutlinedTextField(
                value = poBox,
                onValueChange = { poBox = it },
                label = { Text(strings.poBox) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("company_pobox_input")
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(strings.locationCity) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("company_location_input")
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(strings.emailAddress) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("company_email_input")
            )
            OutlinedTextField(
                value = taxpayerNumber,
                onValueChange = { taxpayerNumber = it },
                label = { Text("${strings.taxpayerNumber} (NIU)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("company_niu_input")
            )
            OutlinedTextField(
                value = representative,
                onValueChange = { representative = it },
                label = { Text(strings.representative) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("company_rep_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(strings.phoneNumber) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (validationError != null) {
                Text(validationError!!, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    validationError = null
                    when {
                        name.isBlank() || SecurityValidator.hasSuspiciousInjection(name) ->
                            validationError = "Enter a valid company name."
                        !SecurityValidator.isValidRccm(rccm) ->
                            validationError = "Enter a valid RCCM number."
                        !SecurityValidator.isValidNiu(taxpayerNumber) ->
                            validationError = "Enter a valid Taxpayer Number (NIU)."
                        !SecurityValidator.isValidEmail(email) ->
                            validationError = "Enter a valid corporate email."
                        poBox.isBlank() || location.isBlank() || representative.isBlank() ->
                            validationError = "All Cameroon company registry attributes are required."
                        else -> viewModel.checkCompanyInCameroonRegistry(
                            name, category, rccm, poBox, location, email, taxpayerNumber, representative
                        )
                    }
                },
                enabled = registryState !is RegistryCheckState.Checking && !isBusy,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_cameroon_registry_btn")
            ) {
                if (registryState is RegistryCheckState.Checking) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text(strings.verifyCameroonRegistry)
                }
            }

            when (registryState) {
                is RegistryCheckState.Matched -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusSuccess.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusSuccess)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.CheckCircle, null, tint = StatusSuccess)
                                Text(strings.registryMatchFound, color = StatusSuccess, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { showPaymentDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                                modifier = Modifier.fillMaxWidth().testTag("company_pay_10000_btn")
                            ) {
                                Text(strings.pay10000Title, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                RegistryCheckState.NotMatched -> {
                    Text(strings.registryNoMatch, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
                }
                is RegistryCheckState.Error -> {
                    Text(registryState.message, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
                }
                else -> Unit
            }
        }
    }

    if (showPaymentDialog && registryState is RegistryCheckState.Matched) {
        PaymentCheckoutDialog(
            title = strings.pay10000Title,
            amountFcfa = AppConstants.COMPANY_FEE_FCFA,
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showPaymentDialog = false },
            onConfirmPayment = { method, masked ->
                viewModel.completeCompanyRegistrationPayment(
                    matchedCompany = registryState.company,
                    phone = phone.trim(),
                    paymentMethod = method,
                    maskedAccount = masked
                )
            }
        )
    }

    if (showReferenceDialog) {
        AlertDialog(
            onDismissRequest = { showReferenceDialog = false },
            title = { Text("Cameroon Registered Companies") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Tap any company below to autofill its official RCCM/NIU attributes for verification:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    SeedCameroonRegistry.defaultCompanies.forEach { co ->
                        Card(
                            onClick = {
                                name = co.name
                                category = co.category
                                rccm = co.rccmNumber
                                poBox = co.poBox
                                location = co.location
                                email = co.email
                                taxpayerNumber = co.taxpayerNumber
                                representative = co.representative
                                showReferenceDialog = false
                            },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(co.name, fontWeight = FontWeight.Bold)
                                Text("${co.category} • ${co.rccmNumber}", style = MaterialTheme.typography.labelMedium)
                                Text("NIU: ${co.taxpayerNumber} • Rep: ${co.representative}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReferenceDialog = false }) { Text("Close") }
            }
        )
    }
}
