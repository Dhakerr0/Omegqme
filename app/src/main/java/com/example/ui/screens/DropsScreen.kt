package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.LinkedStoreCatalog
import com.example.core.RegionCurrency
import com.example.data.model.GiveawayItem
import com.example.ui.UiState
import com.example.ui.components.DiscountPill
import com.example.ui.components.EmptyPlaceholderState
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.OmegameIcons
import com.example.ui.components.StoreBadgePill
import com.example.ui.components.formatCountdown
import com.example.ui.components.openExternalUrl
import com.example.ui.components.tactileClickable
import com.example.ui.theme.DsLayout
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSize
import com.example.ui.theme.DsSpace

private val platformFilters = listOf(
    "all" to "All",
    "pc" to "PC",
    "steam" to "Steam",
    "epic" to "Epic",
    "gog" to "GOG",
    "itch" to "Itch.io",
    "amazon" to "Amazon",
    "console" to "Console",
    "mobile" to "Mobile",
)

private val typeFilters = listOf(
    "all" to "All Drops",
    "game" to "Full Games",
    "dlc" to "DLC & Loot",
)

@Composable
fun DropsScreen(
    giveawaysState: UiState<List<GiveawayItem>>,
    selectedPlatform: String,
    selectedType: String,
    claimedIds: Set<String>,
    totalSavedUsd: Double,
    autoFreeWatchEnabled: Boolean,
    linkedStoreIds: Set<String>,
    region: RegionCurrency,
    isOnline: Boolean,
    isRefreshing: Boolean,
    onPlatformSelected: (String) -> Unit,
    onTypeSelected: (String) -> Unit,
    onToggleClaim: (GiveawayItem) -> Unit,
    onToggleAutoFreeWatch: (Boolean) -> Unit,
    onManageStores: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_brand_drops_1798141520443)
    } else {
        null
    }
    val bannerRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_brand_drops_1798141520443)
            .size(960, 420)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    val orderedGiveaways = remember(giveawaysState, linkedStoreIds) {
        (giveawaysState as? UiState.Success)?.data
            ?.sortedWith(
                compareByDescending<GiveawayItem> {
                    LinkedStoreCatalog.matchesLinkedStore(it.platforms, linkedStoreIds)
                }.thenByDescending { it.worthUsd },
            ) ?: emptyList()
    }

    val nextUnclaimedDrop = remember(orderedGiveaways, claimedIds) {
        orderedGiveaways.firstOrNull { !claimedIds.contains(it.giveawayId) }
    }

    val unclaimedReadyCount = remember(orderedGiveaways, claimedIds, linkedStoreIds) {
        orderedGiveaways.count {
            !claimedIds.contains(it.giveawayId) &&
                LinkedStoreCatalog.matchesLinkedStore(it.platforms, linkedStoreIds)
        }
    }

    val totalUnclaimedUsd = remember(orderedGiveaways, claimedIds) {
        orderedGiveaways
            .filterNot { claimedIds.contains(it.giveawayId) }
            .sumOf { it.worthUsd }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = DsLayout.contentMaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = DsSpace.xl),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = DsLayout.screenGutter, end = DsSpace.sm, top = DsSpace.md, bottom = DsSpace.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Free Drops",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            text = "Verified 100%-off games across official stores",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_drops_button"),
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh free drops",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!isOnline) {
                item { OfflineStatusBanner() }
            }

            // Editorial Matte Banner (no heavy gradient overlay)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DsLayout.screenGutter, vertical = DsSpace.sm)
                        .clip(RoundedCornerShape(DsRadius.lg))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.lg))
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    AsyncImage(
                        model = bannerRequest,
                        contentDescription = "Minimalist gaming cartridges on dark slate",
                        placeholder = previewBanner,
                        error = previewBanner,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7f),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = DsSpace.lg, vertical = DsSpace.md),
                    ) {
                        Text(
                            text = "AVAILABLE NOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(DsSpace.xs))
                        Text(
                            text = if (totalUnclaimedUsd > 0) {
                                region.formatPrice(totalUnclaimedUsd)
                            } else {
                                "100% Off"
                            },
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(DsSpace.xxs))
                        Text(
                            text = "Vault saved ${region.formatPrice(totalSavedUsd)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Simplified High-Conversion Action Hub
            item {
                QuickClaimHubCard(
                    autoFreeWatchEnabled = autoFreeWatchEnabled,
                    linkedCount = linkedStoreIds.size,
                    unclaimedReadyCount = unclaimedReadyCount,
                    nextDrop = nextUnclaimedDrop,
                    onToggleAutoFreeWatch = onToggleAutoFreeWatch,
                    onClaimNext = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        nextUnclaimedDrop?.let { drop ->
                            openExternalUrl(context, drop.openGiveawayUrl)
                        }
                    },
                    onManageStores = onManageStores,
                    modifier = Modifier.padding(horizontal = DsLayout.screenGutter, vertical = DsSpace.xs),
                )
                Spacer(Modifier.height(DsSpace.sm))
            }

            // Platform Filter Strip
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = DsLayout.screenGutter),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                ) {
                    items(platformFilters) { (key, label) ->
                        FilterChip(
                            selected = selectedPlatform == key,
                            onClick = { onPlatformSelected(key) },
                            label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
            }

            // Type Filter Strip
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = DsLayout.screenGutter, vertical = DsSpace.xs),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                ) {
                    items(typeFilters) { (key, label) ->
                        FilterChip(
                            selected = selectedType == key,
                            onClick = { onTypeSelected(key) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                selectedLabelColor = MaterialTheme.colorScheme.onBackground,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(DsSpace.xs))
            }

            when (giveawaysState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                            )
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        ErrorRetryCard(
                            message = giveawaysState.message,
                            onRetry = onRefresh,
                        )
                    }
                }

                is UiState.Success -> {
                    if (orderedGiveaways.isEmpty()) {
                        item {
                            EmptyPlaceholderState(
                                icon = OmegameIcons.DropTag,
                                title = "No matching drops",
                                subtitle = "Switch platform filters to see all active free games.",
                            )
                        }
                    } else {
                        items(orderedGiveaways, key = { it.giveawayId }) { item ->
                            val isClaimed = claimedIds.contains(item.giveawayId)
                            val isLinkedStore = LinkedStoreCatalog.matchesLinkedStore(item.platforms, linkedStoreIds)
                            GiveawayCard(
                                item = item,
                                isClaimed = isClaimed,
                                isLinkedStore = isLinkedStore,
                                region = region,
                                onClaimClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    openExternalUrl(context, item.openGiveawayUrl)
                                },
                                onToggleClaimed = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleClaim(item)
                                },
                                modifier = Modifier.padding(horizontal = DsLayout.screenGutter, vertical = 6.dp),
                            )
                        }
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openExternalUrl(context, "https://www.gamerpower.com/") }
                                    .padding(vertical = DsSpace.lg, horizontal = DsLayout.screenGutter),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.attribution_gamerpower),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickClaimHubCard(
    autoFreeWatchEnabled: Boolean,
    linkedCount: Int,
    unclaimedReadyCount: Int,
    nextDrop: GiveawayItem?,
    onToggleAutoFreeWatch: (Boolean) -> Unit,
    onClaimNext: () -> Unit,
    onManageStores: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.md))
            .padding(DsSpace.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Drop Watch",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (unclaimedReadyCount > 0) {
                        "$unclaimedReadyCount ready on linked stores"
                    } else {
                        "Notify when paid games go free"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Switch(
                checked = autoFreeWatchEnabled,
                onCheckedChange = onToggleAutoFreeWatch,
                modifier = Modifier.testTag("auto_free_watch_switch"),
            )
        }
        Spacer(Modifier.height(DsSpace.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
        ) {
            Button(
                onClick = onClaimNext,
                enabled = nextDrop != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                shape = RoundedCornerShape(DsRadius.sm),
                modifier = Modifier
                    .weight(1f)
                    .height(DsSize.compactButton)
                    .testTag("claim_next_free_button"),
            ) {
                Text(
                    text = if (nextDrop != null) "Claim Next Free" else "All Claimed",
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
                if (nextDrop != null) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            OutlinedButton(
                onClick = onManageStores,
                shape = RoundedCornerShape(DsRadius.sm),
                modifier = Modifier
                    .height(DsSize.compactButton)
                    .testTag("manage_stores_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Stores ($linkedCount)",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun GiveawayCard(
    item: GiveawayItem,
    isClaimed: Boolean,
    isLinkedStore: Boolean,
    region: RegionCurrency,
    onClaimClick: () -> Unit,
    onToggleClaimed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val (countdownText, isUrgent) = remember(item.endDate) { formatCountdown(item.endDate) }
    val imageUrl = item.image.ifBlank { item.thumbnail }
    val imageRequest = remember(imageUrl) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .size(720, 380)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.lg))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (isClaimed) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(DsRadius.lg),
            )
            .tactileClickable(onClick = onClaimClick),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = imageRequest,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 8.5f)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            )
            // Opaque matte badges (no translucent glassmorphism)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DsSpace.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DiscountPill(
                        text = if (isClaimed) "CLAIMED" else "FREE",
                        isFreeOrLow = !isClaimed,
                    )
                    if (isLinkedStore && !isClaimed) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(6.dp),
                        ) {
                            Text(
                                text = "1-TAP",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Surface(
                    color = if (isUrgent) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = if (isUrgent) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUrgent) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.padding(DsSpace.lg)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StoreBadgePill(storeName = item.platforms.split(",").firstOrNull()?.trim() ?: "PC")
                if (item.worthUsd > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = region.formatPrice(item.worthUsd),
                            style = MaterialTheme.typography.labelMedium.copy(
                                textDecoration = TextDecoration.LineThrough,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "FREE",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(DsSpace.sm))

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (item.description.isNotBlank()) {
                Spacer(Modifier.height(DsSpace.xs))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(DsSpace.md))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
            ) {
                Button(
                    onClick = onClaimClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    shape = RoundedCornerShape(DsRadius.sm),
                    modifier = Modifier
                        .weight(1f)
                        .height(DsSize.compactButton)
                        .testTag("claim_giveaway_${item.giveawayId}"),
                ) {
                    Text("Claim on Store", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                }
                OutlinedButton(
                    onClick = onToggleClaimed,
                    shape = RoundedCornerShape(DsRadius.sm),
                    modifier = Modifier
                        .height(DsSize.compactButton)
                        .testTag("mark_claimed_${item.giveawayId}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = if (isClaimed) "Claimed" else "Mark owned",
                        tint = if (isClaimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isClaimed) "Owned" else "Mark",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isClaimed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}
