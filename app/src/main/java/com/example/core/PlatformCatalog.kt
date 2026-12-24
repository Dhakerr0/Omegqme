package com.example.core

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CountdownAmber
import com.example.ui.theme.ElectricEmerald
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.StoreAppStore
import com.example.ui.theme.StoreEpic
import com.example.ui.theme.StoreGog
import com.example.ui.theme.StoreGooglePlay
import com.example.ui.theme.StoreNintendo
import com.example.ui.theme.StorePlayStation
import com.example.ui.theme.StoreSteam
import com.example.ui.theme.StoreXbox
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

enum class RegionCurrency(
    val code: String,
    val symbol: String,
    val label: String,
    val usdMultiplier: Double,
    val regionalPurchasingFactor: Double,
) {
    USD("USD", "$", "US Dollar", 1.0, 1.0),
    EUR("EUR", "€", "Euro (EU)", 0.92, 0.97),
    GBP("GBP", "£", "British Pound", 0.79, 0.94),
    INR("INR", "₹", "Indian Rupee", 84.5, 0.56);

    fun formatPrice(usdAmount: Double, applyRegionalFactor: Boolean = false): String {
        if (usdAmount <= 0.009) return "FREE"
        val converted = usdAmount * usdMultiplier * (if (applyRegionalFactor) regionalPurchasingFactor else 1.0)
        return when (this) {
            INR -> "$symbol${String.format(Locale.US, "%.0f", converted)}"
            else -> "$symbol${String.format(Locale.US, "%.2f", converted)}"
        }
    }

    companion object {
        fun fromCode(raw: String?): RegionCurrency =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: USD
    }
}

enum class StoreCategory(val label: String, val shortLabel: String) {
    PC_OFFICIAL("PC Official Launchers & Stores", "PC Official"),
    AUTHORIZED_RESELLER("Authorized PC Key Retailers", "Key Resellers"),
    CONSOLE("Console Storefronts", "Console"),
    MOBILE("Mobile Storefronts & App Markets", "Mobile"),
    SUBSCRIPTION_CLOUD("Subscriptions & Cloud Gaming", "Subs & Cloud"),
}

data class StorefrontInfo(
    val id: String,
    val name: String,
    val shortName: String,
    val color: Color,
    val category: StoreCategory,
    val cheapSharkId: String? = null,
    val note: String? = null,
    val searchUrlTemplate: String? = null,
)

data class SubscriptionTag(
    val id: String,
    val serviceName: String,
    val tierLabel: String,
    val badgeColor: Color,
    val accessType: String, // "Included" | "Check Catalog" | "Cloud Ready"
    val officialUrl: String,
)

object PlatformCatalog {
    // 1. PC Official Launchers & Stores
    val pcOfficialStores = listOf(
        StorefrontInfo(
            "steam", "Steam", "Steam", StoreSteam, StoreCategory.PC_OFFICIAL,
            cheapSharkId = "1",
            searchUrlTemplate = "https://store.steampowered.com/search/?term=%s",
        ),
        StorefrontInfo(
            "epic", "Epic Games Store", "Epic", StoreEpic, StoreCategory.PC_OFFICIAL,
            cheapSharkId = "25",
            searchUrlTemplate = "https://store.epicgames.com/en-US/browse?q=%s",
        ),
        StorefrontInfo(
            "gog", "GOG", "GOG", StoreGog, StoreCategory.PC_OFFICIAL,
            cheapSharkId = "7",
            note = "DRM-Free",
            searchUrlTemplate = "https://www.gog.com/en/games?query=%s",
        ),
        StorefrontInfo(
            "ubisoft", "Ubisoft Connect", "Ubisoft", SignalCyan, StoreCategory.PC_OFFICIAL,
            cheapSharkId = "13",
            searchUrlTemplate = "https://store.ubisoft.com/search?q=%s",
        ),
        StorefrontInfo(
            "ea", "EA App", "EA App", Color(0xFFFF4747), StoreCategory.PC_OFFICIAL,
            cheapSharkId = "8",
            searchUrlTemplate = "https://www.ea.com/games/library/pc-download",
        ),
        StorefrontInfo(
            "battlenet", "Battle.net", "Battle.net", Color(0xFF00AEFF), StoreCategory.PC_OFFICIAL,
            cheapSharkId = "31",
            searchUrlTemplate = "https://shop.battle.net/en-us/search?q=%s",
        ),
        StorefrontInfo(
            "xboxpc", "Xbox App for PC", "Xbox PC", StoreXbox, StoreCategory.PC_OFFICIAL,
            note = "Microsoft Store",
            searchUrlTemplate = "https://www.xbox.com/en-US/search?q=%s",
        ),
        StorefrontInfo(
            "amazon", "Amazon Games", "Amazon", CountdownAmber, StoreCategory.PC_OFFICIAL,
            note = "Prime Drops",
            searchUrlTemplate = "https://gaming.amazon.com/home",
        ),
        StorefrontInfo(
            "itch", "Itch.io", "Itch.io", Color(0xFFFA5C5C), StoreCategory.PC_OFFICIAL,
            note = "Indie & DRM-Free",
            searchUrlTemplate = "https://itch.io/search?q=%s",
        ),
        StorefrontInfo(
            "legacy", "Legacy Games", "Legacy", Color(0xFFC084FC), StoreCategory.PC_OFFICIAL,
            note = "Casual & Bundles",
            searchUrlTemplate = "https://legacygames.com/?s=%s",
        ),
    )

