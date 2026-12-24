package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.local.CachedWishlistEntity
import com.example.data.local.LootPulseDao
import com.example.data.model.AiSentimentResult
import com.example.data.model.AiSummaryDoc
import com.example.data.model.ClaimedGiveawayDoc
import com.example.data.model.CoinLedgerEntryDoc
import com.example.data.model.DealItem
import com.example.data.model.GiveawayItem
import com.example.data.model.PriceAlertDoc
import com.example.data.model.UserProfileDoc
import com.example.data.model.WishlistDoc
import com.example.data.model.WishlistEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.example.ui.theme.AdMilestone
import com.example.ui.theme.CosmeticKind
import com.example.ui.theme.CrateOutcome
import com.example.ui.theme.StoreCatalog
import com.example.ui.theme.StoreCosmeticItem
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserSyncRepository(
    private val db: FirebaseFirestore,
    private val dao: LootPulseDao,
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "item_0" }
    }

    private fun formatSequentialAccountId(accountNumber: Long): String {
        val safe = accountNumber.coerceAtLeast(0L)
        return safe.toString().padStart(9, '0')
    }

    suspend fun ensureUserProfile(): Result<UserProfileDoc> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val counterRef = db.collection("counters").document("accounts")
            val user = auth.currentUser
            val resolvedProfile = db.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                val existingDoc = if (snap.exists()) {
                    snap.toObject(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ) ?: UserProfileDoc(userId = uid)
                } else {
                    null
                }

                val hasValidSequential = existingDoc != null &&
                    existingDoc.accountNumber != null &&
                    existingDoc.accountNumber >= 0L &&
                    existingDoc.accountId?.matches(Regex("^[0-9]{9,18}$")) == true

                if (hasValidSequential && existingDoc != null) {
                    return@runTransaction existingDoc
                }

                val counterSnap = transaction.get(counterRef)
                val assignedNumber: Long
                if (!counterSnap.exists()) {
                    assignedNumber = 0L
                    transaction.set(
                        counterRef,
                        mapOf(
                            "nextNumber" to 1L,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    val currentNext = (counterSnap.getLong("nextNumber") ?: 1L).coerceAtLeast(1L)
                    assignedNumber = currentNext
                    transaction.update(
                        counterRef,
                        mapOf(
                            "nextNumber" to (currentNext + 1L),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }

                val sequentialId = formatSequentialAccountId(assignedNumber)
                if (existingDoc != null) {
                    transaction.update(
                        docRef,
                        mapOf(
                            "accountNumber" to assignedNumber,
                            "accountId" to sequentialId,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    existingDoc.copy(
                        accountNumber = assignedNumber,
                        accountId = sequentialId,
                    )
                } else {
                    val displayName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "omegame Player").take(100)
                    val email = user?.email?.takeIf { it.isNotBlank() }?.take(254)
                    val photoUrl = user?.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(1000)
                    val payload = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "displayName" to displayName,
                        "accountNumber" to assignedNumber,
                        "accountId" to sequentialId,
                        "email" to email,
                        "photoUrl" to photoUrl,
                        "preferredRegion" to "USD",
                        "totalSavedUsd" to 0.0,
                        "coinBalance" to 0L,
                        "totalAdsWatched" to 0L,
                        "dailyAdsWatched" to 0L,
                        "lastAdDayKey" to "",
                        "claimedMilestones" to emptyList<String>(),
                        "unlockedItems" to StoreCatalog.FREE_ITEM_IDS.toList(),
                        "equippedBadgeId" to "badge_starter",
                        "equippedFrameId" to "frame_default",
                        "equippedTitle" to "Player",
                        "doubleCoinsUntilEpoch" to 0L,
                        "spotlightUntilEpoch" to 0L,
                        "aiBoostCredits" to 0L,
                        "adFree" to false,
                        "adFreePlan" to "none",
                        "adFreeUntilEpoch" to 0L,
                        "activeThemeId" to "mint",
                        "unlockedThemes" to listOf("mint", "steel", "slate_light"),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    transaction.set(docRef, payload)
                    UserProfileDoc(
                        userId = uid,
                        displayName = displayName,
                        accountNumber = assignedNumber,
                        accountId = sequentialId,
                        email = email,
                        photoUrl = photoUrl,
                        preferredRegion = "USD",
                        totalSavedUsd = 0.0,
                        coinBalance = 0L,
                        totalAdsWatched = 0L,
                        dailyAdsWatched = 0L,
                        lastAdDayKey = "",
                        claimedMilestones = emptyList(),
                        unlockedItems = StoreCatalog.FREE_ITEM_IDS.toList(),
                        equippedBadgeId = "badge_starter",
                        equippedFrameId = "frame_default",
                        equippedTitle = "Player",
                        doubleCoinsUntilEpoch = 0L,
                        spotlightUntilEpoch = 0L,
                        aiBoostCredits = 0L,
                        adFree = false,
                        adFreePlan = "none",
                        adFreeUntilEpoch = 0L,
                        activeThemeId = "mint",
                        unlockedThemes = listOf("mint", "steel", "slate_light"),
                    )
                }
            }.await()
            Result.success(resolvedProfile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    suspend fun updateRegionPreference(regionCode: String): Result<Unit> {
        val safeRegion = if (regionCode in listOf("USD", "EUR", "GBP", "INR")) regionCode else "USD"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "preferredRegion" to safeRegion,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val clean = newName.trim().take(100)
        if (clean.isBlank()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "displayName" to clean,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeCoinLedger(): Flow<List<CoinLedgerEntryDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/coinLedger"
        emitAll(
            db.collection("users").document(uid).collection("coinLedger")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CoinLedgerEntryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    private fun readLongSafe(snap: DocumentSnapshot, field: String): Long =
        (snap.get(field) as? Number)?.toLong() ?: 0L

    suspend fun awardAdRewardCoins(
        baseAmount: Long = StoreCatalog.BASE_AD_REWARD_COINS,
        adLabel: String = "Watched sponsored ad",
    ): Result<Pair<Long, Long>> {
        val safeBase = baseAmount.coerceIn(1L, 250L)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val preSnap = userRef.get().await()
            if (!preSnap.exists()) {
                ensureUserProfile().getOrThrow()
            }
            val ledgerRef = userRef.collection("coinLedger").document()
            val nowMs = System.currentTimeMillis()
            val todayKey = StoreCatalog.todayKey(nowMs)
            val resultPair = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Profile is still syncing. Please try again in a moment.")
                }
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                val currentAds = readLongSafe(snap, "totalAdsWatched").coerceAtLeast(0L)
                val lastDay = snap.getString("lastAdDayKey").orEmpty()
                val prevDailyAds = if (lastDay == todayKey) readLongSafe(snap, "dailyAdsWatched").coerceAtLeast(0L) else 0L
                val prevClaimed = (snap.get("claimedMilestones") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?: emptyList()
                val nextClaimed = if (lastDay == todayKey) {
                    prevClaimed
                } else {
                    prevClaimed.filterNot { it.startsWith("daily_") }
                }.take(50)

                val doubleUntil = readLongSafe(snap, "doubleCoinsUntilEpoch")
                val isDoubleActive = doubleUntil > nowMs
                val earned = if (isDoubleActive) safeBase * 2L else safeBase
                val updated = (currentCoins + earned).coerceAtMost(10_000_000L)
                val label = if (isDoubleActive) "$adLabel (2x Boost +$earned)" else "$adLabel (+$earned)"

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to updated,
                        "totalAdsWatched" to (currentAds + 1L).coerceAtMost(1_000_000L),
                        "dailyAdsWatched" to (prevDailyAds + 1L).coerceAtMost(10_000L),
                        "lastAdDayKey" to todayKey,
                        "claimedMilestones" to nextClaimed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "ad_reward",
                        "amount" to earned,
                        "description" to label.take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                updated to earned
            }.await()
            Result.success(resultPair)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimAdMilestone(milestone: AdMilestone): Result<Long> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("coinLedger").document()
            val todayKey = StoreCatalog.todayKey()
            val reward = milestone.rewardCoins.coerceIn(1L, 1000L)
            val newBalance = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("Profile is still syncing.")
                val lastDay = snap.getString("lastAdDayKey").orEmpty()
                val dailyAds = if (lastDay == todayKey) readLongSafe(snap, "dailyAdsWatched").coerceAtLeast(0L) else 0L
                val totalAds = readLongSafe(snap, "totalAdsWatched").coerceAtLeast(0L)
                val claimed = (snap.get("claimedMilestones") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.let { list -> if (lastDay == todayKey) list else list.filterNot { it.startsWith("daily_") } }
                    ?.toMutableList()
                    ?: mutableListOf()

                if (milestone.id in claimed) {
                    throw IllegalStateException("Already claimed!")
                }
                val progress = if (milestone.isDaily) dailyAds else totalAds
                if (progress < milestone.requiredAds) {
                    throw IllegalStateException("Watch ${milestone.requiredAds - progress} more ads to unlock this reward.")
                }
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                val updated = (currentCoins + reward).coerceAtMost(10_000_000L)
                claimed.add(milestone.id)
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to updated,
                        "lastAdDayKey" to todayKey,
                        "dailyAdsWatched" to dailyAds,
                        "claimedMilestones" to claimed.distinct().take(50),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "milestone_bonus",
                        "amount" to reward,
                        "description" to "Milestone bonus: ${milestone.label}".take(200),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                updated
            }.await()
            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseDoubleCoinsBoost(
        cost: Long = StoreCatalog.DOUBLE_BOOST_COST,
        hours: Int = StoreCatalog.DOUBLE_BOOST_HOURS,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("coinLedger").document()
            val durationMs = hours.toLong().coerceAtLeast(1L) * 60L * 60L * 1000L
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("Profile is still syncing.")
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                if (currentCoins < cost) {
                    throw IllegalStateException("Need ${cost - currentCoins} more coins — watch an ad first.")
                }
                val baseUntil = readLongSafe(snap, "doubleCoinsUntilEpoch").coerceAtLeast(System.currentTimeMillis())
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentCoins - cost),
                        "doubleCoinsUntilEpoch" to (baseUntil + durationMs),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "store_purchase",
                        "amount" to -cost,
                        "description" to "2x Coin Boost (${hours}h)",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseSpotlightPin(
        cost: Long = StoreCatalog.SPOTLIGHT_COST,
        days: Int = StoreCatalog.SPOTLIGHT_DAYS,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("coinLedger").document()
            val durationMs = days.toLong().coerceAtLeast(1L) * 24L * 60L * 60L * 1000L
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("Profile is still syncing.")
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                if (currentCoins < cost) {
                    throw IllegalStateException("Need ${cost - currentCoins} more coins — watch an ad first.")
                }
                val baseUntil = readLongSafe(snap, "spotlightUntilEpoch").coerceAtLeast(System.currentTimeMillis())
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentCoins - cost),
                        "spotlightUntilEpoch" to (baseUntil + durationMs),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "store_purchase",
                        "amount" to -cost,
                        "description" to "Spotlight Pin ($days days)",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseAiBoostPack(
        cost: Long = StoreCatalog.AI_BOOST_PACK_COST,
        tickets: Long = StoreCatalog.AI_BOOST_PACK_AMOUNT,
    ): Result<Long> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("coinLedger").document()
            val nextTickets = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("Profile is still syncing.")
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                if (currentCoins < cost) {
                    throw IllegalStateException("Need ${cost - currentCoins} more coins — watch an ad first.")
                }
                val currentTickets = readLongSafe(snap, "aiBoostCredits").coerceAtLeast(0L)
                val updatedTickets = (currentTickets + tickets).coerceAtMost(10_000L)
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentCoins - cost),
                        "aiBoostCredits" to updatedTickets,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "store_purchase",
                        "amount" to -cost,
                        "description" to "AI Squad Boost Pack (x$tickets)",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                updatedTickets
            }.await()
            Result.success(nextTickets)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun openMysteryCrate(cost: Long = StoreCatalog.MYSTERY_CRATE_COST): Result<CrateOutcome> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val spendLedgerRef = userRef.collection("coinLedger").document()
            val rewardLedgerRef = userRef.collection("coinLedger").document()
            val outcome = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("Profile is still syncing.")
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                if (currentCoins < cost) {
                    throw IllegalStateException("Need ${cost - currentCoins} more coins to open a Mystery Crate.")
                }
                val unlocked = (snap.get("unlockedItems") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toMutableSet()
                    ?: StoreCatalog.FREE_ITEM_IDS.toMutableSet()
                unlocked.addAll(StoreCatalog.FREE_ITEM_IDS)
                val lockedCosmetics = StoreCatalog.allCosmetics.filter { it.id !in unlocked }
                val currentTickets = readLongSafe(snap, "aiBoostCredits").coerceAtLeast(0L)

                val roll = Random.nextInt(100)
                val prize = when {
                    roll < 12 -> CrateOutcome(
                        title = "JACKPOT +180 Coins!",
                        subtitle = "Rare coin surge added to your wallet.",
                        coinBonus = 180L,
                    )
                    roll < 38 && lockedCosmetics.isNotEmpty() -> {
                        val picked = lockedCosmetics[Random.nextInt(lockedCosmetics.size)]
                        CrateOutcome(
                            title = "Unlocked: ${picked.name}",
                            subtitle = "New ${picked.kind.name.lowercase()} added to Cosmetics!",
                            unlockedItemId = picked.id,
                        )
                    }
                    roll < 62 -> CrateOutcome(
                        title = "+100 Bonus Coins",
                        subtitle = "Net +${100L - cost} coins profit!",
                        coinBonus = 100L,
                    )
                    roll < 82 -> CrateOutcome(
                        title = "+2 AI Squad Tickets",
                        subtitle = "Added to your priority AI matching credits.",
                        aiBoostBonus = 2L,
                    )
                    else -> CrateOutcome(
                        title = "+40 Coins Refund",
                        subtitle = "Try another crate or watch an ad for more.",
                        coinBonus = 40L,
                    )
                }

                val nextCoins = (currentCoins - cost + prize.coinBonus).coerceIn(0L, 10_000_000L)
                val updates = mutableMapOf<String, Any>(
                    "coinBalance" to nextCoins,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (prize.unlockedItemId != null) {
                    unlocked.add(prize.unlockedItemId)
                    updates["unlockedItems"] = unlocked.toList().take(100)
                }
                if (prize.aiBoostBonus > 0L) {
                    updates["aiBoostCredits"] = (currentTickets + prize.aiBoostBonus).coerceAtMost(10_000L)
                }
                tx.update(userRef, updates)
                tx.set(
                    spendLedgerRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "store_purchase",
                        "amount" to -cost,
                        "description" to "Opened Mystery Loot Crate",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (prize.coinBonus > 0L) {
                    tx.set(
                        rewardLedgerRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "crate_reward",
                            "amount" to prize.coinBonus,
                            "description" to "Mystery Crate: ${prize.title}".take(200),
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                prize
            }.await()
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unlockOrEquipCosmetic(item: StoreCosmeticItem): Result<Boolean> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("coinLedger").document()
            val newlyUnlocked = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) throw IllegalStateException("Profile is still syncing.")
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                val unlocked = (snap.get("unlockedItems") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toMutableSet()
                    ?: StoreCatalog.FREE_ITEM_IDS.toMutableSet()
                unlocked.addAll(StoreCatalog.FREE_ITEM_IDS)

                val fieldPair = when (item.kind) {
                    CosmeticKind.BADGE -> "equippedBadgeId" to item.id
                    CosmeticKind.FRAME -> "equippedFrameId" to item.id
                    CosmeticKind.TITLE -> "equippedTitle" to (item.titleValue ?: item.name)
                }
                if (item.id !in unlocked && item.coinCost > 0L) {
                    if (currentCoins < item.coinCost) {
                        throw IllegalStateException("Need ${item.coinCost - currentCoins} more coins — watch an ad to unlock.")
                    }
                    unlocked.add(item.id)
                    tx.update(
                        userRef,
                        mapOf(
                            "coinBalance" to (currentCoins - item.coinCost),
                            "unlockedItems" to unlocked.toList().take(100),
                            fieldPair.first to fieldPair.second,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    tx.set(
                        ledgerRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "store_purchase",
                            "amount" to -item.coinCost,
                            "description" to "Unlocked ${item.kind.name.lowercase()}: ${item.name}".take(200),
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    true
                } else {
                    tx.update(
                        userRef,
                        mapOf(
                            fieldPair.first to fieldPair.second,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    false
                }
            }.await()
            Result.success(newlyUnlocked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseAdFreeWithCoins(cost: Long = 200L, days: Int = 30): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("coinLedger").document()
            val durationMs = days.toLong().coerceAtLeast(1L) * 24L * 60L * 60L * 1000L
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Profile is still syncing. Please try again in a moment.")
                }
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                if (currentCoins < cost) {
                    throw IllegalStateException("Watch more ads to earn ${cost - currentCoins} more coins.")
                }
                val baseUntil = readLongSafe(snap, "adFreeUntilEpoch").coerceAtLeast(System.currentTimeMillis())
                val nextUntil = baseUntil + durationMs
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentCoins - cost),
                        "adFree" to true,
                        "adFreePlan" to "coin_30d",
                        "adFreeUntilEpoch" to nextUntil,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "store_purchase",
                        "amount" to -cost,
                        "description" to "Ad-Free Pass ($days days)",
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unlockThemeWithCoins(themeId: String, themeName: String, cost: Long): Result<Unit> {
        val allowed = setOf("mint", "steel", "amber", "crimson", "slate_light", "emerald", "cobalt", "copper", "mono")
        if (themeId !in allowed) {
            return Result.failure(IllegalArgumentException("Unknown theme."))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("coinLedger").document()
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Profile is still syncing. Please try again in a moment.")
                }
                val currentCoins = readLongSafe(snap, "coinBalance").coerceAtLeast(0L)
                val currentThemes = (snap.get("unlockedThemes") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.toMutableSet()
                    ?: mutableSetOf("mint", "steel", "slate_light")

                if (themeId !in currentThemes && cost > 0L) {
                    if (currentCoins < cost) {
                        throw IllegalStateException("Need ${cost - currentCoins} more coins — watch an ad to earn coins.")
                    }
                    currentThemes.add(themeId)
                    tx.update(
                        userRef,
                        mapOf(
                            "coinBalance" to (currentCoins - cost),
                            "unlockedThemes" to currentThemes.toList().take(20),
                            "activeThemeId" to themeId,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    tx.set(
                        ledgerRef,
                        mapOf(
                            "userId" to uid,
                            "type" to "store_purchase",
                            "amount" to -cost,
                            "description" to "Unlocked theme: $themeName",
                            "createdAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                } else {
                    tx.update(
                        userRef,
                        mapOf(
                            "activeThemeId" to themeId,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setActiveTheme(themeId: String): Result<Unit> {
        val allowed = setOf("mint", "steel", "amber", "crimson", "slate_light", "emerald", "cobalt", "copper", "mono")
        if (themeId !in allowed) return Result.failure(IllegalArgumentException("Unknown theme."))
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "activeThemeId" to themeId,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearLocalCache(): Result<Unit> {
        return try {
            dao.clearGiveaways()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            try {
                db.collection("players").document(uid).delete().await()
            } catch (_: Exception) {
            }
            db.collection("users").document(uid).delete().await()
            dao.clearGiveaways()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeLocalWishlist(userId: String): Flow<List<WishlistEntry>> =
        dao.observeWishlistForUser(userId).map { list ->
            list.map {
                WishlistEntry(
                    gameId = it.gameId,
                    title = it.title,
                    storeName = it.storeName,
                    platform = it.platform,
                    salePrice = it.salePrice,
                    normalPrice = it.normalPrice,
                    cheapestEver = it.cheapestEver,
                    savingsPct = it.savingsPct,
                    metacriticScore = it.metacriticScore,
                    steamRatingPct = it.steamRatingPct,
                    thumbUrl = it.thumbUrl,
                    dealUrl = it.dealUrl,
                    personalNote = it.personalNote,
                    updatedAtEpoch = it.updatedAtEpoch,
                )
            }
        }

    fun observeRemoteWishlist(): Flow<List<WishlistDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/wishlist"
        emitAll(
            db.collection("users").document(uid).collection("wishlist")
                .snapshots()
                .map { snap ->
                    val docs = snap.toObjects(
                        WishlistDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                    // Mirror to local Room cache for seamless offline reading
                    dao.upsertWishlist(
                        docs.map { doc ->
                            CachedWishlistEntity(
                                gameId = doc.gameId,
                                userId = uid,
                                title = doc.title,
                                storeName = doc.storeName,
                                platform = doc.platform,
                                salePrice = doc.salePrice,
                                normalPrice = doc.normalPrice,
                                cheapestEver = doc.cheapestEver,
                                savingsPct = doc.savingsPct,
                                metacriticScore = doc.metacriticScore,
                                steamRatingPct = doc.steamRatingPct,
                                thumbUrl = doc.thumbUrl.orEmpty(),
                                dealUrl = doc.dealUrl.orEmpty(),
                                personalNote = doc.personalNote,
                                updatedAtEpoch = doc.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                            )
                        },
                    )
                    docs
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveToWishlist(deal: DealItem, note: String = ""): Result<Unit> {
        val safeGameId = sanitizeId(deal.gameId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wishlist/$safeGameId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/wishlist/$safeGameId"
            // Mirror locally first for instant offline UX
            dao.upsertWishlistItem(
                CachedWishlistEntity(
                    gameId = safeGameId,
                    userId = uid,
                    title = deal.title.take(200),
                    storeName = deal.storeName.take(80),
                    platform = "PC",
                    salePrice = deal.salePrice.coerceIn(0.0, 10000.0),
                    normalPrice = deal.normalPrice.coerceIn(0.0, 10000.0),
                    cheapestEver = deal.cheapestEver.coerceIn(0.0, 10000.0),
                    savingsPct = deal.savingsPct.coerceIn(0.0, 100.0),
                    metacriticScore = deal.metacriticScore.coerceIn(0, 100),
                    steamRatingPct = deal.steamRatingPct.coerceIn(0, 100),
                    thumbUrl = deal.thumbUrl.take(1000),
                    dealUrl = deal.dealUrl.take(1500),
                    personalNote = note.take(2000),
                    updatedAtEpoch = System.currentTimeMillis(),
                ),
            )
            val docRef = db.collection("users").document(uid).collection("wishlist").document(safeGameId)
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "gameId" to safeGameId,
                "title" to deal.title.ifBlank { "Game" }.take(200),
                "storeName" to deal.storeName.ifBlank { "PC Store" }.take(80),
                "platform" to "PC",
                "salePrice" to deal.salePrice.coerceIn(0.0, 10000.0),
                "normalPrice" to deal.normalPrice.coerceIn(0.0, 10000.0),
                "cheapestEver" to deal.cheapestEver.coerceIn(0.0, 10000.0),
                "savingsPct" to deal.savingsPct.coerceIn(0.0, 100.0),
                "metacriticScore" to deal.metacriticScore.coerceIn(0, 100),
                "steamRatingPct" to deal.steamRatingPct.coerceIn(0, 100),
                "thumbUrl" to deal.thumbUrl.takeIf { it.isNotBlank() }?.take(1000),
                "dealUrl" to deal.dealUrl.takeIf { it.isNotBlank() }?.take(1500),
                "personalNote" to note.take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateWishlistNote(gameId: String, note: String): Result<Unit> {
        val safeGameId = sanitizeId(gameId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wishlist/$safeGameId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/wishlist/$safeGameId"
            val docRef = db.collection("users").document(uid).collection("wishlist").document(safeGameId)
            docRef.update(
                mapOf(
                    "personalNote" to note.take(2000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFromWishlist(gameId: String): Result<Unit> {
        val safeGameId = sanitizeId(gameId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wishlist/$safeGameId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/wishlist/$safeGameId"
            dao.deleteWishlistItem(uid, safeGameId)
            db.collection("users").document(uid).collection("wishlist").document(safeGameId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeAlerts(): Flow<List<PriceAlertDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/alerts"
        emitAll(
            db.collection("users").document(uid).collection("alerts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PriceAlertDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun saveAlert(
        gameId: String,
        gameTitle: String,
        targetPriceUsd: Double,
        minDiscountPercent: Int,
        notifyOnFree: Boolean,
        enabled: Boolean = true,
    ): Result<Unit> {
        val safeGameId = sanitizeId(gameId)
        val alertId = "alert_$safeGameId"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alerts/$alertId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/alerts/$alertId"
            val docRef = db.collection("users").document(uid).collection("alerts").document(alertId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "targetPriceUsd" to targetPriceUsd.coerceIn(0.0, 10000.0),
                        "minDiscountPercent" to minDiscountPercent.coerceIn(0, 100),
                        "notifyOnFree" to notifyOnFree,
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "gameId" to safeGameId,
                    "gameTitle" to gameTitle.ifBlank { "Game" }.take(200),
                    "targetPriceUsd" to targetPriceUsd.coerceIn(0.0, 10000.0),
                    "minDiscountPercent" to minDiscountPercent.coerceIn(0, 100),
                    "notifyOnFree" to notifyOnFree,
                    "enabled" to enabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleAlertEnabled(alertId: String, enabled: Boolean): Result<Unit> {
        val safeId = sanitizeId(alertId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alerts/$safeId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/alerts/$safeId"
            db.collection("users").document(uid).collection("alerts").document(safeId)
                .update(
                    mapOf(
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAlert(alertId: String): Result<Unit> {
        val safeId = sanitizeId(alertId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/alerts/$safeId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/alerts/$safeId"
            db.collection("users").document(uid).collection("alerts").document(safeId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeClaimedGiveaways(): Flow<List<ClaimedGiveawayDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/claimed"
        emitAll(
            db.collection("users").document(uid).collection("claimed")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ClaimedGiveawayDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun toggleClaimGiveaway(
        giveaway: GiveawayItem,
        currentlyClaimed: Boolean,
        currentTotalSavedUsd: Double,
    ): Result<Boolean> {
        val safeId = sanitizeId(giveaway.giveawayId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/claimed/$safeId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/claimed/$safeId"
            val claimRef = db.collection("users").document(uid).collection("claimed").document(safeId)
            val userRef = db.collection("users").document(uid)
            val worth = giveaway.worthUsd.coerceIn(0.0, 10000.0)
            if (currentlyClaimed) {
                claimRef.delete().await()
                val updatedTotal = (currentTotalSavedUsd - worth).coerceAtLeast(0.0)
                userRef.update(
                    mapOf(
                        "totalSavedUsd" to updatedTotal,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                Result.success(false)
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "giveawayId" to safeId,
                    "title" to giveaway.title.ifBlank { "Free Game" }.take(200),
                    "platforms" to giveaway.platforms.ifBlank { "PC" }.take(200),
                    "type" to giveaway.type.take(60),
                    "worthUsd" to worth,
                    "claimUrl" to giveaway.openGiveawayUrl.ifBlank { "https://www.gamerpower.com/" }.take(1500),
                    "thumbnail" to giveaway.thumbnail.takeIf { it.isNotBlank() }?.take(1000),
                    "claimedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                claimRef.set(payload).await()
                val updatedTotal = (currentTotalSavedUsd + worth).coerceIn(0.0, 1000000.0)
                userRef.update(
                    mapOf(
                        "totalSavedUsd" to updatedTotal,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun getCachedAiSummary(gameId: String): AiSentimentResult? {
        val safeId = sanitizeId(gameId)
        val uid = auth.currentUser?.uid ?: return null
        val path = "users/$uid/aiSummaries/$safeId"
        return try {
            val snap = db.collection("users").document(uid).collection("aiSummaries")
                .document(safeId).get().await()
            val doc = snap.toObject(
                AiSummaryDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: return null
            AiSentimentResult(
                pros = doc.pros,
                cons = doc.cons,
                recentSentiment = doc.recentSentiment,
                verdict = doc.verdict,
                sentimentScore = doc.sentimentScore,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            null
        }
    }

    suspend fun saveAiSummary(gameId: String, result: AiSentimentResult): Result<Unit> {
        val safeId = sanitizeId(gameId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/aiSummaries/$safeId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/aiSummaries/$safeId"
            val payload = mapOf(
                "userId" to uid,
                "gameId" to safeId,
                "pros" to result.pros.take(8).map { it.take(180) },
                "cons" to result.cons.take(8).map { it.take(180) },
                "recentSentiment" to result.recentSentiment.ifBlank { "Balanced player reception." }.take(1000),
                "verdict" to result.verdict.ifBlank { "Worth tracking on sale." }.take(400),
                "sentimentScore" to result.sentimentScore.coerceIn(0, 100),
                "generatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid).collection("aiSummaries")
                .document(safeId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
