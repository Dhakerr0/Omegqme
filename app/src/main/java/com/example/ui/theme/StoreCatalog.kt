package com.example.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CosmeticKind { BADGE, TITLE, FRAME }

data class StoreCosmeticItem(
    val id: String,
    val kind: CosmeticKind,
    val name: String,
    val subtitle: String,
    val coinCost: Long,
    val badgeIcon: ImageVector? = null,
    val frameColor: Color? = null,
    val titleValue: String? = null,
)

data class AdMilestone(
    val id: String,
    val label: String,
    val requiredAds: Long,
    val rewardCoins: Long,
    val isDaily: Boolean,
)

data class CrateOutcome(
    val title: String,
    val subtitle: String,
    val coinBonus: Long = 0L,
    val unlockedItemId: String? = null,
    val aiBoostBonus: Long = 0L,
)

object StoreCatalog {
    const val BASE_AD_REWARD_COINS = 25L
    const val DOUBLE_BOOST_COST = 120L
    const val DOUBLE_BOOST_HOURS = 24
    const val MYSTERY_CRATE_COST = 75L
    const val AI_BOOST_PACK_COST = 90L
    const val AI_BOOST_PACK_AMOUNT = 3L
    const val SPOTLIGHT_COST = 150L
    const val SPOTLIGHT_DAYS = 7
    const val AD_FREE_COST = 200L
    const val AD_FREE_DAYS = 30

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Date(nowMs))
    }

    val dailyMilestones: List<AdMilestone> = listOf(
        AdMilestone("daily_3", "Warm-Up Streak", requiredAds = 3L, rewardCoins = 40L, isDaily = true),
        AdMilestone("daily_5", "Grind Master", requiredAds = 5L, rewardCoins = 75L, isDaily = true),
        AdMilestone("daily_10", "Daily Vault Chest", requiredAds = 10L, rewardCoins = 150L, isDaily = true),
    )

    val lifetimeMilestones: List<AdMilestone> = listOf(
        AdMilestone("ads_5", "First 5 Ads", requiredAds = 5L, rewardCoins = 50L, isDaily = false),
        AdMilestone("ads_15", "Supporter Tier", requiredAds = 15L, rewardCoins = 125L, isDaily = false),
        AdMilestone("ads_30", "Ad Veteran", requiredAds = 30L, rewardCoins = 250L, isDaily = false),
        AdMilestone("ads_60", "Coin Architect", requiredAds = 60L, rewardCoins = 500L, isDaily = false),
        AdMilestone("ads_100", "Century Club", requiredAds = 100L, rewardCoins = 1000L, isDaily = false),
    )

    val allMilestones: List<AdMilestone> = dailyMilestones + lifetimeMilestones

    val FREE_ITEM_IDS = setOf("badge_starter", "title_player", "frame_default")

    val badges: List<StoreCosmeticItem> = listOf(
        StoreCosmeticItem(
            id = "badge_starter",
            kind = CosmeticKind.BADGE,
            name = "Starter",
            subtitle = "Default member emblem",
            coinCost = 0L,
            badgeIcon = Icons.Rounded.Person,
        ),
        StoreCosmeticItem(
            id = "badge_hunter",
            kind = CosmeticKind.BADGE,
            name = "Deal Hunter",
            subtitle = "Spot sharp discounts fast",
            coinCost = 80L,
            badgeIcon = Icons.Rounded.Explore,
        ),
        StoreCosmeticItem(
            id = "badge_scout",
            kind = CosmeticKind.BADGE,
            name = "Drop Scout",
            subtitle = "Never miss a free game",
            coinCost = 120L,
            badgeIcon = Icons.Rounded.Radar,
        ),
        StoreCosmeticItem(
            id = "badge_flame",
            kind = CosmeticKind.BADGE,
            name = "Streak Runner",
            subtitle = "Built for daily ad runs",
            coinCost = 180L,
            badgeIcon = Icons.Rounded.LocalFireDepartment,
        ),
        StoreCosmeticItem(
            id = "badge_bolt",
            kind = CosmeticKind.BADGE,
            name = "Speed Claimer",
            subtitle = "First to claim every drop",
            coinCost = 240L,
            badgeIcon = Icons.Rounded.Bolt,
        ),
        StoreCosmeticItem(
            id = "badge_vip",
            kind = CosmeticKind.BADGE,
            name = "Vault VIP",
            subtitle = "Top-tier supporter mark",
            coinCost = 350L,
            badgeIcon = Icons.Rounded.WorkspacePremium,
        ),
        StoreCosmeticItem(
            id = "badge_trophy",
            kind = CosmeticKind.BADGE,
            name = "Legend",
            subtitle = "Prestige trophy emblem",
            coinCost = 500L,
            badgeIcon = Icons.Rounded.EmojiEvents,
        ),
    )

    val titles: List<StoreCosmeticItem> = listOf(
        StoreCosmeticItem("title_player", CosmeticKind.TITLE, "Player", "Standard profile tag", 0L, titleValue = "Player"),
        StoreCosmeticItem("title_bargain", CosmeticKind.TITLE, "Bargain Pro", "Sharp eye for deals", 60L, titleValue = "Bargain Pro"),
        StoreCosmeticItem("title_curator", CosmeticKind.TITLE, "Vault Curator", "Curated freebie library", 140L, titleValue = "Vault Curator"),
        StoreCosmeticItem("title_squad", CosmeticKind.TITLE, "Squad Leader", "Rally players anytime", 180L, titleValue = "Squad Leader"),
        StoreCosmeticItem("title_collector", CosmeticKind.TITLE, "Game Collector", "Every store covered", 280L, titleValue = "Game Collector"),
        StoreCosmeticItem("title_og", CosmeticKind.TITLE, "Day-One OG", "Founding community tag", 400L, titleValue = "Day-One OG"),
        StoreCosmeticItem("title_tycoon", CosmeticKind.TITLE, "Coin Tycoon", "Maximum ad-streak rank", 600L, titleValue = "Coin Tycoon"),
    )

    val frames: List<StoreCosmeticItem> = listOf(
        StoreCosmeticItem("frame_default", CosmeticKind.FRAME, "Hairline", "Subtle matte outline", 0L, frameColor = BorderHairline),
        StoreCosmeticItem("frame_mint", CosmeticKind.FRAME, "Mint Pulse", "Calm mint signature rim", 100L, frameColor = BrandMint),
        StoreCosmeticItem("frame_gold", CosmeticKind.FRAME, "Solar Gold", "Warm amber champion rim", 220L, frameColor = StatusAmber),
        StoreCosmeticItem("frame_cobalt", CosmeticKind.FRAME, "Cobalt Rim", "Crisp electric blue ring", 260L, frameColor = Color(0xFF4C9AFF)),
        StoreCosmeticItem("frame_coral", CosmeticKind.FRAME, "Crimson Edge", "Carbon coral highlight", 300L, frameColor = StatusCoral),
    )

    val allCosmetics: List<StoreCosmeticItem> = badges + titles + frames

    fun cosmeticById(id: String): StoreCosmeticItem? = allCosmetics.firstOrNull { it.id == id }
    fun badgeById(id: String): StoreCosmeticItem = badges.firstOrNull { it.id == id } ?: badges.first()
    fun frameById(id: String): StoreCosmeticItem = frames.firstOrNull { it.id == id } ?: frames.first()

    fun milestoneIcon(isDaily: Boolean): ImageVector =
        if (isDaily) Icons.Rounded.AutoAwesome else Icons.Rounded.MilitaryTech
}
