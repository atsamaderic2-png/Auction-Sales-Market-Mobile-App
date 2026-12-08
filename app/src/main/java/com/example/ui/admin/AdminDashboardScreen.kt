package com.example.ui.admin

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.QrAndPrintUtils
import com.example.core.stringsFor
import com.example.data.model.AppConstants
import com.example.data.model.CameroonCompanyRegistry
import com.example.data.model.PaymentTransaction
import com.example.data.model.UserProfile
import com.example.ui.components.CreatorFooter
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.UiState

private enum class AdminTab(val label: String) {
    USERS("Users"),
    REQUESTS("Edit Requests"),
    REGISTRY("CM Registry"),
    CONTRACTS("Contracts"),
    TRANSACTIONS("Transactions"),
    CHATS("Chats & Msgs"),
    ALERTS("Notifications")
}

@Composable
fun AdminDashboardScreen(
    adminViewModel: AdminViewModel,
    language: AppLanguage
) {
    val strings = remember(language) { stringsFor(language) }
    var currentTab by remember { mutableStateOf(AdminTab.REQUESTS) }

    val usersState by adminViewModel.allUsersState.collectAsStateWithLifecycle()
    val registryState by adminViewModel.allRegistryState.collectAsStateWithLifecycle()
    val contractsState by adminViewModel.allContractsState.collectAsStateWithLifecycle()
    val txState by adminViewModel.allTransactionsState.collectAsStateWithLifecycle()
    val chatsState by adminViewModel.allChatsState.collectAsStateWithLifecycle()
    val inspectedMsgsState by adminViewModel.inspectedMessagesState.collectAsStateWithLifecycle()
    val reqsState by adminViewModel.allChangeRequestsState.collectAsStateWithLifecycle()
    val notifsState by adminViewModel.allNotificationsState.collectAsStateWithLifecycle()

    var showAddRegistryDialog by remember { mutableStateOf(false) }
    var showAddUserDialog by remember { mutableStateOf(false) }
    var showAddTxDialog by remember { mutableStateOf(false) }
    var inspectedChatId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AdminPanelSettings, null, tint = GoldPrimary, modifier = Modifier.size(28.dp))
                Text(strings.adminPanelTitle, style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminTab.entries) { tab ->
                    FilterChip(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        when (currentTab) {
            AdminTab.USERS -> {
                item {
                    Button(onClick = { showAddUserDialog = true }) {
                        Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add / Update User Record")
                    }
                }
                val users = (usersState as? UiState.Success)?.data.orEmpty()
                items(users, key = { it.id }) { user ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${user.name} (${user.accountType})", fontWeight = FontWeight.Bold)
                                StatusPill(user.verificationStatus)
                            }
                            Text("UID: ${user.userId}", style = MaterialTheme.typography.labelSmall)
                            Text("${user.email} • ${user.phone} • ${user.location}", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        adminViewModel.upsertUser(user.copy(verificationStatus = "VERIFIED", registrationFeePaid = true))
                                    }
                                ) { Text("Verify") }
                                OutlinedButton(
                                    onClick = {
                                        adminViewModel.upsertUser(user.copy(verificationStatus = "REJECTED"))
                                    }
                                ) { Text("Reject") }
                                IconButton(onClick = { adminViewModel.deleteUser(user.userId.ifBlank { user.id }) }) {
                                    Icon(Icons.Default.Delete, "Delete", tint = StatusDanger)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.REQUESTS -> {
                val reqs = (reqsState as? UiState.Success)?.data.orEmpty()
                if (reqs.isEmpty()) {
                    item { Text("No profile modification requests.", style = MaterialTheme.typography.bodyMedium) }
                } else {
                    items(reqs, key = { it.id }) { req ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${req.currentName} -> ${req.requestedName}", fontWeight = FontWeight.Bold)
                                    StatusPill(req.status)
                                }
                                Text("Phone: ${req.requestedPhone} • Loc: ${req.requestedLocation}", style = MaterialTheme.typography.bodyMedium)
                                Text("Email: ${req.requestedEmail}", style = MaterialTheme.typography.bodyMedium)
                                Text("Reason: ${req.reason}", style = MaterialTheme.typography.labelMedium)
                                if (req.status == "PENDING") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { adminViewModel.resolveChangeRequest(req, true, "Validated by Admin") },
                                            modifier = Modifier.testTag("approve_req_${req.id}")
                                        ) {
                                            Icon(Icons.Default.Check, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Approve")
                                        }
                                        OutlinedButton(
                                            onClick = { adminViewModel.resolveChangeRequest(req, false, "Declined by Admin") }
                                        ) {
                                            Icon(Icons.Default.Close, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Decline")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.REGISTRY -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { adminViewModel.seedRegistry() },
                            modifier = Modifier.testTag("admin_seed_registry_btn")
                        ) {
                            Text("Seed Cameroon DB")
                        }
                        OutlinedButton(onClick = { showAddRegistryDialog = true }) {
                            Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Company")
                        }
                    }
                }
                val companies = (registryState as? UiState.Success)?.data.orEmpty()
                items(companies, key = { it.id }) { co ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(co.name, fontWeight = FontWeight.Bold)
                                Text("${co.category} • ${co.rccmNumber}", style = MaterialTheme.typography.labelMedium)
                                Text("NIU: ${co.taxpayerNumber} • Rep: ${co.representative}", style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { adminViewModel.deleteRegistryCompany(co.id) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = StatusDanger)
                            }
                        }
                    }
                }
            }

            AdminTab.CONTRACTS -> {
                val contracts = (contractsState as? UiState.Success)?.data.orEmpty()
                items(contracts, key = { it.id }) { ctr ->
                    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ctr.title, fontWeight = FontWeight.Bold)
                                StatusPill(ctr.status)
                            }
                            Text("Client: ${ctr.clientName} • Bid: ${QrAndPrintUtils.formatFcfa(ctr.currentPriceFcfa)}", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { adminViewModel.updateContractStatus(ctr.id, "OPEN") }) { Text("Reopen") }
                                OutlinedButton(onClick = { adminViewModel.updateContractStatus(ctr.id, "CANCELLED") }) { Text("Cancel") }
                                IconButton(onClick = { adminViewModel.deleteContract(ctr.id) }) {
                                    Icon(Icons.Default.Delete, "Delete", tint = StatusDanger)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.TRANSACTIONS -> {
                item {
                    Button(onClick = { showAddTxDialog = true }) {
                        Icon(Icons.Default.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Record Manual Transaction")
                    }
                }
                val txs = (txState as? UiState.Success)?.data.orEmpty()
                items(txs, key = { it.id }) { tx ->
                    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${tx.userName} • ${tx.purpose}", fontWeight = FontWeight.Bold)
                                Text("${QrAndPrintUtils.formatFcfa(tx.amountFcfa)} via ${tx.paymentMethod} (${tx.referenceCode})", style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(onClick = { adminViewModel.deleteTransaction(tx.id) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = StatusDanger)
                            }
                        }
                    }
                }
            }

            AdminTab.CHATS -> {
                val chats = (chatsState as? UiState.Success)?.data.orEmpty()
                items(chats, key = { it.contractId }) { chat ->
                    Card(
                        onClick = {
                            inspectedChatId = chat.contractId
                            adminViewModel.inspectChat(chat.contractId)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(chat.contractTitle, fontWeight = FontWeight.Bold)
                            Text("${chat.clientName} <-> ${chat.companyName}", style = MaterialTheme.typography.labelMedium)
                            Text("Last: ${chat.lastMessage}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (inspectedChatId != null) {
                    val msgs = (inspectedMsgsState as? UiState.Success)?.data.orEmpty()
                    item {
                        Text("Messages in $inspectedChatId (${msgs.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(msgs, key = { it.id }) { msg ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${msg.senderName} (${msg.messageType})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    Text(msg.text.take(200), style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = { adminViewModel.deleteMessage(inspectedChatId!!, msg.id) }) {
                                    Icon(Icons.Default.Delete, "Delete", tint = StatusDanger)
                                }
                            }
                        }
                    }
                }
            }

            AdminTab.ALERTS -> {
                item {
                    AdminBroadcastCard(
                        sendLabel = strings.sendBroadcast,
                        onSend = { targetUid, title, body ->
                            adminViewModel.sendNotification(targetUid, title, body)
                        }
                    )
                }
                val notifs = (notifsState as? UiState.Success)?.data.orEmpty()
                items(notifs, key = { it.id }) { notif ->
                    Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${notif.title} -> ${notif.targetUid}", fontWeight = FontWeight.Bold)
                                Text(notif.body, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { adminViewModel.deleteNotification(notif.id) }) {
                                Icon(Icons.Default.Delete, "Delete", tint = StatusDanger)
                            }
                        }
                    }
                }
            }
        }

        item { CreatorFooter(strings = strings) }
    }

    if (showAddRegistryDialog) {
        AddRegistryCompanyDialog(
            onDismiss = { showAddRegistryDialog = false },
            onSave = { co ->
                adminViewModel.upsertRegistryCompany(co)
                showAddRegistryDialog = false
            }
        )
    }

    if (showAddUserDialog) {
        AddUserAdminDialog(
            onDismiss = { showAddUserDialog = false },
            onSave = { usr ->
                adminViewModel.upsertUser(usr)
                showAddUserDialog = false
            }
        )
    }

    if (showAddTxDialog) {
        AddTransactionAdminDialog(
            onDismiss = { showAddTxDialog = false },
            onSave = { tx ->
                adminViewModel.addTransaction(tx)
                showAddTxDialog = false
            }
        )
    }
}

