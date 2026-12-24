package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MonetizationOn
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CoinLedgerEntryDoc
import com.example.data.model.UserProfileDoc
import com.example.ui.UiState
import com.example.ui.components.BannerAdContent
import com.example.ui.components.CosmeticItemCard
import com.example.ui.components.DailyAdStreakCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.MilestoneRowCard
import com.example.ui.components.MysteryCrateCard
import com.example.ui.components.MysteryCrateOutcomeDialog
import com.example.ui.components.StorePerkCard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CrateOutcome
import com.example.ui.theme.DsLayout
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSize
import com.example.ui.theme.DsSpace
import com.example.ui.theme.DsStroke
import com.example.ui.theme.OmegameThemeOption
import com.example.ui.theme.OmegameThemes
import com.example.ui.theme.StoreCatalog
import com.example.ui.theme.StoreCosmeticItem
import kotlinx.coroutines.delay

private enum class StoreSection(val label: String) {
    REWARDS("Rewards"),
    THEMES("Themes"),
    COSMETICS("Cosmetics"),
    ACTIVITY("Activity"),
}

@Composable
fun StoreScreen(
    profile: UserProfileDoc?,
    activeThemeId: String,
    coinLedgerState: UiState<List<CoinLedgerEntryDoc>>,
    featuredAd: BannerAdContent,
    onWatchAdReward: (onSuccess: (earned: Long) -> Unit) -> Unit,
    onClaimMilestone: (com.example.ui.theme.AdMilestone) -> Unit,
    onBuyDoubleCoins: () -> Unit,
    onBuySpotlightPin: () -> Unit,
    onBuyAiBoostPack: () -> Unit,
    onOpenMysteryCrate: () -> Unit,
    onSelectOrUnlockCosmetic: (StoreCosmeticItem) -> Unit,
    onBuyAdFreeWithCoins: () -> Unit,
    onSelectOrUnlockTheme: (OmegameThemeOption) -> Unit,
    modifier: Modifier = Modifier,
    isCreditingCoins: Boolean = false,
    isStoreBusy: Boolean = false,
    adRewardError: String? = null,
    lastCrateOutcome: CrateOutcome? = null,
    openAdSignal: Int = 0,
    onClearAdRewardError: () -> Unit = {},
    onClearCrateOutcome: () -> Unit = {},
) {
    val context = LocalContext.current
    var showRewardedAdDialog by rememberSaveable { mutableStateOf(false) }
    var showBillingInfoPlan by remember { mutableStateOf<String?>(null) }
    var selectedSection by rememberSaveable { mutableStateOf(StoreSection.REWARDS) }

    LaunchedEffect(openAdSignal) {
        if (openAdSignal > 0) {
            onClearAdRewardError()
            showRewardedAdDialog = true
        }
    }

    val coinBalance = profile?.coinBalance ?: 0L
    val totalAdsWatched = profile?.totalAdsWatched ?: 0L
    val nowMs = System.currentTimeMillis()
    val todayKey = remember { StoreCatalog.todayKey(nowMs) }
    val dailyAdsWatched = if (profile?.lastAdDayKey == todayKey) profile.dailyAdsWatched else 0L
    val claimedSet = remember(profile?.claimedMilestones, profile?.lastAdDayKey, todayKey) {
        val raw = profile?.claimedMilestones ?: emptyList()
        if (profile?.lastAdDayKey == todayKey) raw.toSet() else raw.filterNot { it.startsWith("daily_") }.toSet()
    }
    val unlockedItems = remember(profile?.unlockedItems) {
        (profile?.unlockedItems ?: emptyList()).toSet() + StoreCatalog.FREE_ITEM_IDS
    }
    val unlockedThemes = remember(profile?.unlockedThemes) {
        (profile?.unlockedThemes ?: emptyList()).toSet() + OmegameThemes.FREE_IDS
    }

    val isDoubleActive = (profile?.doubleCoinsUntilEpoch ?: 0L) > nowMs
    val doubleHoursLeft = if (isDoubleActive) {
        (((profile?.doubleCoinsUntilEpoch ?: 0L) - nowMs) / (60L * 60L * 1000L) + 1L).coerceAtLeast(1L)
    } else {
        0L
    }
    val isSpotlightActive = (profile?.spotlightUntilEpoch ?: 0L) > nowMs
    val spotlightDaysLeft = if (isSpotlightActive) {
        (((profile?.spotlightUntilEpoch ?: 0L) - nowMs) / (24L * 60L * 60L * 1000L) + 1L).coerceAtLeast(1L)
    } else {
        0L
    }
    val isAdFree = profile?.adFree == true &&
        (profile.adFreePlan == "lifetime" || profile.adFreeUntilEpoch > nowMs)
    val adFreeDaysLeft = if (isAdFree && profile?.adFreePlan != "lifetime" && (profile?.adFreeUntilEpoch ?: 0L) > nowMs) {
        (((profile!!.adFreeUntilEpoch - nowMs) / (24L * 60L * 60L * 1000L)) + 1L).coerceAtLeast(1L)
    } else {
        0L
    }
    val adRewardAmount = if (isDoubleActive) StoreCatalog.BASE_AD_REWARD_COINS * 2L else StoreCatalog.BASE_AD_REWARD_COINS
    val equippedBadge = remember(profile?.equippedBadgeId) {
        StoreCatalog.badgeById(profile?.equippedBadgeId ?: "badge_starter")
    }
    val equippedFrame = remember(profile?.equippedFrameId) {
        StoreCatalog.frameById(profile?.equippedFrameId ?: "frame_default")
    }
    val equippedTitle = profile?.equippedTitle?.takeIf { it.isNotBlank() } ?: "Player"
    val ledger = (coinLedgerState as? UiState.Success)?.data ?: emptyList()

    val openWatchAd = {
        onClearAdRewardError()
        showRewardedAdDialog = true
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
            contentPadding = PaddingValues(
                start = DsLayout.screenGutter,
                end = DsLayout.screenGutter,
                top = DsSpace.md,
                bottom = DsSpace.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(DsSpace.md),
        ) {
            item {
                Column {
                    Text(
                        text = "Store & Rewards",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "Watch ads for coins • Crates, 2x boosts, 9 themes & cosmetics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Coin Wallet Hero Card
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(DsRadius.lg))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.lg))
                        .padding(DsSpace.lg),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "COIN WALLET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(DsSpace.xs))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.MonetizationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(Modifier.width(DsSpace.sm))
                                Text(
                                    text = coinBalance.toString(),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                            Text(
                                text = "$totalAdsWatched ads watched • ${profile?.aiBoostCredits ?: 0L} AI tickets",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        // Equipped cosmetic preview chip
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(
                                        width = 2.5.dp,
                                        color = equippedFrame.frameColor ?: MaterialTheme.colorScheme.outline,
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = equippedBadge.badgeIcon ?: Icons.Rounded.Bolt,
                                    contentDescription = equippedBadge.name,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = equippedTitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Spacer(Modifier.height(DsSpace.md))

                    val adsNeededForAdFree = ((StoreCatalog.AD_FREE_COST - coinBalance).coerceAtLeast(0L) + adRewardAmount - 1L) / adRewardAmount
                    LinearProgressIndicator(
                        progress = { (coinBalance.toFloat() / StoreCatalog.AD_FREE_COST.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                    Spacer(Modifier.height(DsSpace.xs))
                    Text(
                        text = if (coinBalance >= StoreCatalog.AD_FREE_COST) {
                            "Ready to redeem a 30-day Ad-Free Pass!"
                        } else {
                            "${coinBalance.coerceAtMost(StoreCatalog.AD_FREE_COST)} / ${StoreCatalog.AD_FREE_COST} coins toward Ad-Free Pass • $adsNeededForAdFree ad${if (adsNeededForAdFree == 1L) "" else "s"} left"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(DsSpace.md))

                    Button(
                        onClick = openWatchAd,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDoubleActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            contentColor = if (isDoubleActive) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary,
                        ),
                        shape = RoundedCornerShape(DsRadius.md),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(DsSize.ctaHeight)
                            .testTag("watch_ad_earn_coins_button"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(DsSpace.sm))
                        Text(
                            text = if (isDoubleActive) "Watch Ad (+$adRewardAmount • 2x Boost!)" else "Watch Ad (+$adRewardAmount Coins)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    Spacer(Modifier.height(DsSpace.xs))
                    Text(
                        text = "Coins are earned strictly by watching rewarded ads — unlock everything for free.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Daily Ad Streak Card
            item {
                DailyAdStreakCard(
                    dailyAdsWatched = dailyAdsWatched,
                    isDoubleActive = isDoubleActive,
                    doubleHoursLeft = doubleHoursLeft,
                    onWatchAdClick = openWatchAd,
                )
            }

            // Store Section Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                ) {
                    StoreSection.entries.forEach { section ->
                        val selected = selectedSection == section
                        val claimableCount = if (section == StoreSection.REWARDS) {
                            StoreCatalog.allMilestones.count { m ->
                                val progress = if (m.isDaily) dailyAdsWatched else totalAdsWatched
                                progress >= m.requiredAds && m.id !in claimedSet
                            }
                        } else {
                            0
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { selectedSection = section },
                            label = {
                                Text(
                                    text = if (claimableCount > 0) "${section.label} ($claimableCount)" else section.label,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("store_tab_${section.name.lowercase()}"),
                        )
                    }
                }
            }

            when (selectedSection) {
                StoreSection.REWARDS -> {
                    item {
                        MysteryCrateCard(
                            coinBalance = coinBalance,
                            busy = isStoreBusy,
                            onOpenCrate = onOpenMysteryCrate,
                        )
                    }

                    item {
                        Text(
                            text = "Power-Ups & Passes",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                    }

                    item {
                        StorePerkCard(
                            icon = Icons.Rounded.Bolt,
                            title = "2x Coin Boost (24h)",
                            subtitle = if (isDoubleActive) {
                                "Active — ${doubleHoursLeft}h left! Every ad grants +50 coins."
                            } else {
                                "Double EVERY rewarded ad payout from +25 to +50 coins."
                            },
                            priceLabel = "${StoreCatalog.DOUBLE_BOOST_COST} Coins",
                            badgeText = if (isDoubleActive) "ACTIVE" else "BEST VALUE",
                            isActive = isDoubleActive,
                            actionLabel = if (isDoubleActive) "+24h" else "Activate",
                            enabled = coinBalance >= StoreCatalog.DOUBLE_BOOST_COST && !isStoreBusy,
                            onAction = onBuyDoubleCoins,
                            testTag = "buy_double_coins_button",
                        )
                    }

                    item {
                        StorePerkCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "AI Squad Boost Pack (x3)",
                            subtitle = "Owned: ${profile?.aiBoostCredits ?: 0L} tickets for priority AI squad matching.",
                            priceLabel = "${StoreCatalog.AI_BOOST_PACK_COST} Coins",
                            badgeText = "SQUAD",
                            isActive = false,
                            actionLabel = "Buy x3",
                            enabled = coinBalance >= StoreCatalog.AI_BOOST_PACK_COST && !isStoreBusy,
                            onAction = onBuyAiBoostPack,
                            testTag = "buy_ai_boost_button",
                        )
                    }

                    item {
                        StorePerkCard(
                            icon = Icons.Rounded.Radar,
                            title = "Spotlight Pin (7 Days)",
                            subtitle = if (isSpotlightActive) {
                                "Active — ${spotlightDaysLeft}d left featured in Random Finder."
                            } else {
                                "Highlight your player card for faster squad discovery."
                            },
                            priceLabel = "${StoreCatalog.SPOTLIGHT_COST} Coins",
                            badgeText = if (isSpotlightActive) "ACTIVE" else "VISIBILITY",
                            isActive = isSpotlightActive,
                            actionLabel = if (isSpotlightActive) "+7d" else "Pin",
                            enabled = coinBalance >= StoreCatalog.SPOTLIGHT_COST && !isStoreBusy,
                            onAction = onBuySpotlightPin,
                            testTag = "buy_spotlight_button",
                        )
                    }

                    item {
                        StorePerkCard(
                            icon = Icons.Rounded.Block,
                            title = "Ad-Free Pass (30 Days)",
                            subtitle = if (adFreeDaysLeft > 0L) {
                                "Active — $adFreeDaysLeft day${if (adFreeDaysLeft == 1L) "" else "s"} left without banner ads."
                            } else {
                                "Instantly removes the bottom banner ad strip using earned coins."
                            },
                            priceLabel = "${StoreCatalog.AD_FREE_COST} Coins",
                            badgeText = if (isAdFree && profile?.adFreePlan == "coin_30d") "ACTIVE" else "PASS",
                            isActive = isAdFree && profile?.adFreePlan == "coin_30d",
                            actionLabel = if (isAdFree) "+30d" else "Redeem",
                            enabled = coinBalance >= StoreCatalog.AD_FREE_COST && !isStoreBusy,
                            onAction = onBuyAdFreeWithCoins,
                            testTag = "redeem_ad_free_coins_button",
                        )
                    }

                    item {
                        Text(
                            text = "Daily Bonus Chests",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                    }

                    items(StoreCatalog.dailyMilestones, key = { it.id }) { m ->
                        MilestoneRowCard(
                            milestone = m,
                            progressCount = dailyAdsWatched,
                            isClaimed = m.id in claimedSet,
                            busy = isStoreBusy,
                            onClaim = { onClaimMilestone(m) },
                        )
                    }

                    item {
                        Text(
                            text = "All-Time Ad Milestones",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                    }

                    items(StoreCatalog.lifetimeMilestones, key = { it.id }) { m ->
                        MilestoneRowCard(
                            milestone = m,
                            progressCount = totalAdsWatched,
                            isClaimed = m.id in claimedSet,
                            busy = isStoreBusy,
                            onClaim = { onClaimMilestone(m) },
                        )
                    }

                    item {
                        Spacer(Modifier.height(DsSpace.xs))
                        Text(
                            text = "Optional Play Billing Plans",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                            StorePerkCard(
                                icon = Icons.Rounded.VerifiedUser,
                                title = "omegame Plus Monthly",
                                subtitle = "No banner ads + priority drop alerts via Google Play Billing.",
                                priceLabel = "$1.99 / mo",
                                badgeText = "PLAY BILLING",
                                isActive = isAdFree && profile?.adFreePlan == "monthly",
                                actionLabel = "Details",
                                enabled = true,
                                onAction = { showBillingInfoPlan = "omegame Plus Monthly ($1.99 / mo)" },
                                testTag = "plan_monthly_button",
                            )
                            StorePerkCard(
                                icon = Icons.Rounded.VerifiedUser,
                                title = "omegame Plus Lifetime",
                                subtitle = "One-time unlock to remove all banner ads forever.",
                                priceLabel = "$9.99 once",
                                badgeText = "PLAY BILLING",
                                isActive = isAdFree && profile?.adFreePlan == "lifetime",
                                actionLabel = "Details",
                                enabled = true,
                                onAction = { showBillingInfoPlan = "omegame Plus Lifetime ($9.99 one-time)" },
                                testTag = "plan_lifetime_button",
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(DsRadius.sm))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(DsSpace.sm))
                                Text(
                                    text = "No card details are stored inside this app. Configure real subscriptions & payouts in Google Play Console and AdMob.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                StoreSection.THEMES -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(DsSize.iconMd),
                            )
                            Spacer(Modifier.width(DsSpace.sm))
                            Text(
                                text = "9 Matte Themes",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                    }

                    items(OmegameThemes.all, key = { it.id }) { theme ->
                        val unlocked = theme.id in unlockedThemes
                        val isSelected = activeThemeId == theme.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(DsRadius.md))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(
                                    width = DsStroke.hairline,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(DsRadius.md),
                                )
                                .clickable { onSelectOrUnlockTheme(theme) }
                                .padding(DsSpace.md)
                                .testTag("theme_option_${theme.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(DsRadius.sm))
                                    .background(theme.previewSurface)
                                    .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.sm)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(theme.previewAccent),
                                )
                            }
                            Spacer(Modifier.width(DsSpace.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = theme.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = theme.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            when {
                                isSelected -> Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(DsRadius.sm),
                                ) {
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                unlocked -> OutlinedButton(
                                    onClick = { onSelectOrUnlockTheme(theme) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                    modifier = Modifier.height(DsSize.compactButton),
                                ) {
                                    Text("Apply", style = MaterialTheme.typography.labelSmall)
                                }
                                else -> Button(
                                    onClick = { onSelectOrUnlockTheme(theme) },
                                    enabled = coinBalance >= theme.coinCost,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    modifier = Modifier.height(DsSize.compactButton),
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${theme.coinCost}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                StoreSection.COSMETICS -> {
                    item {
                        Text(
                            text = "Profile Badges",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    items(StoreCatalog.badges, key = { it.id }) { item ->
                        CosmeticItemCard(
                            item = item,
                            isUnlocked = item.id in unlockedItems,
                            isEquipped = equippedBadge.id == item.id,
                            coinBalance = coinBalance,
                            busy = isStoreBusy,
                            onClick = { onSelectOrUnlockCosmetic(item) },
                        )
                    }
                    item {
                        Text(
                            text = "Player Titles",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    items(StoreCatalog.titles, key = { it.id }) { item ->
                        CosmeticItemCard(
                            item = item,
                            isUnlocked = item.id in unlockedItems,
                            isEquipped = equippedTitle == (item.titleValue ?: item.name),
                            coinBalance = coinBalance,
                            busy = isStoreBusy,
                            onClick = { onSelectOrUnlockCosmetic(item) },
                        )
                    }
                    item {
                        Text(
                            text = "Avatar Frames",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    items(StoreCatalog.frames, key = { it.id }) { item ->
                        CosmeticItemCard(
                            item = item,
                            isUnlocked = item.id in unlockedItems,
                            isEquipped = equippedFrame.id == item.id,
                            coinBalance = coinBalance,
                            busy = isStoreBusy,
                            onClick = { onSelectOrUnlockCosmetic(item) },
                        )
                    }
                }

                StoreSection.ACTIVITY -> {
                    item {
                        Text(
                            text = "Coin Activity Ledger",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    when (coinLedgerState) {
                        is UiState.Error -> item {
                            Text(
                                text = coinLedgerState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        is UiState.Loading -> item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(DsSpace.xl),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Success -> if (ledger.isEmpty()) {
                            item {
                                Text(
                                    text = "No coin transactions yet — watch your first ad to earn +25 coins!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(DsRadius.md))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.md)),
                                ) {
                                    ledger.forEachIndexed { idx, entry ->
                                        if (idx > 0) HairlineDivider()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = entry.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.width(DsSpace.sm))
                                            Text(
                                                text = if (entry.amount >= 0) "+${entry.amount}" else "${entry.amount}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (entry.amount >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRewardedAdDialog) {
        RewardedAdDialog(
            featuredAd = featuredAd,
            rewardAmount = adRewardAmount,
            isDoubleActive = isDoubleActive,
            isCrediting = isCreditingCoins,
            errorMessage = adRewardError,
            onOpenSponsored = { openExternalUrl(context, featuredAd.targetUrl) },
            onDismiss = {
                if (!isCreditingCoins) {
                    onClearAdRewardError()
                    showRewardedAdDialog = false
                }
            },
            onRewardEarned = { onComplete ->
                onWatchAdReward { earned ->
                    onComplete(earned)
                }
            },
        )
    }

    lastCrateOutcome?.let { outcome ->
        MysteryCrateOutcomeDialog(
            outcome = outcome,
            canOpenAnother = coinBalance >= StoreCatalog.MYSTERY_CRATE_COST && !isStoreBusy,
            onOpenAnother = onOpenMysteryCrate,
            onDismiss = onClearCrateOutcome,
        )
    }

    showBillingInfoPlan?.let { planName ->
        AlertDialog(
            onDismissRequest = { showBillingInfoPlan = null },
            icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Google Play Billing Required") },
            text = {
                Text(
                    "$planName is prepared for Google Play Billing. For security, no raw card numbers or billing addresses are stored inside the app. Link your merchant account in Google Play Console (and AdMob for ad payouts) when publishing.\n\nRight now, you can earn coins from rewarded ads and unlock Ad-Free, 2x Boosts, Mystery Crates, 9 themes, and all cosmetics!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(onClick = { showBillingInfoPlan = null }) { Text("Got it") }
            },
        )
    }
}

@Composable
private fun RewardedAdDialog(
    featuredAd: BannerAdContent,
    rewardAmount: Long,
    isDoubleActive: Boolean,
    isCrediting: Boolean,
    errorMessage: String?,
    onOpenSponsored: () -> Unit,
    onDismiss: () -> Unit,
    onRewardEarned: (onComplete: (earned: Long) -> Unit) -> Unit,
) {
    val totalSeconds = 5
    var roundKey by rememberSaveable { mutableIntStateOf(0) }
    var secondsLeft by rememberSaveable(roundKey) { mutableIntStateOf(totalSeconds) }
    var lastEarned by rememberSaveable(roundKey) { mutableStateOf<Long?>(null) }
    var adsInSession by rememberSaveable { mutableIntStateOf(0) }
    val completed = secondsLeft <= 0

    LaunchedEffect(roundKey) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        icon = {
            Icon(
                imageVector = Icons.Outlined.PlayCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
            )
        },
        title = {
            Text(
                if (lastEarned != null) "+$lastEarned Coins Collected!"
                else "Sponsored Ad Preview",
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(DsSpace.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(DsRadius.xs),
                    ) {
                        Text(
                            text = if (isDoubleActive) "AD • 2x BOOST" else "AD • REWARDED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (adsInSession > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(DsRadius.xs),
                        ) {
                            Text(
                                text = "$adsInSession WATCHED",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = featuredAd.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = featuredAd.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onOpenSponsored,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text("Visit official store deal →")
                }
                LinearProgressIndicator(
                    progress = {
                        if (lastEarned != null) 1f
                        else ((totalSeconds - secondsLeft).toFloat() / totalSeconds).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
                Text(
                    text = when {
                        lastEarned != null -> "Awesome! Watch another ad now to keep your daily streak moving toward bonus chests."
                        isCrediting -> "Saving +$rewardAmount coins to your account..."
                        completed -> "Ready! Tap below to collect +$rewardAmount coins."
                        else -> "Watch ${secondsLeft}s remaining to earn +$rewardAmount coins (closing early grants 0)."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (completed || lastEarned != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            if (lastEarned != null) {
                Button(
                    onClick = { roundKey += 1 },
                    modifier = Modifier.testTag("watch_another_ad_button"),
                ) {
                    Text("Watch Next (+$rewardAmount)")
                }
            } else {
                Button(
                    onClick = {
                        onRewardEarned { earned ->
                            adsInSession += 1
                            lastEarned = earned
                        }
                    },
                    enabled = completed && !isCrediting,
                    modifier = Modifier.testTag("collect_ad_coins_button"),
                ) {
                    if (isCrediting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Saving...")
                    } else {
                        Text(
                            when {
                                !errorMessage.isNullOrBlank() -> "Retry +$rewardAmount Coins"
                                completed -> "Collect +$rewardAmount Coins"
                                else -> "Wait ${secondsLeft}s"
                            },
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isCrediting) {
                Text(if (lastEarned != null) "Done" else "Close")
            }
        },
    )
}
