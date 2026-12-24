package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val accountNumber: Long? = null,
    val accountId: String? = null,
    val email: String? = null,
    val photoUrl: String? = null,
    val preferredRegion: String = "USD",
    val totalSavedUsd: Double = 0.0,
    val coinBalance: Long = 0L,
    val totalAdsWatched: Long = 0L,
    val dailyAdsWatched: Long = 0L,
    val lastAdDayKey: String = "",
    val claimedMilestones: List<String> = emptyList(),
    val unlockedItems: List<String> = listOf("badge_starter", "title_player", "frame_default"),
    val equippedBadgeId: String = "badge_starter",
    val equippedFrameId: String = "frame_default",
    val equippedTitle: String = "Player",
    val doubleCoinsUntilEpoch: Long = 0L,
    val spotlightUntilEpoch: Long = 0L,
    val aiBoostCredits: Long = 0L,
    val adFree: Boolean = false,
    val adFreePlan: String = "none",
    val adFreeUntilEpoch: Long = 0L,
    val activeThemeId: String = "mint",
    val unlockedThemes: List<String> = listOf("mint", "steel", "slate_light"),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CoinLedgerEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "ad_reward",
    val amount: Long = 0L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityPostDoc(
    @DocumentId val id: String = "",
    val gameId: String = "",
    val authorId: String = "",
    val authorName: String = "Player",
    val authorAccountId: String = "000000000",
    val platform: String = "PC",
    val tag: String = "LFG",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlayerCardDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val accountId: String = "000000000",
    val accountNumber: Long? = null,
    val preferredPlatform: String = "PC",
    val lookingForGameId: String = "",
    val lookingForGameTitle: String = "",
    val statusNote: String = "",
    val availableToPlay: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendshipDoc(
    @DocumentId val id: String = "",
    val participants: List<String> = emptyList(),
    val requesterId: String = "",
    val recipientId: String = "",
    val requesterName: String = "Player",
    val recipientName: String = "Player",
    val requesterAccountId: String = "000000000",
    val recipientAccountId: String = "000000000",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatRoomDoc(
    @DocumentId val id: String = "",
    val roomType: String = "group",
    val name: String = "",
    val description: String = "",
    val gameTag: String = "",
    @get:PropertyName("isPublic") @PropertyName("isPublic") val isPublic: Boolean = true,
    val memberIds: List<String> = emptyList(),
    val createdBy: String = "",
    val createdByName: String = "Player",
    val createdByAccountId: String = "000000000",
    val peerId: String = "",
    val peerName: String = "",
    val peerAccountId: String = "",
    val lastMessageText: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "Player",
    val senderAccountId: String = "000000000",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WishlistDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameId: String = "",
    val title: String = "",
    val storeName: String = "Steam",
    val platform: String = "PC",
    val salePrice: Double = 0.0,
    val normalPrice: Double = 0.0,
    val cheapestEver: Double = 0.0,
    val savingsPct: Double = 0.0,
    val metacriticScore: Int = 0,
    val steamRatingPct: Int = 0,
    val thumbUrl: String? = null,
    val dealUrl: String? = null,
    val personalNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PriceAlertDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameId: String = "",
    val gameTitle: String = "",
    val targetPriceUsd: Double = 0.0,
    val minDiscountPercent: Int = 50,
    val notifyOnFree: Boolean = true,
    val enabled: Boolean = true,
    val lastTriggeredAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClaimedGiveawayDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val giveawayId: String = "",
    val title: String = "",
    val platforms: String = "PC",
    val type: String = "Game",
    val worthUsd: Double = 0.0,
    val claimUrl: String = "",
    val thumbnail: String? = null,
    @ServerTimestamp val claimedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AiSummaryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameId: String = "",
    val pros: List<String> = emptyList(),
    val cons: List<String> = emptyList(),
    val recentSentiment: String = "",
    val verdict: String = "",
    val sentimentScore: Int = 0,
    @ServerTimestamp val generatedAt: Timestamp? = null,
)
