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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.components.tactileClickable
import com.example.ui.theme.DsLayout
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSpace
import com.example.core.RegionCurrency
import com.example.data.model.DealItem
import com.example.ui.UiState
import com.example.ui.components.DiscountPill
import com.example.ui.components.EmptyPlaceholderState
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.StoreBadgePill
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val leaderboardModes = listOf(
    "Most Reviewed",
    "Top Rated",
    "Deepest Deals",
    "Steam Hot",
)

@Composable
fun TrendingScreen(
    trendingState: UiState<List<DealItem>>,
    region: RegionCurrency,
    isOnline: Boolean,
    onOpenDetail: (DealItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeFilter by remember { mutableStateOf("Most Reviewed") }

    val rankedList = remember(trendingState, activeFilter) {
        val raw = (trendingState as? UiState.Success)?.data ?: return@remember emptyList()
        when (activeFilter) {
            "Top Rated" -> raw.sortedByDescending {
                maxOf(it.metacriticScore, it.steamRatingPct)
            }
            "Deepest Deals" -> raw.sortedByDescending { it.savingsPct }
            "Steam Hot" -> raw.filter { "steam" in it.storeName.lowercase() || it.steamRatingCount > 0 }
                .sortedByDescending { it.steamRatingCount }
            else -> raw.sortedByDescending {
                it.steamRatingCount * 1.0 + it.dealRating * 500.0 + it.metacriticScore * 120.0
            }
        }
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
                Column(modifier = Modifier.padding(horizontal = DsLayout.screenGutter, vertical = DsSpace.md)) {
                    Text(
                        text = "Trending",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Ranked by player reviews, critic score & discount depth",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

        if (!isOnline) {
            item { OfflineStatusBanner() }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(leaderboardModes) { _, mode ->
                    FilterChip(
                        selected = activeFilter == mode,
                        onClick = { activeFilter = mode },
                        label = { Text(mode, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        when (trendingState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            is UiState.Error -> {
                item { ErrorRetryCard(message = trendingState.message, onRetry = onRetry) }
            }

            is UiState.Success -> {
                if (rankedList.isEmpty()) {
                    item {
                        EmptyPlaceholderState(
                            icon = Icons.Rounded.TrendingUp,
                            title = "No games in this leaderboard view",
                            subtitle = "Switch to Most Reviewed or refresh to load live rankings.",
                        )
                    }
                } else {
                    itemsIndexed(rankedList, key = { _, d -> d.gameId }) { index, deal ->
                        LeaderboardRowCard(
                            rank = index + 1,
                            deal = deal,
                            region = region,
                            onClick = { onOpenDetail(deal) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    deal: DealItem,
    region: RegionCurrency,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isTopThree = rank <= 3
    val rankColor = if (isTopThree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val reviewsFmt = remember(deal.steamRatingCount) {
        NumberFormat.getIntegerInstance(Locale.US).format(deal.steamRatingCount)
    }
    val thumbRequest = remember(deal.thumbUrl) {
        ImageRequest.Builder(context)
            .data(deal.thumbUrl)
            .size(228, 144)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (isTopThree) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(DsRadius.md),
            )
            .tactileClickable(onClick = onClick)
            .padding(DsSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (isTopThree) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = rankColor,
            )
        }
        Spacer(Modifier.width(10.dp))
        AsyncImage(
            model = thumbRequest,
            contentDescription = deal.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(76.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(DsRadius.sm))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = deal.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StoreBadgePill(storeName = deal.storeName)
                if (deal.steamRatingCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = reviewsFmt,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (deal.metacriticScore > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${deal.metacriticScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = region.formatPrice(deal.salePrice),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            if (deal.savingsPct >= 5) {
                Spacer(Modifier.height(3.dp))
                DiscountPill(
                    text = "-${deal.savingsPct.roundToInt()}%",
                    isFreeOrLow = deal.savingsPct >= 75,
                )
            } else {
                Spacer(Modifier.height(3.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(4.dp),
                ) {
                    Text(
                        text = "${deal.dealRating}★",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}
