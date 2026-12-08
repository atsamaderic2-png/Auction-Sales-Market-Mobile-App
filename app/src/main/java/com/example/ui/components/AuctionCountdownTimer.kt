package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.QrAndPrintUtils
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.delay
import java.util.Locale

enum class CountdownStyle {
    COMPACT,
    DETAILED
}

private enum class CountdownUrgency {
    CLOSED,
    EXPIRED,
    CRITICAL,
    SOON,
    NORMAL
}

@Composable
fun AuctionCountdownTimer(
    deadlineMillis: Long,
    modifier: Modifier = Modifier,
    isAuctionOpen: Boolean = true,
    language: AppLanguage = AppLanguage.EN,
    style: CountdownStyle = CountdownStyle.COMPACT,
    testTag: String = "auction_countdown_timer",
    onExpired: () -> Unit = {}
) {
    val latestOnExpired by rememberUpdatedState(onExpired)

    var remainingMillis by remember(deadlineMillis) {
        mutableLongStateOf((deadlineMillis - System.currentTimeMillis()).coerceAtLeast(0L))
    }
    var hasNotifiedExpired by remember(deadlineMillis) { mutableStateOf(false) }

    LaunchedEffect(deadlineMillis, isAuctionOpen) {
        if (!isAuctionOpen) {
            remainingMillis = (deadlineMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            return@LaunchedEffect
        }
        while (true) {
            val currentRemaining = (deadlineMillis - System.currentTimeMillis()).coerceAtLeast(0L)
            remainingMillis = currentRemaining
            if (currentRemaining <= 0L) {
                if (!hasNotifiedExpired) {
                    hasNotifiedExpired = true
                    latestOnExpired()
                }
                break
            }
            delay(1000L)
        }
    }

    val totalSeconds = remainingMillis / 1000L
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    val seconds = totalSeconds % 60L

    val urgency = when {
        !isAuctionOpen -> CountdownUrgency.CLOSED
        remainingMillis <= 0L -> CountdownUrgency.EXPIRED
        remainingMillis < 3_600_000L -> CountdownUrgency.CRITICAL
        remainingMillis < 6L * 3_600_000L -> CountdownUrgency.SOON
        else -> CountdownUrgency.NORMAL
    }

    val accentColor = when (urgency) {
        CountdownUrgency.CLOSED -> MaterialTheme.colorScheme.onSurfaceVariant
        CountdownUrgency.EXPIRED, CountdownUrgency.CRITICAL -> StatusDanger
        CountdownUrgency.SOON -> StatusWarning
        CountdownUrgency.NORMAL -> StatusSuccess
    }

    val isUrgentPulse = urgency == CountdownUrgency.CRITICAL
    val pulseAlpha = if (isUrgentPulse) {
        val transition = rememberInfiniteTransition(label = "countdown_urgent_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750),
                repeatMode = RepeatMode.Reverse
            ),
            label = "countdown_pulse_alpha"
        )
        anim
    } else {
        1f
    }

    val compactLabel = when (urgency) {
        CountdownUrgency.CLOSED -> if (language == AppLanguage.FR) "Clôturé" else "Closed"
        CountdownUrgency.EXPIRED -> if (language == AppLanguage.FR) "Expiré" else "Expired"
        else -> {
            val dayUnit = if (language == AppLanguage.FR) "j" else "d"
            if (days > 0L) {
                String.format(Locale.US, "%d%s %02dh %02dm %02ds", days, dayUnit, hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
            }
        }
    }

    val accessibilityText = when (urgency) {
        CountdownUrgency.CLOSED -> if (language == AppLanguage.FR) "Enchère clôturée" else "Auction closed"
        CountdownUrgency.EXPIRED -> if (language == AppLanguage.FR) "Enchère expirée" else "Auction expired"
        else -> {
            val formattedTime = "$days days, $hours hours, $minutes minutes, $seconds seconds"
            if (language == AppLanguage.FR) "Temps restant : $formattedTime" else "Time remaining: $formattedTime"
        }
    }

    when (style) {
        CountdownStyle.COMPACT -> {
            CompactCountdownPill(
                text = compactLabel,
                urgency = urgency,
                accentColor = accentColor,
                pulseAlpha = pulseAlpha,
                accessibilityText = accessibilityText,
                modifier = modifier.testTag(testTag)
            )
        }
        CountdownStyle.DETAILED -> {
            DetailedCountdownCard(
                days = days,
                hours = hours,
                minutes = minutes,
                seconds = seconds,
                deadlineMillis = deadlineMillis,
                urgency = urgency,
                accentColor = accentColor,
                pulseAlpha = pulseAlpha,
                language = language,
                accessibilityText = accessibilityText,
                modifier = modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun CompactCountdownPill(
    text: String,
    urgency: CountdownUrgency,
    accentColor: Color,
    pulseAlpha: Float,
    accessibilityText: String,
    modifier: Modifier = Modifier
) {
    val icon = when (urgency) {
        CountdownUrgency.CLOSED, CountdownUrgency.EXPIRED -> Icons.Default.EventBusy
        CountdownUrgency.CRITICAL -> Icons.Default.HourglassBottom
        CountdownUrgency.SOON, CountdownUrgency.NORMAL -> Icons.Default.Schedule
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accentColor.copy(alpha = 0.12f),
        border = BorderStroke(
            width = 1.dp,
            color = accentColor.copy(alpha = if (urgency == CountdownUrgency.CRITICAL) 0.55f * pulseAlpha + 0.25f else 0.35f)
        ),
        modifier = modifier.semantics { contentDescription = accessibilityText }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (urgency == CountdownUrgency.CRITICAL) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = pulseAlpha))
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = text,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DetailedCountdownCard(
    days: Long,
    hours: Long,
    minutes: Long,
    seconds: Long,
    deadlineMillis: Long,
    urgency: CountdownUrgency,
    accentColor: Color,
    pulseAlpha: Float,
    language: AppLanguage,
    accessibilityText: String,
    modifier: Modifier = Modifier
) {
    val headerTitle = when (urgency) {
        CountdownUrgency.CLOSED -> if (language == AppLanguage.FR) "MARCHÉ CLÔTURÉ" else "AUCTION CLOSED"
        CountdownUrgency.EXPIRED -> if (language == AppLanguage.FR) "DÉLAI EXPIRÉ" else "DEADLINE REACHED"
        else -> if (language == AppLanguage.FR) "FIN DES ENCHÈRES DANS" else "AUCTION ENDS IN"
    }
    val statusBadge = when (urgency) {
        CountdownUrgency.CLOSED -> if (language == AppLanguage.FR) "CLÔTURÉ" else "CLOSED"
        CountdownUrgency.EXPIRED -> if (language == AppLanguage.FR) "EXPIRÉ" else "EXPIRED"
        CountdownUrgency.CRITICAL -> if (language == AppLanguage.FR) "URGENT" else "ENDING SOON"
        CountdownUrgency.SOON -> if (language == AppLanguage.FR) "BIENTÔT" else "FINAL HOURS"
        CountdownUrgency.NORMAL -> if (language == AppLanguage.FR) "EN DIRECT" else "LIVE"
    }
    val formattedDeadline = remember(deadlineMillis, language) {
        QrAndPrintUtils.formatDateTime(deadlineMillis, language)
    }
    val deadlinePrefix = if (language == AppLanguage.FR) "Échéance :" else "Expires:"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accentColor.copy(alpha = 0.08f),
        border = BorderStroke(
            width = 1.dp,
            color = accentColor.copy(alpha = if (urgency == CountdownUrgency.CRITICAL) 0.55f * pulseAlpha + 0.25f else 0.35f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = accessibilityText }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (urgency == CountdownUrgency.CLOSED || urgency == CountdownUrgency.EXPIRED) {
                            Icons.Default.EventBusy
                        } else {
                            Icons.Default.Timer
                        },
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accentColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (urgency == CountdownUrgency.CRITICAL || urgency == CountdownUrgency.NORMAL || urgency == CountdownUrgency.SOON) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = pulseAlpha))
                            )
                        }
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val dayLabel = if (language == AppLanguage.FR) "JOURS" else "DAYS"
                val hrLabel = if (language == AppLanguage.FR) "HRS" else "HRS"
                val minLabel = "MIN"
                val secLabel = "SEC"

                val displayDays = if (urgency == CountdownUrgency.CLOSED || urgency == CountdownUrgency.EXPIRED) 0L else days
                val displayHours = if (urgency == CountdownUrgency.CLOSED || urgency == CountdownUrgency.EXPIRED) 0L else hours
                val displayMinutes = if (urgency == CountdownUrgency.CLOSED || urgency == CountdownUrgency.EXPIRED) 0L else minutes
                val displaySeconds = if (urgency == CountdownUrgency.CLOSED || urgency == CountdownUrgency.EXPIRED) 0L else seconds

                CountdownSegmentTile(
                    value = String.format(Locale.US, "%02d", displayDays),
                    label = dayLabel,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                CountdownSegmentTile(
                    value = String.format(Locale.US, "%02d", displayHours),
                    label = hrLabel,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                CountdownSegmentTile(
                    value = String.format(Locale.US, "%02d", displayMinutes),
                    label = minLabel,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
                CountdownSegmentTile(
                    value = String.format(Locale.US, "%02d", displaySeconds),
                    label = secLabel,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "$deadlinePrefix $formattedDeadline",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CountdownSegmentTile(
    value: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = accentColor,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}
