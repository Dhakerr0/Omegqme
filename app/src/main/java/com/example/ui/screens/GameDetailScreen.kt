package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.DsLayout
import com.example.core.PlatformCatalog
import com.example.core.RegionCurrency
import com.example.core.StorefrontInfo
import com.example.core.SubscriptionTag
import com.example.data.model.CommunityPostDoc
import com.example.data.model.DealItem
import com.example.data.model.FriendshipDoc
import com.example.data.model.GameDetailBundle
import com.example.data.model.StoreOffer
import com.example.ui.AiSummaryState
import com.example.ui.RandomMatchState
import com.example.ui.UiState
import com.example.ui.components.DiscountPill
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.GameCommunitySection
import com.example.ui.components.InteractivePriceHistoryChart
import com.example.ui.components.StoreBadgePill
import com.example.ui.components.UnifiedScoreGauge
import com.example.ui.components.openExternalUrl
import kotlin.math.roundToInt

@Composable
fun GameDetailScreen(
    detailState: UiState<GameDetailBundle>,
    aiState: AiSummaryState,
    currentUserId: String,
    communityPostsState: UiState<List<CommunityPostDoc>>,
    randomMatchState: RandomMatchState,
    friendships: List<FriendshipDoc>,
    region: RegionCurrency,
    isWishlisted: Boolean,
    onBack: () -> Unit,
    onToggleWishlist: (DealItem) -> Unit,
    onSaveAlert: (gameId: String, gameTitle: String, targetPriceUsd: Double, minDiscountPct: Int, notifyOnFree: Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onAnalyzeAi: (DealItem) -> Unit,
    onCreatePost: (gameId: String, platform: String, tag: String, message: String) -> Unit,
    onDeletePost: (gameId: String, postId: String) -> Unit,
    onFindRandomPlayer: (gameId: String, preferredPlatform: String) -> Unit,
    onAiRandomJoin: (gameId: String, gameTitle: String, preferredPlatform: String) -> Unit,
    onSendFriendRequest: (targetUserId: String, targetName: String, targetAccountId: String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var applyRegionalTrend by remember { mutableStateOf(false) }
    var showAlertDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        when (detailState) {
            is UiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    ErrorRetryCard(message = detailState.message, onRetry = onRetry)
                }
            }

            is UiState.Success -> {
                val bundle = detailState.data
                val deal = bundle.deal
                val isFree = deal.salePrice <= 0.009

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = DsLayout.contentMaxWidth)
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.navigationBars),
                    contentPadding = PaddingValues(bottom = 32.dp),
                ) {
                    // Header Hero Artwork (flat matte frame — no gradient or glassmorphism)
                    item {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            AsyncImage(
                                model = deal.thumbUrl,
                                contentDescription = deal.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(50),
                                    ),
                                ) {
                                    IconButton(
                                        onClick = onBack,
                                        modifier = Modifier.testTag("detail_back_button"),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back",
                                            tint = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(50),
                                    ),
                                ) {
                                    IconButton(
                                        onClick = { onToggleWishlist(deal) },
                                        modifier = Modifier.testTag("detail_wishlist_button"),
                                    ) {
                                        Icon(
                                            if (isWishlisted) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = if (isWishlisted) "Remove from wishlist" else "Save to wishlist",
                                            tint = if (isWishlisted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Title + Primary Actions
                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                text = deal.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                StoreBadgePill(storeName = deal.storeName)
                                DiscountPill(
                                    text = if (isFree) "FREE NOW" else "-${deal.savingsPct.roundToInt()}%",
                                    isFreeOrLow = isFree || deal.salePrice <= bundle.cheapestEverUsd + 0.05,
                                )
                                Text(
                                    text = region.formatPrice(deal.salePrice, applyRegionalTrend),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (deal.normalPrice > deal.salePrice + 0.05) {
                                    Text(
                                        text = region.formatPrice(deal.normalPrice, applyRegionalTrend),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDecoration = TextDecoration.LineThrough,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { openExternalUrl(context, deal.dealUrl) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("detail_open_store_button"),
                                ) {
                                    Text(if (isFree) "Claim Free" else "Open Best Deal")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        onRequestNotificationPermission()
                                        showAlertDialog = true
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(50.dp)
                                        .testTag("detail_alert_button"),
                                ) {
                                    Icon(Icons.Rounded.AddAlert, contentDescription = "Set price alert", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Alert")
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }

                    // Interactive Price History Chart Card
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Price History & Trends",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Avg discount ~${bundle.averageDiscountPct}% • Scrub chart to inspect",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                FilterChip(
                                    selected = applyRegionalTrend,
                                    onClick = { applyRegionalTrend = !applyRegionalTrend },
                                    label = { Text(if (applyRegionalTrend) "${region.code} PPP" else region.code, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.secondary,
                                    ),
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            InteractivePriceHistoryChart(
                                points = bundle.priceHistory,
                                cheapestEverUsd = bundle.cheapestEverUsd,
                                region = region,
                                applyRegionalPricing = applyRegionalTrend,
                            )
                            if (!bundle.isLiveLookup) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Showing cached snapshot (reconnect for full multi-store lookup).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    // Unified Ratings Dashboard
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                .padding(14.dp),
                        ) {
                            Text(
                                text = "Unified Ratings Dashboard",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UnifiedScoreGauge(score = bundle.unifiedScore, label = "UNIFIED", size = 90.dp)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RatingRow("Metacritic", if (deal.metacriticScore > 0) "${deal.metacriticScore}/100" else "N/A")
                                    RatingRow("Steam Players", if (deal.steamRatingPct > 0) "${deal.steamRatingPct}%" else "N/A")
                                    RatingRow("OpenCritic Est.", "${bundle.openCriticEstimate}/100")
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    // 1. Included in Subscriptions & Cloud Gaming (prevent double-buying)
                    if (bundle.subscriptionTags.isNotEmpty()) {
                        item {
                            SubscriptionTagsCard(
                                tags = bundle.subscriptionTags,
                                onOpenUrl = { url -> openExternalUrl(context, url) },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            Spacer(Modifier.height(14.dp))
                        }
                    }

                    // 2. Direct Official Stores
                    item {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 6.dp,
                            ),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Direct Official Stores (${bundle.directOffers.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Text(
                                text = "First-party PC launchers & DRM-free stores",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (bundle.directOffers.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            ) {
                                Text(
                                    text = "No live direct-launcher listing found for this lookup. Check authorized key resellers or console/mobile stores below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    } else {
                        items(
                            bundle.directOffers.take(8),
                            key = { "direct_${it.storeId}_${it.dealUrl}" },
                        ) { offer ->
                            StoreOfferRow(
                                offer = offer,
                                region = region,
                                applyRegionalTrend = applyRegionalTrend,
                                onOpen = { openExternalUrl(context, offer.dealUrl) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // 3. Authorized Key Resellers (Legitimate only — zero gray-market)
                    item {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 6.dp,
                            ),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Authorized Key Resellers (${bundle.resellerOffers.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Text(
                                text = "Legitimate resellers only — no gray-market sites",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (bundle.resellerOffers.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            ) {
                                Text(
                                    text = "No authorized reseller offers returned right now.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    } else {
                        items(
                            bundle.resellerOffers.take(10),
                            key = { "reseller_${it.storeId}_${it.dealUrl}" },
                        ) { offer ->
                            StoreOfferRow(
                                offer = offer,
                                region = region,
                                applyRegionalTrend = applyRegionalTrend,
                                onOpen = { openExternalUrl(context, offer.dealUrl) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // 4. Console & Mobile Storefronts Check Strip
                    item {
                        Column(
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 18.dp,
                                bottom = 6.dp,
                            ),
                        ) {
                            Text(
                                text = "Console & Mobile Storefronts",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Tap to check official PlayStation, Xbox, Nintendo, and mobile listings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(
                                PlatformCatalog.consoleStores + PlatformCatalog.mobileStores,
                                key = { "ext_${it.id}" },
                            ) { store ->
                                ExternalStoreChip(
                                    store = store,
                                    onClick = {
                                        openExternalUrl(
                                            context,
                                            PlatformCatalog.buildStoreSearchUrl(store, deal.title),
                                        )
                                    },
                                )
                            }
                        }
                    }

                    // 5. Per-Game Community & Random Friend Finder
                    item {
                        Spacer(Modifier.height(20.dp))
                        GameCommunitySection(
                            gameId = deal.gameId,
                            gameTitle = deal.title,
                            currentUserId = currentUserId,
                            postsState = communityPostsState,
                            randomMatchState = randomMatchState,
                            friendships = friendships,
                            onCreatePost = { plat, tag, msg -> onCreatePost(deal.gameId, plat, tag, msg) },
                            onDeletePost = { postId -> onDeletePost(deal.gameId, postId) },
                            onFindRandomPlayer = { plat -> onFindRandomPlayer(deal.gameId, plat) },
                            onAiRandomJoin = { plat -> onAiRandomJoin(deal.gameId, deal.title, plat) },
                            onSendFriendRequest = onSendFriendRequest,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }

                    // Optional Player Summary (placed calmly below real store offers & community)
                    item {
                        Spacer(Modifier.height(20.dp))
                        AiSentimentCard(
                            aiState = aiState,
                            onGenerate = { onAnalyzeAi(deal) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
                }

                if (showAlertDialog) {
                    AlertRuleDialog(
                        gameTitle = deal.title,
                        defaultTargetPrice = (deal.salePrice * 0.8).coerceAtLeast(1.0),
                        onDismiss = { showAlertDialog = false },
                        onConfirm = { targetPrice, minPct, notifyFree ->
                            onSaveAlert(deal.gameId, deal.title, targetPrice, minPct, notifyFree)
                            showAlertDialog = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RatingRow(label: String, value: String) {
    Row(
        modifier = Modifier.width(176.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun SubscriptionTagsCard(
    tags: List<SubscriptionTag>,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.CloudDone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Included in Subscriptions & Cloud",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Text(
            text = "Verify your active plans before buying a standalone copy.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tags.forEach { tag ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, tag.badgeColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .clickable { onOpenUrl(tag.officialUrl) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("sub_tag_${tag.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(tag.badgeColor),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tag.serviceName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tag.tierLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        color = tag.badgeColor.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(6.dp),
                    ) {
                        Text(
                            text = tag.accessType,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tag.badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open ${tag.serviceName}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExternalStoreChip(
    store: StorefrontInfo,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("ext_store_${store.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(store.color),
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = store.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                store.note?.let { note ->
                    Text(
                        text = note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Search ${store.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun StoreOfferRow(
    offer: StoreOffer,
    region: RegionCurrency,
    applyRegionalTrend: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = if (offer.isBestOffer) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag("offer_row_${offer.storeId}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StoreBadgePill(storeName = offer.storeName)
                if (offer.isBestOffer) {
                    DiscountPill(text = "BEST", isFreeOrLow = true)
                }
            }
            if (offer.keyLauncherLabel != null || offer.storeNote != null) {
                Spacer(Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    offer.keyLauncherLabel?.let { keyLabel ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(5.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(11.dp),
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = keyLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    offer.storeNote?.let { note ->
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        if (offer.savingsPct >= 5) {
            Text(
                text = "-${offer.savingsPct.roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = region.formatPrice(offer.priceUsd, applyRegionalTrend),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open ${offer.storeName} offer",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun AiSentimentCard(
    aiState: AiSummaryState,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Player Summary",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            if (aiState is AiSummaryState.Ready) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = "${aiState.sentimentScore}/100",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when (aiState) {
            is AiSummaryState.Idle -> {
                Text(
                    text = "Optional quick digest of common strengths, drawbacks, and recent player reception.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onGenerate,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("generate_ai_sentiment_button"),
                ) {
                    Text("Load Summary")
                }
            }

            is AiSummaryState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Analyzing player & critic sentiment...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is AiSummaryState.Error -> {
                Text(
                    text = aiState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onGenerate,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Try Again")
                }
            }

            is AiSummaryState.Ready -> {
                Text(
                    text = aiState.recentSentiment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "PROS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(4.dp))
                aiState.pros.forEach { pro ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp).padding(top = 2.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(pro, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "CONS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(4.dp))
                aiState.cons.forEach { con ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            Icons.Rounded.RemoveCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(15.dp).padding(top = 2.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(con, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Verdict: ${aiState.verdict}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}
