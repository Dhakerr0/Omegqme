package com.example.data.repository

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ChatMessageDoc
import com.example.data.model.ChatRoomDoc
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

object ChatDefaults {
    const val GENERAL_LOUNGE_ID = "general_lounge"
    val groupTags = listOf("All Games", "PC", "PS5", "Xbox", "Switch", "Mobile", "Co-op", "Free Drops")
}

class ChatRepository(
    private val db: FirebaseFirestore,
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google to use community chat.")
        }
        return uid
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return cleaned.ifBlank { "room_0" }
    }

    private fun normalizeAccountId(raw: String?): String {
        val digits = raw?.filter { it.isDigit() }.orEmpty()
        return if (digits.length in 9..18) digits else digits.padStart(9, '0').takeLast(18)
    }

    fun buildPrivateRoomId(uidA: String, uidB: String): String {
        val sorted = listOf(sanitizeId(uidA), sanitizeId(uidB)).sorted()
        return "dm_${sorted[0]}_${sorted[1]}".take(120)
    }

    fun observePublicGroups(): Flow<List<ChatRoomDoc>> = flow {
        val uid = requireUserId()
        val path = "chatRooms"
        emitAll(
            db.collection("chatRooms")
                .whereEqualTo("isPublic", true)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatRoomDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).filter { it.roomType == "group" }
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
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

    fun observeMyRooms(): Flow<List<ChatRoomDoc>> = flow {
        val uid = requireUserId()
        val path = "chatRooms"
        emitAll(
            db.collection("chatRooms")
                .whereArrayContains("memberIds", uid)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatRoomDoc::class.java,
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

    fun observeMessages(roomId: String): Flow<List<ChatMessageDoc>> = flow {
        val uid = requireUserId()
        val safeRoomId = sanitizeId(roomId)
        val path = "chatRooms/$safeRoomId/messages"
        emitAll(
            db.collection("chatRooms").document(safeRoomId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        ChatMessageDoc::class.java,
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

    suspend fun ensureGeneralLounge(
        creatorName: String,
        creatorAccountId: String?,
    ): Result<Unit> {
        val path = "chatRooms/${ChatDefaults.GENERAL_LOUNGE_ID}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("chatRooms").document(ChatDefaults.GENERAL_LOUNGE_ID)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "roomType" to "group",
                    "name" to "General Lounge",
                    "description" to "Open chat for all omegame players — share deals, tips, and squads.",
                    "gameTag" to "All Games",
                    "isPublic" to true,
                    "memberIds" to listOf(uid),
                    "createdBy" to uid,
                    "createdByName" to creatorName.trim().ifBlank { "omegame Player" }.take(100),
                    "createdByAccountId" to normalizeAccountId(creatorAccountId),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Another user may have created it simultaneously — ignore gracefully on get/read
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroupRoom(
        name: String,
        description: String,
        gameTag: String,
        isPublic: Boolean,
        invitedMemberIds: Set<String>,
        creatorName: String,
        creatorAccountId: String?,
    ): Result<ChatRoomDoc> {
        val cleanName = name.trim().take(80)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter a group name."))
        }
        var path = "chatRooms"
        return try {
            val uid = requireUserId()
            val members = (invitedMemberIds.map(::sanitizeId) + uid).distinct().take(50)
            val docRef = db.collection("chatRooms").document()
            path = "chatRooms/${docRef.id}"
            val safeName = creatorName.trim().ifBlank { "omegame Player" }.take(100)
            val safeAcc = normalizeAccountId(creatorAccountId)
            val cleanDesc = description.trim().take(240)
            val cleanTag = gameTag.trim().ifBlank { "All Games" }.take(100)

            val payload = mutableMapOf<String, Any>(
                "roomType" to "group",
                "name" to cleanName,
                "description" to cleanDesc,
                "gameTag" to cleanTag,
                "isPublic" to isPublic,
                "memberIds" to members,
                "createdBy" to uid,
                "createdByName" to safeName,
                "createdByAccountId" to safeAcc,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            Result.success(
                ChatRoomDoc(
                    id = docRef.id,
                    roomType = "group",
                    name = cleanName,
                    description = cleanDesc,
                    gameTag = cleanTag,
                    isPublic = isPublic,
                    memberIds = members,
                    createdBy = uid,
                    createdByName = safeName,
                    createdByAccountId = safeAcc,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun openOrCreatePrivateChat(
        myName: String,
        myAccountId: String?,
        peerUserId: String,
        peerName: String,
        peerAccountId: String?,
    ): Result<ChatRoomDoc> {
        val safePeer = sanitizeId(peerUserId)
        var path = "chatRooms"
        return try {
            val uid = requireUserId()
            if (safePeer == uid) {
                return Result.failure(IllegalArgumentException("You cannot start a private chat with yourself."))
            }
            val roomId = buildPrivateRoomId(uid, safePeer)
            path = "chatRooms/$roomId"
            val docRef = db.collection("chatRooms").document(roomId)

            val existingSnap = try {
                docRef.get().await()
            } catch (_: Exception) {
                null
            }
            if (existingSnap != null && existingSnap.exists()) {
                val room = existingSnap.toObject(
                    ChatRoomDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                if (room != null) return Result.success(room)
            }

            val safeMyName = myName.trim().ifBlank { "omegame Player" }.take(100)
            val safeMyAcc = normalizeAccountId(myAccountId)
            val safePeerName = peerName.trim().ifBlank { "omegame Player" }.take(100)
            val safePeerAcc = normalizeAccountId(peerAccountId)
            val members = listOf(uid, safePeer).sorted()
            val roomTitle = "$safeMyName & $safePeerName".take(80)

            val payload = mapOf(
                "roomType" to "private",
                "name" to roomTitle,
                "isPublic" to false,
                "memberIds" to members,
                "createdBy" to uid,
                "createdByName" to safeMyName,
                "createdByAccountId" to safeMyAcc,
                "peerId" to safePeer,
                "peerName" to safePeerName,
                "peerAccountId" to safePeerAcc,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            Result.success(
                ChatRoomDoc(
                    id = roomId,
                    roomType = "private",
                    name = roomTitle,
                    isPublic = false,
                    memberIds = members,
                    createdBy = uid,
                    createdByName = safeMyName,
                    createdByAccountId = safeMyAcc,
                    peerId = safePeer,
                    peerName = safePeerName,
                    peerAccountId = safePeerAcc,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinPublicGroup(room: ChatRoomDoc): Result<ChatRoomDoc> {
        val safeRoomId = sanitizeId(room.id)
        val path = "chatRooms/$safeRoomId"
        return try {
            val uid = requireUserId()
            if (uid in room.memberIds) return Result.success(room)
            val updatedMembers = (room.memberIds + uid).distinct().take(50)
            db.collection("chatRooms").document(safeRoomId)
                .update(
                    mapOf(
                        "memberIds" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(room.copy(memberIds = updatedMembers))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveGroup(room: ChatRoomDoc): Result<Unit> {
        val safeRoomId = sanitizeId(room.id)
        val path = "chatRooms/$safeRoomId"
        return try {
            val uid = requireUserId()
            val updatedMembers = room.memberIds.filter { it != uid }
            db.collection("chatRooms").document(safeRoomId)
                .update(
                    mapOf(
                        "memberIds" to updatedMembers,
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

    suspend fun inviteMemberToGroup(room: ChatRoomDoc, inviteUserId: String): Result<ChatRoomDoc> {
        val safeRoomId = sanitizeId(room.id)
        val safeInvite = sanitizeId(inviteUserId)
        val path = "chatRooms/$safeRoomId"
        return try {
            requireUserId()
            if (safeInvite in room.memberIds) return Result.success(room)
            val updatedMembers = (room.memberIds + safeInvite).distinct().take(50)
            db.collection("chatRooms").document(safeRoomId)
                .update(
                    mapOf(
                        "name" to room.name,
                        "description" to room.description,
                        "gameTag" to room.gameTag,
                        "memberIds" to updatedMembers,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(room.copy(memberIds = updatedMembers))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        roomId: String,
        senderName: String,
        senderAccountId: String?,
        text: String,
    ): Result<Unit> {
        val safeRoomId = sanitizeId(roomId)
        val cleanText = text.trim().take(1000)
        if (cleanText.isBlank()) {
            return Result.failure(IllegalArgumentException("Type a message first."))
        }
        var path = "chatRooms/$safeRoomId/messages"
        return try {
            val uid = requireUserId()
            val safeSenderName = senderName.trim().ifBlank { "omegame Player" }.take(100)
            val safeAcc = normalizeAccountId(senderAccountId)
            val msgRef = db.collection("chatRooms").document(safeRoomId).collection("messages").document()
            path = "chatRooms/$safeRoomId/messages/${msgRef.id}"
            val msgPayload = mapOf(
                "roomId" to safeRoomId,
                "senderId" to uid,
                "senderName" to safeSenderName,
                "senderAccountId" to safeAcc,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            msgRef.set(msgPayload).await()

            // Update room preview metadata (best-effort so message stays delivered even if preview races)
            runCatching {
                db.collection("chatRooms").document(safeRoomId)
                    .update(
                        mapOf(
                            "lastMessageText" to cleanText.take(240),
                            "lastSenderName" to safeSenderName,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(roomId: String, messageId: String): Result<Unit> {
        val safeRoomId = sanitizeId(roomId)
        val safeMsgId = sanitizeId(messageId)
        val path = "chatRooms/$safeRoomId/messages/$safeMsgId"
        return try {
            requireUserId()
            db.collection("chatRooms").document(safeRoomId)
                .collection("messages").document(safeMsgId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoom(roomId: String): Result<Unit> {
        val safeRoomId = sanitizeId(roomId)
        val path = "chatRooms/$safeRoomId"
        return try {
            requireUserId()
            db.collection("chatRooms").document(safeRoomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
