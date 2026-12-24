package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.CommunityPostDoc
import com.example.data.model.FriendshipDoc
import com.example.data.model.PlayerCardDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

object CommunityOptions {
    val platforms = listOf("PC", "PS5", "Xbox", "Switch", "Mobile", "Cross-Play")
    val tags = listOf("LFG", "Tip", "Squad", "Review")
}

class CommunityRepository(
    private val db: FirebaseFirestore,
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to use community features.")
        }
        return uid
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "game_0" }
    }

    private fun normalizeAccountId(raw: String?): String {
        val digits = raw?.filter { it.isDigit() }.orEmpty()
        return if (digits.length in 9..18) digits else digits.padStart(9, '0').takeLast(18)
    }

    fun observePosts(gameId: String): Flow<List<CommunityPostDoc>> = flow {
        val uid = requireUserId()
        val safeGameId = sanitizeId(gameId)
        val path = "communities/$safeGameId/posts"
        emitAll(
            db.collection("communities").document(safeGameId).collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        CommunityPostDoc::class.java,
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

    suspend fun createPost(
        gameId: String,
        authorName: String,
        authorAccountId: String?,
        platform: String,
        tag: String,
        message: String,
    ): Result<Unit> {
        val safeGameId = sanitizeId(gameId)
        val cleanMsg = message.trim().take(800)
        if (cleanMsg.isBlank()) {
            return Result.failure(IllegalArgumentException("Write a short message before posting."))
        }
        var docPath = "communities/$safeGameId/posts"
        return try {
            val uid = requireUserId()
            val safePlatform = if (platform in CommunityOptions.platforms) platform else "PC"
            val safeTag = if (tag in CommunityOptions.tags) tag else "LFG"
            val safeAuthorName = authorName.trim().ifBlank { "omegame Player" }.take(100)
            val safeAccountId = normalizeAccountId(authorAccountId)

            val docRef = db.collection("communities").document(safeGameId)
                .collection("posts").document()
            docPath = "communities/$safeGameId/posts/${docRef.id}"
            val payload = mapOf(
                "gameId" to safeGameId,
                "authorId" to uid,
                "authorName" to safeAuthorName,
                "authorAccountId" to safeAccountId,
                "platform" to safePlatform,
                "tag" to safeTag,
                "message" to cleanMsg,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(gameId: String, postId: String): Result<Unit> {
        val safeGameId = sanitizeId(gameId)
        val safePostId = sanitizeId(postId)
        val docPath = "communities/$safeGameId/posts/$safePostId"
        return try {
            requireUserId()
            db.collection("communities").document(safeGameId)
                .collection("posts").document(safePostId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyPlayerCard(): Flow<PlayerCardDoc?> = flow {
        val uid = requireUserId()
        val path = "players/$uid"
        emitAll(
            db.collection("players").document(uid)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(
                        PlayerCardDoc::class.java,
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

    suspend fun savePlayerCard(
        displayName: String,
        accountId: String?,
        accountNumber: Long?,
        platform: String,
        lookingForGameId: String = "",
        lookingForGameTitle: String = "",
        statusNote: String = "",
        availableToPlay: Boolean,
    ): Result<Unit> {
        var path = "players/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "players/$uid"
            val safePlatform = if (platform in CommunityOptions.platforms) platform else "PC"
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to displayName.trim().ifBlank { "omegame Player" }.take(100),
                "accountId" to normalizeAccountId(accountId),
                "accountNumber" to accountNumber?.coerceAtLeast(0L),
                "preferredPlatform" to safePlatform,
                "lookingForGameId" to sanitizeId(lookingForGameId).takeIf { lookingForGameId.isNotBlank() }.orEmpty(),
                "lookingForGameTitle" to lookingForGameTitle.trim().take(200),
                "statusNote" to statusNote.trim().take(200),
                "availableToPlay" to availableToPlay,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("players").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun findRandomPlayer(
        preferredGameId: String? = null,
        preferredPlatform: String? = null,
        excludeUserIds: Set<String> = emptySet(),
    ): Result<PlayerCardDoc?> {
        val path = "players"
        return try {
            val uid = requireUserId()
            val snap = db.collection("players")
                .whereEqualTo("availableToPlay", true)
                .limit(50)
                .get()
                .await()
            val allOther = snap.toObjects(
                PlayerCardDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).filter { it.userId.isNotBlank() && it.userId != uid }

            if (allOther.isEmpty()) return Result.success(null)

            val freshPool = allOther.filter { it.userId !in excludeUserIds }.ifEmpty { allOther }
            val safeGameId = preferredGameId?.takeIf { it.isNotBlank() }?.let(::sanitizeId)
            val sameGame = if (safeGameId != null) {
                freshPool.filter { it.lookingForGameId == safeGameId }
            } else {
                emptyList()
            }
            val samePlatform = if (!preferredPlatform.isNullOrBlank()) {
                freshPool.filter { it.preferredPlatform.equals(preferredPlatform, ignoreCase = true) }
            } else {
                emptyList()
            }
            val chosenPool = when {
                sameGame.isNotEmpty() -> sameGame
                samePlatform.isNotEmpty() -> samePlatform
                else -> freshPool
            }
            Result.success(chosenPool.random())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAvailablePlayers(
        preferredGameId: String? = null,
        preferredPlatform: String? = null,
        excludeUserIds: Set<String> = emptySet(),
        maxCandidates: Int = 12,
    ): Result<List<PlayerCardDoc>> {
        val path = "players"
        return try {
            val uid = requireUserId()
            val snap = db.collection("players")
                .whereEqualTo("availableToPlay", true)
                .limit(50)
                .get()
                .await()
            val allOther = snap.toObjects(
                PlayerCardDoc::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).filter { it.userId.isNotBlank() && it.userId != uid }

            if (allOther.isEmpty()) return Result.success(emptyList())

            val freshPool = allOther.filter { it.userId !in excludeUserIds }.ifEmpty { allOther }
            val safeGameId = preferredGameId?.takeIf { it.isNotBlank() }?.let(::sanitizeId)

            val ranked = freshPool.shuffled().sortedByDescending { player ->
                var score = 0
                if (safeGameId != null && player.lookingForGameId == safeGameId) score += 2
                if (!preferredPlatform.isNullOrBlank() &&
                    (player.preferredPlatform.equals(preferredPlatform, ignoreCase = true) ||
                        player.preferredPlatform.equals("Cross-Play", ignoreCase = true))
                ) {
                    score += 1
                }
                score
            }
            Result.success(ranked.take(maxCandidates.coerceIn(1, 20)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeFriendships(): Flow<List<FriendshipDoc>> = flow {
        val uid = requireUserId()
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("participants", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        FriendshipDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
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

    suspend fun sendFriendRequest(
        myName: String,
        myAccountId: String?,
        targetUserId: String,
        targetName: String,
        targetAccountId: String?,
    ): Result<Unit> {
        val safeTarget = sanitizeId(targetUserId)
        var path = "friendships"
        return try {
            val uid = requireUserId()
            if (safeTarget == uid) {
                return Result.failure(IllegalArgumentException("You cannot add yourself as a friend."))
            }
            val pairId = listOf(uid, safeTarget).sorted().joinToString("_")
            path = "friendships/$pairId"
            val payload = mapOf(
                "participants" to listOf(uid, safeTarget),
                "requesterId" to uid,
                "recipientId" to safeTarget,
                "requesterName" to myName.trim().ifBlank { "omegame Player" }.take(100),
                "recipientName" to targetName.trim().ifBlank { "omegame Player" }.take(100),
                "requesterAccountId" to normalizeAccountId(myAccountId),
                "recipientAccountId" to normalizeAccountId(targetAccountId),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("friendships").document(pairId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(pairId: String): Result<Unit> {
        val safePairId = sanitizeId(pairId)
        val path = "friendships/$safePairId"
        return try {
            requireUserId()
            db.collection("friendships").document(safePairId)
                .update(
                    mapOf(
                        "status" to "accepted",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendship(pairId: String): Result<Unit> {
        val safePairId = sanitizeId(pairId)
        val path = "friendships/$safePairId"
        return try {
            requireUserId()
            db.collection("friendships").document(safePairId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
