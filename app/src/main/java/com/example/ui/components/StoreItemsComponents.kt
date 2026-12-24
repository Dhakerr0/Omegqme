package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AdMilestone
import com.example.ui.theme.CosmeticKind
import com.example.ui.theme.CrateOutcome
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSize
import com.example.ui.theme.DsSpace
import com.example.ui.theme.DsStroke
import com.example.ui.theme.StoreCatalog
import com.example.ui.theme.StoreCosmeticItem

@Composable
fun DailyAdStreakCard(
    dailyAdsWatched: Long,
    isDoubleActive: Boolean,
    doubleHoursLeft: Long,
    onWatchAdClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxGoal = 10L
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.lg))
            .background(MaterialTheme.colorScheme.surface)
            .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.lg))
            .padding(DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(DsSize.iconMd),
                )
                Spacer(Modifier.width(DsSpace.xs))
                Text(
                    text = "Today's Ad Streak",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Surface(
                color = if (isDoubleActive) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(DsRadius.sm),
            ) {
                Text(
                    text = if (isDoubleActive) "2x BOOST • ${doubleHoursLeft}h" else "$dailyAdsWatched / $maxGoal ADS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDoubleActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        // 10-pip daily progress strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (i in 1..10) {
                val filled = i <= dailyAdsWatched
                val isChestPip = i == 3 || i == 5 || i == 10
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isChestPip) 10.dp else 6.dp)
                        .clip(RoundedCornerShape(DsRadius.pill))
                        .background(
                            when {
                                filled -> if (isChestPip) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                isChestPip -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Bonus chests at 3 (+40), 5 (+75), and 10 (+150) ads daily.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(DsSpace.sm))
            OutlinedButton(
                onClick = onWatchAdClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .height(DsSize.compactButton)
                    .testTag("streak_watch_ad_button"),
            ) {
                Text(
                    text = if (isDoubleActive) "+50" else "+25",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
fun MysteryCrateCard(
    coinBalance: Long,
    busy: Boolean,
    onOpenCrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canAfford = coinBalance >= StoreCatalog.MYSTERY_CRATE_COST
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.lg))
            .background(MaterialTheme.colorScheme.surface)
            .border(DsStroke.hairline, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f), RoundedCornerShape(DsRadius.lg))
            .padding(DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(DsSpace.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(DsRadius.md))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(DsSpace.md))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Mystery Loot Crate",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(DsRadius.xs),
                    ) {
                        Text(
                            text = "HOT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    text = "Win +180 jackpot, +100 coins, rare badges/titles/frames, or +2 AI Squad Tickets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Button(
            onClick = onOpenCrate,
            enabled = canAfford && !busy,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary,
            ),
            shape = RoundedCornerShape(DsRadius.md),
            modifier = Modifier
                .fillMaxWidth()
                .height(DsSize.compactButton)
                .testTag("open_mystery_crate_button"),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Open Crate • ${StoreCatalog.MYSTERY_CRATE_COST} Coins",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
    }
}

@Composable
fun StorePerkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    priceLabel: String,
    badgeText: String,
    isActive: Boolean,
    actionLabel: String,
    enabled: Boolean,
    onAction: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = DsStroke.hairline,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(DsRadius.md),
            )
            .padding(DsSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(DsRadius.sm))
                .background(
                    if (isActive) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(DsSpace.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(DsSpace.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = priceLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(DsRadius.xs),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(DsSpace.sm))
        OutlinedButton(
            onClick = onAction,
            enabled = enabled,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            modifier = Modifier
                .height(DsSize.compactButton)
                .testTag(testTag),
        ) {
            Text(actionLabel, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun MilestoneRowCard(
    milestone: AdMilestone,
    progressCount: Long,
    isClaimed: Boolean,
    busy: Boolean,
    onClaim: () -> Unit,
) {
    val unlocked = progressCount >= milestone.requiredAds
    val clamped = progressCount.coerceAtMost(milestone.requiredAds)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = DsStroke.hairline,
                color = if (unlocked && !isClaimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(DsRadius.md),
            )
            .padding(DsSpace.md),
        verticalArrangement = Arrangement.spacedBy(DsSpace.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = StoreCatalog.milestoneIcon(milestone.isDaily),
                contentDescription = null,
                tint = if (unlocked && !isClaimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(DsSpace.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = milestone.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "$clamped / ${milestone.requiredAds} ${if (milestone.isDaily) "ads today" else "ads total"} • Reward +${milestone.rewardCoins} coins",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when {
                isClaimed -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Claimed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                unlocked -> Button(
                    onClick = onClaim,
                    enabled = !busy,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(DsSize.compactButton)
                        .testTag("claim_milestone_${milestone.id}"),
                ) {
                    Text("+${milestone.rewardCoins}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
                else -> Text(
                    text = "${milestone.requiredAds - clamped} left",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        LinearProgressIndicator(
            progress = { (clamped.toFloat() / milestone.requiredAds.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

@Composable
fun CosmeticItemCard(
    item: StoreCosmeticItem,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    coinBalance: Long,
    busy: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = DsStroke.hairline,
                color = if (isEquipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(DsRadius.md),
            )
            .clickable(enabled = !busy, onClick = onClick)
            .padding(DsSpace.md)
            .testTag("cosmetic_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(if (item.kind == CosmeticKind.FRAME) CircleShape else RoundedCornerShape(DsRadius.sm))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (item.kind == CosmeticKind.FRAME && item.frameColor != null) {
                        Modifier.border(3.dp, item.frameColor, CircleShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            when (item.kind) {
                CosmeticKind.BADGE -> Icon(
                    imageVector = item.badgeIcon ?: Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = if (isEquipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp),
                )
                CosmeticKind.TITLE -> Text(
                    text = "TAG",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary,
                )
                CosmeticKind.FRAME -> Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(item.frameColor ?: MaterialTheme.colorScheme.outline),
                )
            }
        }
        Spacer(Modifier.width(DsSpace.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when {
            isEquipped -> Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(DsRadius.sm),
            ) {
                Text(
                    text = "Equipped",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            isUnlocked -> OutlinedButton(
                onClick = onClick,
                enabled = !busy,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier.height(DsSize.compactButton),
            ) {
                Text("Equip", style = MaterialTheme.typography.labelSmall)
            }
            else -> Button(
                onClick = onClick,
                enabled = coinBalance >= item.coinCost && !busy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier.height(DsSize.compactButton),
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("${item.coinCost}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun MysteryCrateOutcomeDialog(
    outcome: CrateOutcome,
    onOpenAnother: () -> Unit,
    canOpenAnother: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
        },
        title = { Text(outcome.title) },
        text = {
            Text(
                text = outcome.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            if (canOpenAnother) {
                Button(onClick = {
                    onDismiss()
                    onOpenAnother()
                }) {
                    Text("Open Another (${StoreCatalog.MYSTERY_CRATE_COST})")
                }
            } else {
                Button(onClick = onDismiss) { Text("Nice!") }
            }
        },
        dismissButton = if (canOpenAnother) {
            {
                OutlinedButton(onClick = onDismiss) { Text("Done") }
            }
        } else {
            null
        },
    )
}