    // 2. Authorized PC Key Retailers (legitimate resellers ONLY — zero gray-market sites)
    val authorizedResellers = listOf(
        StorefrontInfo(
            "humble", "Humble Store", "Humble", Color(0xFFCC2929), StoreCategory.AUTHORIZED_RESELLER,
            cheapSharkId = "11",
            note = "Choice Bundles",
            searchUrlTemplate = "https://www.humblebundle.com/store/search?search=%s",
        ),
        StorefrontInfo(
            "gmg", "Green Man Gaming", "GMG", ElectricEmerald, StoreCategory.AUTHORIZED_RESELLER,
            cheapSharkId = "3",
            note = "Official Keys",
            searchUrlTemplate = "https://www.greenmangaming.com/search?query=%s",
        ),
        StorefrontInfo(
            "fanatical", "Fanatical", "Fanatical", CountdownAmber, StoreCategory.AUTHORIZED_RESELLER,
            cheapSharkId = "15",
            note = "Includes Bundles",
            searchUrlTemplate = "https://www.fanatical.com/en/search?search=%s",
        ),
        StorefrontInfo(
            "gamesplanet", "Gamesplanet", "Gamesplanet", Color(0xFF38BDF8), StoreCategory.AUTHORIZED_RESELLER,
            cheapSharkId = "27",
            note = "EU/UK/US Official",
            searchUrlTemplate = "https://us.gamesplanet.com/search?query=%s",
        ),
        StorefrontInfo(
            "gamersgate", "GamersGate", "GamersGate", Color(0xFF93C5FD), StoreCategory.AUTHORIZED_RESELLER,
            cheapSharkId = "2",
            note = "Official Keys",
            searchUrlTemplate = "https://www.gamersgate.com/games/?query=%s",
        ),
        StorefrontInfo(
            "voidu", "Voidu", "Voidu", Color(0xFFA78BFA), StoreCategory.AUTHORIZED_RESELLER,
            cheapSharkId = "24",
            note = "Official Keys",
            searchUrlTemplate = "https://www.voidu.com/en/search?q=%s",
        ),
        StorefrontInfo(
            "indiegala", "IndieGala", "IndieGala", Color(0xFFF43F5E), StoreCategory.AUTHORIZED_RESELLER,
            cheapSharkId = "30",
            note = "Indie & Bundles",
            searchUrlTemplate = "https://www.indiegala.com/store/search?query=%s",
        ),
    )

    // 3. Console Storefronts
    val consoleStores = listOf(
        StorefrontInfo(
            "ps", "PlayStation Store", "PS4 / PS5", StorePlayStation, StoreCategory.CONSOLE,
            note = "PS4 / PS5",
            searchUrlTemplate = "https://store.playstation.com/en-us/search/%s",
        ),
        StorefrontInfo(
            "xbox", "Xbox Store", "Xbox", StoreXbox, StoreCategory.CONSOLE,
            note = "One / Series X|S",
            searchUrlTemplate = "https://www.xbox.com/en-US/search?q=%s",
        ),
        StorefrontInfo(
            "switch", "Nintendo eShop", "Switch / 2", StoreNintendo, StoreCategory.CONSOLE,
            note = "Switch / Switch 2",
            searchUrlTemplate = "https://www.nintendo.com/us/search/#q=%s",
        ),
    )

