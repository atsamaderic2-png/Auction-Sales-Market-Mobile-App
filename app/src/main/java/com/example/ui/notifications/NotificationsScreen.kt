package com.example.ui.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppLanguage
import com.example.core.QrAndPrintUtils
import com.example.core.stringsFor
import com.example.data.model.UserProfile
import com.example.ui.components.CreatorFooter
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun NotificationsScreen(
    viewModel: MainViewModel,
    profile: UserProfile,
    language: AppLanguage,
    onSelectContract: (String) -> Unit
) {
    val strings = remember(language) { stringsFor(language) }
    val notifState by viewModel.myNotificationsState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.navAlerts, style = MaterialTheme.typography.headlineMedium)
        }

        when (val state = notifState) {
            UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                Text(state.message, color = StatusDanger)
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
                                Icon(Icons.Default.NotificationsNone, null, modifier = Modifier.size(40.dp), tint = GoldPrimary)
                                Text("No notifications yet.", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                } else {
                    items(state.data, key = { it.id }) { notif ->
                        val unread = profile.userId !in notif.readByUids
                        Card(
                            onClick = {
                                viewModel.markNotificationRead(notif)
                                notif.relatedContractId?.let { onSelectContract(it) }
                            },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (unread) 1.5.dp else 1.dp,
                                color = if (unread) GoldPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (unread) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Campaign, null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                        Text(notif.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    StatusPill(notif.notifType)
                                }
                                Text(notif.body, style = MaterialTheme.typography.bodyMedium)
                                notif.createdAt?.let { ts ->
                                    Text(
                                        QrAndPrintUtils.formatDateTime(ts.toDate().time, language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { CreatorFooter(strings = strings) }
    }
}
