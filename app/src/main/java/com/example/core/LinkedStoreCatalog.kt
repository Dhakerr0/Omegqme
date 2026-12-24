package com.example.core

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CountdownAmber
import com.example.ui.theme.StoreEpic
import com.example.ui.theme.StoreGog
import com.example.ui.theme.StoreNintendo
import com.example.ui.theme.StorePlayStation
import com.example.ui.theme.StoreSteam
import com.example.ui.theme.StoreXbox

data class LinkableGameStore(
    val id: String,
    val name: String,
    val shortName: String,
    val color: Color,
    val signInUrl: String,
    val freeGamesUrl: String,
    val platformKeywords: List<String>,
)

/**
 * Official store sign-in & free-game claim portals.
 * Uses the user's secure system browser session so omegame never asks for or stores store passwords.
 */
object LinkedStoreCatalog {
    val stores: List<LinkableGameStore> = listOf(
        LinkableGameStore(
            id = "steam",
            name = "Steam",
            shortName = "Steam",
            color = StoreSteam,
            signInUrl = "https://store.steampowered.com/login/",
            freeGamesUrl = "https://store.steampowered.com/search/?maxprice=free&specials=1",
            platformKeywords = listOf("steam"),
        ),
        LinkableGameStore(
            id = "epic",
            name = "Epic Games Store",
            shortName = "Epic",
            color = StoreEpic,
            signInUrl = "https://www.epicgames.com/id/login",
            freeGamesUrl = "https://store.epicgames.com/en-US/free-games",
            platformKeywords = listOf("epic"),
        ),
        LinkableGameStore(
            id = "gog",
            name = "GOG",
            shortName = "GOG",
            color = StoreGog,
            signInUrl = "https://www.gog.com/en/account",
            freeGamesUrl = "https://www.gog.com/#giveaway",
            platformKeywords = listOf("gog"),
        ),
        LinkableGameStore(
            id = "ubisoft",
            name = "Ubisoft Connect",
            shortName = "Ubisoft",
            color = Color(0xFF38BDF8),
            signInUrl = "https://connect.ubisoft.com/",
            freeGamesUrl = "https://store.ubisoft.com/free-games",
            platformKeywords = listOf("ubisoft", "uplay"),
        ),
        LinkableGameStore(
            id = "ea",
            name = "EA App",
            shortName = "EA App",
            color = Color(0xFFFF4747),
            signInUrl = "https://www.ea.com/login",
            freeGamesUrl = "https://www.ea.com/games/library/pc-download",
            platformKeywords = listOf("ea ", "origin"),
        ),
        LinkableGameStore(
            id = "battlenet",
            name = "Battle.net",
            shortName = "Battle.net",
            color = Color(0xFF00AEFF),
            signInUrl = "https://account.battle.net/",
            freeGamesUrl = "https://shop.battle.net/",
            platformKeywords = listOf("battle", "blizzard"),
        ),
        LinkableGameStore(
            id = "amazon",
            name = "Amazon Prime Gaming",
            shortName = "Amazon",
            color = CountdownAmber,
            signInUrl = "https://gaming.amazon.com/home",
            freeGamesUrl = "https://gaming.amazon.com/home",
            platformKeywords = listOf("amazon", "prime"),
        ),
        LinkableGameStore(
            id = "itch",
            name = "Itch.io",
            shortName = "Itch.io",
            color = Color(0xFFFA5C5C),
            signInUrl = "https://itch.io/login",
            freeGamesUrl = "https://itch.io/games/on-sale/free",
            platformKeywords = listOf("itch"),
        ),
        LinkableGameStore(
            id = "xbox",
            name = "Xbox Store",
            shortName = "Xbox",
            color = StoreXbox,
            signInUrl = "https://login.live.com/",
            freeGamesUrl = "https://www.xbox.com/en-US/games/free-to-play",
            platformKeywords = listOf("xbox"),
        ),
        LinkableGameStore(
            id = "playstation",
            name = "PlayStation Store",
            shortName = "PlayStation",
            color = StorePlayStation,
            signInUrl = "https://www.playstation.com/en-us/",
            freeGamesUrl = "https://store.playstation.com/en-us/pages/browse",
            platformKeywords = listOf("playstation", "ps4", "ps5"),
        ),
        LinkableGameStore(
            id = "nintendo",
            name = "Nintendo eShop",
            shortName = "Nintendo",
            color = StoreNintendo,
            signInUrl = "https://accounts.nintendo.com/",
            freeGamesUrl = "https://www.nintendo.com/us/store/games/",
            platformKeywords = listOf("nintendo", "switch"),
        ),
    )

    fun matchesLinkedStore(platformsText: String, linkedStoreIds: Set<String>): Boolean {
        val lower = platformsText.lowercase()
        return stores.any { store ->
            store.id in linkedStoreIds && store.platformKeywords.any { kw -> kw in lower }
        }
    }

    fun matchingStoreFor(platformsText: String): LinkableGameStore? {
        val lower = platformsText.lowercase()
        return stores.firstOrNull { store ->
            store.platformKeywords.any { kw -> kw in lower }
        }
    }
}