    // 4. Mobile Storefronts & App Markets
    val mobileStores = listOf(
        StorefrontInfo(
            "gplay", "Google Play Store", "Play Store", StoreGooglePlay, StoreCategory.MOBILE,
            note = "Android",
            searchUrlTemplate = "https://play.google.com/store/search?q=%s&c=apps",
        ),
        StorefrontInfo(
            "appstore", "Apple App Store", "App Store", StoreAppStore, StoreCategory.MOBILE,
            note = "iOS / iPadOS / macOS",
            searchUrlTemplate = "https://apps.apple.com/us/search?term=%s",
        ),
        StorefrontInfo(
            "galaxy", "Samsung Galaxy Store", "Galaxy Store", Color(0xFF6366F1), StoreCategory.MOBILE,
            note = "Samsung Devices",
            searchUrlTemplate = "https://galaxystore.samsung.com/",
        ),
        StorefrontInfo(
            "appgallery", "Huawei AppGallery", "AppGallery", Color(0xFFF97316), StoreCategory.MOBILE,
            note = "HarmonyOS / Android",
            searchUrlTemplate = "https://appgallery.huawei.com/",
        ),
    )

    // 5. Subscription & Cloud Gaming Catalogs
    val subscriptionCatalogs = listOf(
        StorefrontInfo(
            "gamepass", "Xbox Game Pass", "Game Pass", StoreXbox, StoreCategory.SUBSCRIPTION_CLOUD,
            note = "Ultimate / PC / Core",
            searchUrlTemplate = "https://www.xbox.com/en-US/xbox-game-pass/games",
        ),
        StorefrontInfo(
            "psplus", "PlayStation Plus", "PS Plus", StorePlayStation, StoreCategory.SUBSCRIPTION_CLOUD,
            note = "Extra / Premium / Essential",
            searchUrlTemplate = "https://www.playstation.com/en-us/ps-plus/games/",
        ),
        StorefrontInfo(
            "eaplay", "EA Play", "EA Play", Color(0xFFFF4747), StoreCategory.SUBSCRIPTION_CLOUD,
            note = "Standard / Pro",
            searchUrlTemplate = "https://www.ea.com/ea-play/games",
        ),
        StorefrontInfo(
            "ubisoftplus", "Ubisoft+", "Ubisoft+", SignalCyan, StoreCategory.SUBSCRIPTION_CLOUD,
            note = "Classics / Premium",
            searchUrlTemplate = "https://store.ubisoft.com/us/ubisoftplus/games",
        ),
        StorefrontInfo(
            "gfn", "GeForce NOW", "GeForce NOW", ElectricEmerald, StoreCategory.SUBSCRIPTION_CLOUD,
            note = "Cloud Ready",
            searchUrlTemplate = "https://www.nvidia.com/en-us/geforce-now/games/",
        ),
        StorefrontInfo(
            "luna", "Amazon Luna", "Luna", CountdownAmber, StoreCategory.SUBSCRIPTION_CLOUD,
            note = "Cloud Gaming",
            searchUrlTemplate = "https://luna.amazon.com/claims/home",
        ),
        StorefrontInfo(
            "applearcade", "Apple Arcade", "Apple Arcade", StoreAppStore, StoreCategory.SUBSCRIPTION_CLOUD,
            note = "iOS / macOS",
            searchUrlTemplate = "https://www.apple.com/apple-arcade/",
        ),
        StorefrontInfo(
            "playpass", "Google Play Pass", "Play Pass", StoreGooglePlay, StoreCategory.SUBSCRIPTION_CLOUD,
            note = "Android",
            searchUrlTemplate = "https://play.google.com/about/play-pass/",
        ),
    )

    val allStorefronts: List<StorefrontInfo> =
        pcOfficialStores + authorizedResellers + consoleStores + mobileStores + subscriptionCatalogs

    // Allowlisted CheapShark storeIDs ONLY (authorized direct stores + legitimate key resellers)
    private val directCheapSharkIds = setOf("1", "7", "8", "13", "25", "31")
    private val authorizedResellerCheapSharkIds = setOf("2", "3", "11", "15", "21", "23", "24", "27", "29", "30", "33", "34", "35")

