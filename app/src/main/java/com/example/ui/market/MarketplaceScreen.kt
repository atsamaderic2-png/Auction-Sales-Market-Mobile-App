package com.example.ui.market

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.core.QrAndPrintUtils
import com.example.core.SecurityValidator
import com.example.core.stringsFor
import com.example.data.model.AppConstants
import com.example.data.model.AuctionBid
import com.example.data.model.ServiceContract
import com.example.data.model.UserProfile
import com.example.ui.components.AuctionCountdownTimer
import com.example.ui.components.CountdownStyle
import com.example.ui.components.CreatorFooter
import com.example.ui.components.DoualaNetworkImage
import com.example.ui.components.LegalContractQrDialog
import com.example.ui.components.PaymentCheckoutDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun MarketplaceScreen(
    viewModel: MainViewModel,
    profile: UserProfile,
    language: AppLanguage,
    onOpenChat: (String) -> Unit
) {
    val strings = remember(language) { stringsFor(language) }
    val openMarketState by viewModel.openMarketState.collectAsStateWithLifecycle()
    val createdContractsState by viewModel.myCreatedContractsState.collectAsStateWithLifecycle()
    val wonContractsState by viewModel.myWonContractsState.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val selectedContractState by viewModel.selectedContractState.collectAsStateWithLifecycle()
    val selectedBidsState by viewModel.selectedContractBidsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.busy.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var qrContractToView by remember { mutableStateOf<ServiceContract?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val demoPipelineContracts = remember(createdContractsState, wonContractsState, viewModel.isDemoMode) {
        if (!viewModel.isDemoMode) emptyList()
        else {
            val combined = (createdContractsState as? UiState.Success)?.data.orEmpty() +
                (wonContractsState as? UiState.Success)?.data.orEmpty()
            combined.distinctBy { it.id }.filter { it.status == "AWAITING_PAYMENT" || it.status == "PAID_LEGALIZED" }
        }
    }

    // In Live mode for Company accounts, default market filter to their service category; in Demo keep all visible
    LaunchedEffect(profile.accountType, profile.companyCategory, viewModel.isDemoMode) {
        if (!viewModel.isDemoMode && profile.accountType == "COMPANY" && !profile.companyCategory.isNullOrBlank() && categoryFilter == null) {
            viewModel.setCategoryFilter(profile.companyCategory)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = GoldPrimary,
                contentColor = EmeraldDeep,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(strings.createContract, fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("create_contract_fab")
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep)
                ) {
                    Box {
                        DoualaNetworkImage(
                            imageUrl = AppConstants.DOUALA_BONANJO_PLAZA_URL,
                            contentDescription = "Rond-Point Bonanjo, Douala, Cameroon",
                            alpha = 0.42f,
                            modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(18.dp))
                        )
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (profile.accountType == "COMPANY") {
                                    "${profile.companyCategory ?: "All"} Market • Douala"
                                } else {
                                    if (language == AppLanguage.FR) "Marché des Contrats • Douala" else "Douala Live Contract Market"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = GoldBright
                            )
                            Text(
                                text = "${profile.name} • ${profile.accountType} (${profile.location})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Text(
                                text = strings.initialPriceNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldBright
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { viewModel.setCategoryFilter(null) },
                            label = { Text(if (language == AppLanguage.FR) "Toutes catégories" else "All Categories") }
                        )
                    }
                    items(AppConstants.SERVICE_CATEGORIES) { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { viewModel.setCategoryFilter(cat) },
                            label = { Text(cat) }
                        )
                    }
                }
            }

            when (val state = openMarketState) {
                UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(state.message, color = StatusDanger, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is UiState.Success -> {
                    if (state.data.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Storefront, null, modifier = Modifier.size(40.dp), tint = GoldPrimary)
                                    Text(
                                        text = if (language == AppLanguage.FR) {
                                            "Aucun contrat ouvert dans cette catégorie pour le moment."
                                        } else {
                                            "No open contract auctions in this category yet. Tap '+' to post one!"
                                        },
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                    } else {
                        items(state.data, key = { it.id }) { contract ->
                            ContractAuctionCard(
                                contract = contract,
                                strings = strings,
                                language = language,
                                onClick = { viewModel.selectContract(contract.id) }
                            )
                        }
                    }
                }
            }

            if (demoPipelineContracts.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (language == AppLanguage.FR) "Démo : Contrats Adjugés, Forfaits & QR Légalisés" else "Demo Showcase: Won, Auto-Cascade & QR Legalized Contracts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(demoPipelineContracts, key = { "demo_${it.id}" }) { contract ->
                    ContractAuctionCard(
                        contract = contract,
                        strings = strings,
                        language = language,
                        onClick = { viewModel.selectContract(contract.id) }
                    )
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                CreatorFooter(strings = strings)
            }
        }
    }

    if (showCreateDialog) {
        CreateContractDialog(
            strings = strings,
            language = language,
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onPublish = { title, desc, cat, duration, payPackage, deadlineMillis ->
                viewModel.createContract(
                    profile = profile,
                    title = title,
                    description = desc,
                    category = cat,
                    durationText = duration,
                    clientPayPackageFcfa = payPackage,
                    auctionDeadlineMillis = deadlineMillis
                ) {
                    showCreateDialog = false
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
            nowMillis = nowMillis,
            isBusy = isBusy,
            onDismiss = { viewModel.selectContract(null) },
            onPlaceBid = { amount -> viewModel.placeBid(activeContract, profile, amount) },
            onConclude = { viewModel.concludeAuction(activeContract) },
            onPayContract = { method, masked ->
                viewModel.payAndLegalizeContract(activeContract, profile, method, masked) {
                    viewModel.selectContract(null)
                    onOpenChat(activeContract.id)
                }
            },
            onCascade = { viewModel.triggerNonPaymentCascade(activeContract) },
            onOpenQr = { qrContractToView = activeContract },
            onOpenChat = {
                viewModel.selectContract(null)
                onOpenChat(activeContract.id)
            }
        )
    }

    if (qrContractToView != null) {
        LegalContractQrDialog(
            contract = qrContractToView!!,
            strings = strings,
            lang = language,
            onDismiss = { qrContractToView = null }
        )
    }
}

@Composable
fun ContractAuctionCard(
    contract: ServiceContract,
    strings: AppStrings,
    language: AppLanguage = AppLanguage.EN,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth().testTag("contract_card_${contract.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DoualaNetworkImage(
                imageUrl = AppConstants.doualaPhotoForCategory(contract.category),
                contentDescription = contract.title,
                caption = contract.clientLocation.ifBlank { "Douala, Cameroun" },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(12.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = contract.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                StatusPill(contract.status)
            }

            Text(contract.title, style = MaterialTheme.typography.titleLarge)
            Text(
                text = contract.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(strings.currentBidLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = QrAndPrintUtils.formatFcfa(contract.currentPriceFcfa),
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(strings.payPackageLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = QrAndPrintUtils.formatFcfa(contract.clientPayPackageFcfa),
                        style = MaterialTheme.typography.titleMedium,
                        color = StatusSuccess,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuctionCountdownTimer(
                    deadlineMillis = contract.auctionDeadlineMillis,
                    isAuctionOpen = contract.status == "OPEN",
                    language = language,
                    style = CountdownStyle.COMPACT,
                    testTag = "card_countdown_${contract.id}"
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Gavel, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("${contract.bidCount} bids • ${contract.durationText}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateContractDialog(
    strings: AppStrings,
    language: AppLanguage,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPublish: (title: String, desc: String, cat: String, duration: String, payPackage: Long, deadlineMillis: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AppConstants.SERVICE_CATEGORIES.first()) }
    var catExpanded by remember { mutableStateOf(false) }
    var duration by remember { mutableStateOf("30 Days") }
    var payPackageStr by remember { mutableStateOf("500000") }
    var durationHoursChoice by remember { mutableLongStateOf(24L) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text(strings.createContract, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        strings.initialPriceNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.contractTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_contract_title_input")
                )

                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.serviceCategory) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        AppConstants.SERVICE_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = { category = cat; catExpanded = false }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(strings.contractScopeLabel) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("new_contract_desc_input")
                )

                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it },
                    label = { Text(strings.contractDurationLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = payPackageStr,
                    onValueChange = { payPackageStr = it.filter(Char::isDigit) },
                    label = { Text(strings.clientPayPackageLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_contract_package_input")
                )

                Text(strings.auctionDeadlineLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1L to "1h", 6L to "6h", 24L to "24h", 72L to "3d").forEach { (hrs, lbl) ->
                        FilterChip(
                            selected = durationHoursChoice == hrs,
                            onClick = { durationHoursChoice = hrs },
                            label = { Text(lbl) }
                        )
                    }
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
                    val pkg = payPackageStr.toLongOrNull() ?: 0L
                    when {
                        title.trim().length < 3 || SecurityValidator.hasSuspiciousInjection(title) ->
                            errorMsg = "Enter a valid contract title (min 3 chars)."
                        description.trim().length < 10 || SecurityValidator.hasSuspiciousInjection(description) ->
                            errorMsg = "Provide a detailed service scope (min 10 chars)."
                        duration.trim().length < 2 ->
                            errorMsg = "Specify the contract duration."
                        pkg < 10_000L ->
                            errorMsg = "Client reserved pay package must be at least 10,000 FCFA."
                        else -> {
                            val deadline = System.currentTimeMillis() + durationHoursChoice * 3_600_000L
                            onPublish(title.trim(), description.trim(), category, duration.trim(), pkg, deadline)
                        }
                    }
                },
                modifier = Modifier.testTag("publish_contract_btn")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(strings.publishContract)
            }
        },
        dismissButton = {
            TextButton(enabled = !isBusy, onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ContractAuctionDetailDialog(
    contract: ServiceContract,
    bids: List<AuctionBid>,
    profile: UserProfile,
    strings: AppStrings,
    language: AppLanguage,
    nowMillis: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPlaceBid: (Long) -> Unit,
    onConclude: () -> Unit,
    onPayContract: (method: String, masked: String) -> Unit,
    onCascade: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenChat: () -> Unit
) {
    val minNextBid = if (contract.bidCount == 0L) 10_000L else contract.currentPriceFcfa + 5_000L
    var bidInput by remember(contract.currentPriceFcfa) { mutableStateOf(minNextBid.toString()) }
    var showPayDialog by remember { mutableStateOf(false) }

    val canCompanyBid = profile.accountType == "COMPANY" &&
        profile.verificationStatus == "VERIFIED" &&
        profile.companyCategory == contract.category &&
        contract.status == "OPEN" &&
        nowMillis <= contract.auctionDeadlineMillis &&
        profile.userId != contract.clientUid

    val isOwnerOrWinner = profile.userId == contract.clientUid || profile.userId == contract.highestBidderUid
    val isWinningCompany = profile.userId == contract.highestBidderUid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(contract.title, style = MaterialTheme.typography.titleLarge)
                StatusPill(contract.status)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(contract.description, style = MaterialTheme.typography.bodyMedium)
                Text("Client: ${contract.clientName} (${contract.clientLocation})", style = MaterialTheme.typography.labelMedium)
                Text("Duration: ${contract.durationText}", style = MaterialTheme.typography.labelMedium)

                AuctionCountdownTimer(
                    deadlineMillis = contract.auctionDeadlineMillis,
                    isAuctionOpen = contract.status == "OPEN",
                    language = language,
                    style = CountdownStyle.DETAILED,
                    testTag = "detail_countdown_${contract.id}"
                )

                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${strings.currentBidLabel}: ${QrAndPrintUtils.formatFcfa(contract.currentPriceFcfa)}", fontWeight = FontWeight.Bold, color = GoldPrimary)
                        Text("${strings.payPackageLabel}: ${QrAndPrintUtils.formatFcfa(contract.clientPayPackageFcfa)}", fontWeight = FontWeight.Bold, color = StatusSuccess)
                        if (!contract.highestBidderName.isNullOrBlank()) {
                            Text("Highest Bidder: ${contract.highestBidderName} (${contract.highestBidderRccm ?: ""})", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (canCompanyBid) {
                    OutlinedTextField(
                        value = bidInput,
                        onValueChange = { bidInput = it.filter(Char::isDigit) },
                        label = { Text(strings.bidAmountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("bid_amount_input")
                    )
                    Button(
                        enabled = !isBusy,
                        onClick = {
                            val amt = bidInput.toLongOrNull() ?: minNextBid
                            onPlaceBid(amt)
                        },
                        modifier = Modifier.fillMaxWidth().testTag("place_bid_btn")
                    ) {
                        Icon(Icons.Default.TrendingUp, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.placeBid)
                    }
                } else if (profile.accountType == "COMPANY" && profile.companyCategory != contract.category) {
                    Text(
                        "Only companies in '${contract.category}' may bid in this market.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusWarning
                    )
                }

                if (contract.status == "OPEN" && contract.bidCount > 0 && isOwnerOrWinner) {
                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = onConclude,
                        modifier = Modifier.fillMaxWidth().testTag("conclude_auction_btn")
                    ) {
                        Icon(Icons.Default.HourglassTop, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.finalizeAuction)
                    }
                }

                if (contract.status == "AWAITING_PAYMENT") {
                    if (isWinningCompany) {
                        Button(
                            enabled = !isBusy,
                            onClick = { showPayDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDeep),
                            modifier = Modifier.fillMaxWidth().testTag("pay_won_contract_btn")
                        ) {
                            Icon(Icons.Default.AttachMoney, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${strings.payWonContract} (${QrAndPrintUtils.formatFcfa(contract.currentPriceFcfa)})")
                        }
                    }
                    if (isOwnerOrWinner) {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = onCascade,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusWarning),
                            modifier = Modifier.fillMaxWidth().testTag("cascade_non_payment_btn")
                        ) {
                            Icon(Icons.Default.WarningAmber, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.simulateNonPaymentCascade)
                        }
                    }
                }

                if (contract.status == "PAID_LEGALIZED") {
                    Button(
                        onClick = onOpenQr,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().testTag("view_legal_qr_btn")
                    ) {
                        Icon(Icons.Default.QrCode2, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.viewLegalContract)
                    }
                    if (isOwnerOrWinner) {
                        OutlinedButton(
                            onClick = onOpenChat,
                            modifier = Modifier.fillMaxWidth().testTag("open_contract_chat_btn")
                        ) {
                            Text(strings.openChat)
                        }
                    }
                }

                if (bids.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Live Bid Leaderboard (${bids.size})", style = MaterialTheme.typography.titleMedium)
                    bids.take(6).forEachIndexed { idx, bid ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("#${idx + 1} ${bid.bidderName}", style = MaterialTheme.typography.bodyMedium)
                            Text(QrAndPrintUtils.formatFcfa(bid.amountFcfa), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )

    if (showPayDialog) {
        PaymentCheckoutDialog(
            title = strings.payWonContract,
            amountFcfa = contract.currentPriceFcfa,
            strings = strings,
            isBusy = isBusy,
            onDismiss = { showPayDialog = false },
            onConfirmPayment = { method, masked ->
                showPayDialog = false
                onPayContract(method, masked)
            }
        )
    }
}