@Composable
private fun AdminBroadcastCard(
    sendLabel: String,
    onSend: (targetUid: String, title: String, body: String) -> Unit
) {
    var targetUid by remember { mutableStateOf("ALL") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GoldPrimary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Campaign, null, tint = GoldPrimary)
                Text("Broadcast / Target Notification", style = MaterialTheme.typography.titleMedium)
            }
            OutlinedTextField(value = targetUid, onValueChange = { targetUid = it }, label = { Text("Target UID (or ALL)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Notification Title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_input"))
            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Notification Body") }, minLines = 2, modifier = Modifier.fillMaxWidth().testTag("admin_notif_body_input"))
            Button(
                onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onSend(targetUid.trim().ifBlank { "ALL" }, title.trim(), body.trim())
                        title = ""
                        body = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("admin_send_notif_btn")
            ) {
                Text(sendLabel)
            }
        }
    }
}

@Composable
private fun AddRegistryCompanyDialog(
    onDismiss: () -> Unit,
    onSave: (CameroonCompanyRegistry) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(AppConstants.SERVICE_CATEGORIES.first()) }
    var rccm by remember { mutableStateOf("RC/DLA/2026/B/") }
    var poBox by remember { mutableStateOf("BP ") }
    var location by remember { mutableStateOf("Douala") }
    var email by remember { mutableStateOf("") }
    var niu by remember { mutableStateOf("M") }
    var rep by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Cameroon Registry Company") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Company Name") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = rccm, onValueChange = { rccm = it }, label = { Text("RCCM") }, singleLine = true)
                OutlinedTextField(value = poBox, onValueChange = { poBox = it }, label = { Text("PO Box") }, singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(value = niu, onValueChange = { niu = it }, label = { Text("NIU") }, singleLine = true)
                OutlinedTextField(value = rep, onValueChange = { rep = it }, label = { Text("Representative") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank() && rccm.isNotBlank()) {
                    onSave(
                        CameroonCompanyRegistry(
                            name = name.trim(),
                            category = category.trim(),
                            rccmNumber = rccm.trim(),
                            poBox = poBox.trim(),
                            location = location.trim(),
                            email = email.trim(),
                            taxpayerNumber = niu.trim(),
                            representative = rep.trim(),
                            active = true
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddUserAdminDialog(
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    var uid by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+237 6") }
    var location by remember { mutableStateOf("Yaoundé") }
    var accountType by remember { mutableStateOf("CLIENT") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add / Update User") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = uid, onValueChange = { uid = it }, label = { Text("UID (leave blank for auto)") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = accountType == "CLIENT", onClick = { accountType = "CLIENT" }, label = { Text("CLIENT") })
                    FilterChip(selected = accountType == "COMPANY", onClick = { accountType = "COMPANY" }, label = { Text("COMPANY") })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank() && email.isNotBlank()) {
                    onSave(
                        UserProfile(
                            userId = uid.trim(),
                            accountType = accountType,
                            verificationStatus = "VERIFIED",
                            name = name.trim(),
                            email = email.trim(),
                            phone = phone.trim(),
                            location = location.trim(),
                            aiConfidenceScore = 100L,
                            aiVerificationSummary = "Admin Added",
                            registrationFeePaid = true
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddTransactionAdminDialog(
    onDismiss: () -> Unit,
    onSave: (PaymentTransaction) -> Unit
) {
    var userId by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("10000") }
    var method by remember { mutableStateOf("MTN_MOMO") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Transaction Record") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(value = userId, onValueChange = { userId = it }, label = { Text("User UID") }, singleLine = true)
                OutlinedTextField(value = userName, onValueChange = { userName = it }, label = { Text("User Name") }, singleLine = true)
                OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Amount (FCFA)") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("MTN_MOMO", "ORANGE_MONEY", "CARD").forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amount.toLongOrNull() ?: 10_000L
                if (userId.isNotBlank() && userName.isNotBlank()) {
                    onSave(
                        PaymentTransaction(
                            userId = userId.trim(),
                            userName = userName.trim(),
                            purpose = "CONTRACT_PURCHASE",
                            amountFcfa = amt,
                            paymentMethod = method,
                            maskedAccount = "ADMIN-ENTRY",
                            referenceCode = "ADM-${System.currentTimeMillis().toString().takeLast(6)}",
                            status = "SUCCESS"
                        )
                    )
                }
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