    private val cheapSharkNames = mapOf(
        "1" to "Steam",
        "2" to "GamersGate",
        "3" to "Green Man Gaming",
        "7" to "GOG",
        "8" to "EA App",
        "11" to "Humble Store",
        "13" to "Ubisoft Connect",
        "15" to "Fanatical",
        "21" to "WinGameStore",
        "23" to "GameBillet",
        "24" to "Voidu",
        "25" to "Epic Games Store",
        "27" to "Gamesplanet",
        "29" to "2Game",
        "30" to "IndieGala",
        "31" to "Battle.net",
        "33" to "DLGamer",
        "34" to "Noctre",
        "35" to "DreamGame",
    )

    fun isAllowedAuthorizedStore(storeId: String): Boolean =
        storeId in directCheapSharkIds || storeId in authorizedResellerCheapSharkIds

    fun categoryForCheapSharkStore(storeId: String): StoreCategory =
        if (storeId in directCheapSharkIds) StoreCategory.PC_OFFICIAL else StoreCategory.AUTHORIZED_RESELLER

    fun storeNameForId(storeId: String): String = cheapSharkNames[storeId] ?: "Authorized Store"

    fun storeNoteForId(storeId: String): String? = when (storeId) {
        "7" -> "DRM-Free"
        "11" -> "Choice / Bundles"
        "15" -> "Official Bundles"
        "30" -> "Indie / Bundles"
        else -> null
    }

    fun inferLauncherKeyLabel(
        storeId: String,
        steamAppId: String,
        availableDirectStoreIds: Set<String>,
        title: String,
    ): String? {
        if (storeId in directCheapSharkIds) return null
        val t = title.lowercase()
        return when {
            steamAppId.isNotBlank() || "1" in availableDirectStoreIds -> "Steam Key"
            "13" in availableDirectStoreIds || anyKeyword(t, "assassin's creed", "far cry", "rainbow six", "tom clancy", "watch dogs", "anno ") -> "Ubisoft Connect Key"
            "8" in availableDirectStoreIds || anyKeyword(t, "ea sports", "battlefield", "mass effect", "dragon age", "star wars jedi", "need for speed", "the sims") -> "EA App Key"
            "31" in availableDirectStoreIds || anyKeyword(t, "diablo", "warcraft", "overwatch", "starcraft") -> "Battle.net Key"
            "25" in availableDirectStoreIds -> "Epic Key"
            "7" in availableDirectStoreIds -> "GOG Key"
            else -> "Official PC Key"
        }
    }

    fun detectSubscriptionTags(
        title: String,
        availableDirectStoreIds: Set<String>,
        steamAppId: String,
    ): List<SubscriptionTag> {
        val t = title.lowercase()
        val tags = mutableListOf<SubscriptionTag>()

        val isEa = "8" in availableDirectStoreIds || anyKeyword(
            t, "battlefield", "ea sports", "fifa", "madden", "mass effect", "dragon age",
            "dead space", "star wars jedi", "titanfall", "need for speed", "it takes two",
            "apex legends", "sims", "f1 ", "mirrors edge",
        )
        val isUbisoft = "13" in availableDirectStoreIds || anyKeyword(
            t, "assassin's creed", "far cry", "rainbow six", "tom clancy", "ghost recon",
            "the division", "watch dogs", "for honor", "anno ", "rayman", "prince of persia",
            "the crew", "avatar: frontiers", "skull and bones",
        )
        val isXboxFirstParty = anyKeyword(
            t, "halo", "forza", "gears", "starfield", "doom", "elder scrolls", "skyrim",
            "fallout", "wolfenstein", "dishonored", "sea of thieves", "hi-fi rush",
            "psychonauts", "minecraft", "age of empires", "flight simulator", "avowed",
            "indiana jones", "state of decay", "ori ", "hellblade",
        )
        val isPsNotable = anyKeyword(
            t, "god of war", "spider-man", "horizon", "the last of us", "ghost of tsushima",
            "returnal", "ratchet", "uncharted", "days gone", "bloodborne", "death stranding",
        )
        val isMobileSub = anyKeyword(
            t, "stardew", "dead cells", "slay the spire", "balatro", "vampire survivors",
            "monument valley", "mini motorways", "gris", "limbo", "inside",
        )

        if (isEa) {
            tags.add(
                SubscriptionTag(
                    "eaplay", "EA Play / Pro", "Includes PC & Console Vault",
                    Color(0xFFFF4747), "Check Tier", "https://www.ea.com/ea-play/games",
                ),
            )
            tags.add(
                SubscriptionTag(
                    "gamepass_ea", "Xbox Game Pass", "Ultimate / PC includes EA Play",
                    StoreXbox, "Check Tier", "https://www.xbox.com/en-US/xbox-game-pass/games",
                ),
            )
        }
        if (isUbisoft) {
            tags.add(
                SubscriptionTag(
                    "ubisoftplus", "Ubisoft+", "Classics / Premium Catalog",
                    SignalCyan, "Check Tier", "https://store.ubisoft.com/us/ubisoftplus/games",
                ),
            )
            tags.add(
                SubscriptionTag(
                    "psplus_ubi", "PlayStation Plus", "Extra includes Ubisoft+ Classics",
                    StorePlayStation, "Check Tier", "https://www.playstation.com/en-us/ps-plus/games/",
                ),
            )
        }
        if (isXboxFirstParty) {
            tags.add(
                SubscriptionTag(
                    "gamepass", "Xbox Game Pass", "Ultimate / PC / Core",
                    StoreXbox, "Check Catalog", "https://www.xbox.com/en-US/xbox-game-pass/games",
                ),
            )
        }
        if (isPsNotable) {
            tags.add(
                SubscriptionTag(
                    "psplus", "PlayStation Plus", "Extra / Premium / Essential",
                    StorePlayStation, "Check Catalog", "https://www.playstation.com/en-us/ps-plus/games/",
                ),
            )
        }
        if (isMobileSub) {
            tags.add(
                SubscriptionTag(
                    "mobile_subs", "Apple Arcade / Play Pass", "Mobile Subscription Catalog",
                    StoreGooglePlay, "Check Mobile", "https://play.google.com/about/play-pass/",
                ),
            )
        }
        if (steamAppId.isNotBlank() || "1" in availableDirectStoreIds || "25" in availableDirectStoreIds) {
            tags.add(
                SubscriptionTag(
                    "gfn", "GeForce NOW / Luna", "Cloud Streaming Compatibility",
                    ElectricEmerald, "Verify Library", "https://www.nvidia.com/en-us/geforce-now/games/",
                ),
            )
        }
        return tags
    }

