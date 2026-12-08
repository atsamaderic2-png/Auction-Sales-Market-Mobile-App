package com.example.ui.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.QrAndPrintUtils
import com.example.core.SecurityValidator
import com.example.core.stringsFor
import com.example.data.model.ServiceContract
import com.example.data.model.UserProfile
import com.example.ui.auth.signOutUser
import com.example.ui.components.CreatorFooter
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.LegalContractQrDialog
import com.example.ui.components.StatusPill
import com.example.ui.market.ContractAuctionCard
import com.example.ui.market.ContractAuctionDetailDialog
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun MyAccountScreen(
    viewModel: MainViewModel,
    profile: UserProfile,
    language: AppLanguage,
    onOpenChat: (String) -> Unit,
    onOpenKycTour: (() -> Unit)? = null,
    onExitDemo: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = remember(language) { stringsFor(language) }

    val createdState by viewModel.myCreatedContractsState.collectAsStateWithLifecycle()
    val wonState by viewModel.myWonContractsState.collectAsStateWithLifecycle()
    val txState by viewModel.myTransactionsState.collectAsStateWithLifecycle()
    val requestsState by viewModel.myChangeRequestsState.collectAsStateWithLifecycle()
    val selectedContractState by viewModel.selectedContractState.collectAsStateWithLifecycle()
    val selectedBidsState by viewModel.selectedContractBidsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    var showEditDialog by remember { mutableStateOf(false) }
    var qrContract by remember { mutableStateOf<ServiceContract?>(null) }

    val createdList = (createdState as? UiState.Success)?.data.orEmpty()
    val wonList = (wonState as? UiState.Success)?.data.orEmpty()
    val txList = (txState as? UiState.Success)?.data.orEmpty()
    val requestsList = (requestsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldDeep)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.VerifiedUser, null, tint = GoldBright)
                            Text(profile.name, style = MaterialTheme.typography.titleLarge, color = GoldBright)
                        }
                        LanguageToggleChip(language = language, onToggle = viewModel::toggleLanguage)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(profile.accountType)
                        StatusPill(profile.verificationStatus)
                    }
                    Text("${profile.email} • ${profile.phone}", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Text("Location: ${profile.location}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
                    if (profile.accountType == "CLIENT") {
                        Text("CNI: ${profile.cniNumber ?: "N/A"} • AI Match: ${profile.aiConfidenceScore}%", style = MaterialTheme.typography.labelMedium, color = GoldBright)
                    } else {
                        Text("Category: ${profile.companyCategory ?: "N/A"}", style = MaterialTheme.typography.labelMedium, color = GoldBright)
                        Text("RCCM: ${profile.rccmNumber ?: "N/A"} • NIU: ${profile.taxpayerNumber ?: "N/A"}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Text("Rep: ${profile.representativeName ?: "N/A"} • ${profile.poBox ?: ""}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            border = BorderStroke(1.dp, GoldBright),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                            modifier = Modifier.weight(1f).testTag("request_profile_edit_btn")
                        ) {
                            Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.requestProfileEdit, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                if (onExitDemo != null) onExitDemo()
                                else signOutUser(credentialManager, scope)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StatusDanger, contentColor = Color.White),
                            modifier = Modifier.testTag("sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (onExitDemo != null) strings.exitDemoToAuth else strings.signOut)
                        }
                    }

                    if (onOpenKycTour != null) {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onOpenKycTour,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                            modifier = Modifier.fillMaxWidth().testTag("account_kyc_tour_btn")
                        ) {
                            Text(strings.previewKycFlow, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (requestsList.isNotEmpty()) {
            item {
                Text("Profile Modification Requests", style = MaterialTheme.typography.titleMedium)
            }
            items(requestsList, key = { it.id }) { req ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Requested: ${req.requestedName}", fontWeight = FontWeight.Bold)
                            StatusPill(req.status)
                        }
                        Text("Reason: ${req.reason}", style = MaterialTheme.typography.bodyMedium)
                        if (!req.adminNote.isNullOrBlank()) {
                            Text("Admin Note: ${req.adminNote}", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        item {
            Text("${strings.myCreatedContracts} (${createdList.size})", style = MaterialTheme.typography.titleLarge)
        }
        if (createdList.isEmpty()) {
            item {
                Text("No contracts created yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(createdList, key = { "created_${it.id}" }) { ctr ->
                ContractAuctionCard(
                    contract = ctr,
                    strings = strings,
                    language = language,
                    onClick = { viewModel.selectContract(ctr.id) }
                )
            }
        }

        if (profile.accountType == "COMPANY") {
            item {
                Text("${strings.myBoughtContracts} (${wonList.size})", style = MaterialTheme.typography.titleLarge)
            }
            if (wonList.isEmpty()) {
                item {
                    Text("No bought or won contracts yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(wonList, key = { "won_${it.id}" }) { ctr ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ContractAuctionCard(
                            contract = ctr,
                            strings = strings,
                            language = language,
                            onClick = { viewModel.selectContract(ctr.id) }
                        )
                        if (ctr.status == "PAID_LEGALIZED") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { qrContract = ctr },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.QrCode2, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.viewLegalContract)
                                }
                                Button(
                                    onClick = { onOpenChat(ctr.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.openChat)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("${strings.transactionHistory} (${txList.size})", style = MaterialTheme.typography.titleLarge)
        }
        items(txList, key = { it.id }) { tx ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.ReceiptLong, null, tint = GoldPrimary)
                        Column {
                            Text(tx.purpose.replace("_", " "), fontWeight = FontWeight.Bold)
                            Text("${tx.paymentMethod} • ${tx.maskedAccount}", style = MaterialTheme.typography.labelMedium)
                            Text("Ref: ${tx.referenceCode}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(QrAndPrintUtils.formatFcfa(tx.amountFcfa), fontWeight = FontWeight.Bold, color = StatusSuccess)
                        StatusPill(tx.status)
                    }
                }
            }
        }

        item { CreatorFooter(strings = strings) }
    }

    if (showEditDialog) {
        ProfileChangeRequestDialog(
            profile = profile,
            strings = stringsFor(language),
            isBusy = isBusy,
            onDismiss = { showEditDialog = false },
            onSubmit = { name, phone, loc, email, rep, reason ->
                viewModel.submitProfileChangeRequest(profile, name, phone, loc, email, rep, reason) {
                    showEditDialog = false
                }
            }
        )
    }

    val activeContract = (selectedContractState as? UiState.Success)?.data
    if (activeContract != null) {
        val bids = (selectedBidsState as? UiState.Success)?.data.orEmpty()
        ContractAuctionDetailDialog(
            contract = activeContract,
            bids = bids,
            profile = profile,
            strings = strings,
            language = language,
            nowMillis = System.currentTimeMillis(),
            isBusy = isBusy,
            onDismiss = { viewModel.selectContract(null) },
            onPlaceBid = { amt -> viewModel.placeBid(activeContract, profile, amt) },
            onConclude = { viewModel.concludeAuction(activeContract) },
            onPayContract = { method, masked ->
                viewModel.payAndLegalizeContract(activeContract, profile, method, masked) {
                    viewModel.selectContract(null)
                    onOpenChat(activeContract.id)
                }
            },
            onCascade = { viewModel.triggerNonPaymentCascade(activeContract) },
            onOpenQr = { qrContract = activeContract },
            onOpenChat = {
                viewModel.selectContract(null)
                onOpenChat(activeContract.id)
            }
        )
    }

    if (qrContract != null) {
        LegalContractQrDialog(
            contract = qrContract!!,
            strings = strings,
            lang = language,
            onDismiss = { qrContract = null }
        )
    }
}

@Composable
private fun ProfileChangeRequestDialog(
    profile: UserProfile,
    strings: com.example.core.AppStrings,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (name: String, phone: String, loc: String, email: String, rep: String?, reason: String) -> Unit
) {
    var name by remember { mutableStateOf(profile.name) }
    var phone by remember { mutableStateOf(profile.phone) }
    var loc by remember { mutableStateOf(profile.location) }
    var email by remember { mutableStateOf(profile.email) }
    var rep by remember { mutableStateOf(profile.representativeName.orEmpty()) }
    var reason by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.requestProfileEdit) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, null, Modifier.size(16.dp))
                        Text(strings.profileEditAdminNote, style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.fullName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.phoneNumber) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text(strings.locationCity) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(strings.emailAddress) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (profile.accountType == "COMPANY") {
                    OutlinedTextField(value = rep, onValueChange = { rep = it }, label = { Text(strings.representative) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason for change") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (err != null) Text(err!!, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy,
                onClick = {
                    when {
                        name.trim().length < 2 || SecurityValidator.hasSuspiciousInjection(name) -> err = "Invalid name"
                        !SecurityValidator.isValidPhone(phone) -> err = "Invalid phone"
                        !SecurityValidator.isValidEmail(email) -> err = "Invalid email"
                        reason.trim().length < 3 -> err = "Please state a reason for Admin review."
                        else -> onSubmit(name.trim(), phone.trim(), loc.trim(), email.trim(), rep.trim().ifBlank { null }, reason.trim())
                    }
                },
                modifier = Modifier.testTag("submit_profile_request_btn")
            ) {
                Text(strings.submitChangeRequest)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
