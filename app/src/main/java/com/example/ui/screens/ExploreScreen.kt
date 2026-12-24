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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.ui.components.tactileClickable
import com.example.ui.theme.DsLayout
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSpace
import com.example.R
import com.example.core.PlatformCatalog
import com.example.core.RegionCurrency
import com.example.core.StoreCategory
import com.example.data.model.DealItem
import com.example.ui.UiState
import com.example.ui.components.DiscountPill
import com.example.ui.components.EmptyPlaceholderState
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.StoreBadgePill
import com.example.ui.components.openExternalUrl
import kotlin.math.roundToInt

private val sortOptions = listOf(
    "Deal Rating" to "Best Value",
    "Price" to "Lowest Price",
    "Savings" to "Biggest % Off",
    "Metacritic" to "Top Rated",
)

@Composable
fun ExploreScreen(
    dealsState: UiState<List<DealItem>>,
    searchQuery: String,
    selectedStoreId: String?,
    selectedSort: String,
    wishlistedIds: Set<String>,
    region: RegionCurrency,
    isOnline: Boolean,
    onSearchChange: (String) -> Unit,
    onStoreSelected: (String?) -> Unit,
    onSortSelected: (String) -> Unit,
    onToggleWishlist: (DealItem) -> Unit,
    onOpenDetail: (DealItem) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<StoreCategory?>(null) }
    val visibleStorefronts = remember(selectedCategory) {
        when (selectedCategory) {
            null -> PlatformCatalog.pcOfficialStores.filter { it.cheapSharkId != null } +
                PlatformCatalog.authorizedResellers.filter { it.cheapSharkId != null }
            StoreCategory.PC_OFFICIAL -> PlatformCatalog.pcOfficialStores
            StoreCategory.AUTHORIZED_RESELLER -> PlatformCatalog.authorizedResellers
            StoreCategory.CONSOLE -> PlatformCatalog.consoleStores
            StoreCategory.MOBILE -> PlatformCatalog.mobileStores
            StoreCategory.SUBSCRIPTION_CLOUD -> PlatformCatalog.subscriptionCatalogs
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
                        text = "Explore",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Live authorized prices across PC storefronts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(DsSpace.md))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search games (e.g. Hades, Elden, Cyberpunk)...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input"),
                )
            }
        }

        if (!isOnline) {
            item { OfflineStatusBanner() }
        }

        // 5-Category Storefront Tabs
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All Live", style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        ),
                        modifier = Modifier.testTag("category_chip_all"),
                    )
                }
                items(StoreCategory.entries) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        },
                        label = { Text(category.shortLabel, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        ),
                        modifier = Modifier.testTag("category_chip_${category.name.lowercase()}"),
                    )
                }
            }
        }

        // Contextual hint for authorized resellers / external directory categories
        selectedCategory?.let { cat ->
            val hintText = when (cat) {
                StoreCategory.AUTHORIZED_RESELLER -> "Legitimate resellers only • Gray-market sites excluded"
                StoreCategory.PC_OFFICIAL -> "Live prices for Steam, Epic, GOG, Ubisoft, EA, Battle.net • Others open store"
                StoreCategory.CONSOLE -> "Tap any console storefront to search official listings"
                StoreCategory.MOBILE -> "Tap any mobile marketplace to search official listings"
                StoreCategory.SUBSCRIPTION_CLOUD -> "Tap any service to check its live subscription or cloud catalog"
            }
            item {
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }
        }

        // Storefront Chips (live CheapShark filter OR clickable official storefront search)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (selectedCategory == null || selectedCategory == StoreCategory.PC_OFFICIAL || selectedCategory == StoreCategory.AUTHORIZED_RESELLER) {
                    item {
                        FilterChip(
                            selected = selectedStoreId == null,
                            onClick = { onStoreSelected(null) },
                            label = { Text("All PC", style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }
                }
                items(visibleStorefronts, key = { it.id }) { store ->
                    val isLiveFilter = store.cheapSharkId != null
                    FilterChip(
                        selected = isLiveFilter && selectedStoreId != null && selectedStoreId == store.cheapSharkId,
                        onClick = {
                            if (isLiveFilter) {
                                onStoreSelected(store.cheapSharkId)
                            } else {
                                openExternalUrl(
                                    context,
                                    PlatformCatalog.buildStoreSearchUrl(store, searchQuery.trim()),
                                )
                            }
                        },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = store.shortName,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                if (!isLiveFilter) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open ${store.name}",
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier.testTag("store_chip_${store.id}"),
                    )
                }
            }
        }

        // Sort Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(sortOptions) { (key, label) ->
                    FilterChip(
                        selected = selectedSort == key,
                        onClick = { onSortSelected(key) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.secondary,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        when (dealsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    ErrorRetryCard(
                        message = dealsState.message,
                        onRetry = onRetry,
                    )
                }
            }

            is UiState.Success -> {
                if (dealsState.data.isEmpty()) {
                    item {
                        EmptyPlaceholderState(
                            icon = Icons.Outlined.Search,
                            title = "No matching deals found",
                            subtitle = "Try a shorter game title or clear the storefront filter.",
                        )
                    }
                } else {
                    items(dealsState.data, key = { it.gameId }) { deal ->
                        DealComparisonCard(
                            deal = deal,
                            region = region,
                            isWishlisted = wishlistedIds.contains(deal.gameId),
                            onClick = { onOpenDetail(deal) },
                            onToggleWishlist = { onToggleWishlist(deal) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        )
                    }
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { openExternalUrl(context, "https://www.cheapshark.com/") }
                                .padding(vertical = 18.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "Authorized PC deals • Gray-market excluded",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.attribution_cheapshark),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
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
fun DealComparisonCard(
    deal: DealItem,
    region: RegionCurrency,
    isWishlisted: Boolean,
    onClick: () -> Unit,
    onToggleWishlist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val discountPct = deal.savingsPct.roundToInt()
    val isFree = deal.salePrice <= 0.009
    val thumbRequest = remember(deal.thumbUrl) {
        ImageRequest.Builder(context)
            .data(deal.thumbUrl)
            .size(312, 192)
            .allowHardware(true)
            .crossfade(false)
            .build()
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.md))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.md))
            .tactileClickable(onClick = onClick)
            .padding(DsSpace.md)
            .testTag("deal_card_${deal.gameId}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = thumbRequest,
            contentDescription = deal.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(96.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(DsRadius.sm))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        )
        Spacer(Modifier.width(12.dp))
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StoreBadgePill(storeName = deal.storeName)
                if (deal.metacriticScore > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Metacritic",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(11.dp),
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = deal.metacriticScore.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (discountPct > 0 || isFree) {
                    DiscountPill(
                        text = if (isFree) "FREE" else "-$discountPct%",
                        isFreeOrLow = isFree || discountPct >= 75,
                    )
                }
                Text(
                    text = region.formatPrice(deal.salePrice),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                if (deal.normalPrice > deal.salePrice + 0.05) {
                    Text(
                        text = region.formatPrice(deal.normalPrice),
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDecoration = TextDecoration.LineThrough,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        IconButton(
            onClick = onToggleWishlist,
            modifier = Modifier.testTag("wishlist_toggle_${deal.gameId}"),
        ) {
            Icon(
                imageVector = if (isWishlisted) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
                tint = if (isWishlisted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