    private fun anyKeyword(text: String, vararg keywords: String): Boolean =
        keywords.any { it in text }

    fun storeColorForName(name: String): Color {
        val lower = name.lowercase()
        return when {
            "steam" in lower -> StoreSteam
            "epic" in lower -> StoreEpic
            "gog" in lower -> StoreGog
            "ubisoft" in lower || "uplay" in lower -> SignalCyan
            "ea " in lower || "origin" in lower -> Color(0xFFFF4747)
            "battle" in lower || "blizzard" in lower -> Color(0xFF00AEFF)
            "itch" in lower -> Color(0xFFFA5C5C)
            "amazon" in lower || "luna" in lower -> CountdownAmber
            "humble" in lower -> Color(0xFFCC2929)
            "green man" in lower || "gmg" in lower -> ElectricEmerald
            "fanatical" in lower -> CountdownAmber
            "gamesplanet" in lower -> SignalCyan
            "gamersgate" in lower -> Color(0xFF93C5FD)
            "voidu" in lower -> Color(0xFFA78BFA)
            "indiegala" in lower -> Color(0xFFF43F5E)
            "playstation" in lower || "ps4" in lower || "ps5" in lower || "ps plus" in lower -> StorePlayStation
            "xbox" in lower || "game pass" in lower -> StoreXbox
            "nintendo" in lower || "switch" in lower || "eshop" in lower -> StoreNintendo
            "android" in lower || "google play" in lower || "play pass" in lower -> StoreGooglePlay
            "galaxy" in lower -> Color(0xFF6366F1)
            "huawei" in lower || "appgallery" in lower -> Color(0xFFF97316)
            "ios" in lower || "apple" in lower || "app store" in lower -> StoreAppStore
            else -> StoreSteam
        }
    }

    fun buildRedirectDealUrl(dealId: String): String =
        "https://www.cheapshark.com/redirect?dealID=$dealId"

    fun buildStoreSearchUrl(store: StorefrontInfo, gameTitle: String): String {
        val template = store.searchUrlTemplate ?: return "https://www.cheapshark.com/"
        return if ("%s" in template) {
            val encoded = try {
                URLEncoder.encode(gameTitle, StandardCharsets.UTF_8.toString())
            } catch (_: Exception) {
                gameTitle.replace(" ", "+")
            }
            template.format(encoded)
        } else {
            template
        }
    }
}
