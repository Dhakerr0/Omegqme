package com.example.data.model

import com.example.core.StoreCategory
import com.example.core.SubscriptionTag

data class GiveawayItem(
    val giveawayId: String,
    val title: String,
    val worthLabel: String,
    val worthUsd: Double,
    val thumbnail: String,
    val image: String,
    val description: String,
    val instructions: String,
    val openGiveawayUrl: String,
    val type: String,
    val platforms: String,
    val endDate: String,
    val usersCount: Int,
    val status: String,
)

data class DealItem(
    val gameId: String,
    val dealId: String,
    val storeId: String,
    val storeName: String,
    val title: String,
    val salePrice: Double,
    val normalPrice: Double,
    val savingsPct: Double,
    val dealRating: Double,
    val metacriticScore: Int,
    val steamRatingPct: Int,
    val steamRatingText: String,
    val steamRatingCount: Int,
    val steamAppId: String,
    val thumbUrl: String,
    val dealUrl: String,
    val releaseDateEpoch: Long,
    val cheapestEver: Double = salePrice,
)

data class StoreOffer(
    val storeId: String,
    val storeName: String,
    val category: StoreCategory,
    val priceUsd: Double,
    val retailPriceUsd: Double,
    val savingsPct: Double,
    val dealUrl: String,
    val isBestOffer: Boolean,
    val keyLauncherLabel: String? = null,
    val storeNote: String? = null,
)

data class PricePoint(
    val label: String,
    val priceUsd: Double,
    val isLowest: Boolean = false,
)

data class GameDetailBundle(
    val deal: DealItem,
    val cheapestEverUsd: Double,
    val cheapestEverDateEpoch: Long?,
    val directOffers: List<StoreOffer>,
    val resellerOffers: List<StoreOffer>,
    val subscriptionTags: List<SubscriptionTag>,
    val priceHistory: List<PricePoint>,
    val averageDiscountPct: Int,
    val unifiedScore: Int,
    val openCriticEstimate: Int,
    val isLiveLookup: Boolean,
)

data class AiSentimentResult(
    val pros: List<String>,
    val cons: List<String>,
    val recentSentiment: String,
    val verdict: String,
    val sentimentScore: Int,
)

data class WishlistEntry(
    val gameId: String,
    val title: String,
    val storeName: String,
    val platform: String,
    val salePrice: Double,
    val normalPrice: Double,
    val cheapestEver: Double,
    val savingsPct: Double,
    val metacriticScore: Int,
    val steamRatingPct: Int,
    val thumbUrl: String,
    val dealUrl: String,
    val personalNote: String,
    val updatedAtEpoch: Long,
)
