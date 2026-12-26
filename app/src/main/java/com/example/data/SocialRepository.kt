package com.example.data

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

class SocialRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Önce Google ile giriş yapın.")

    fun observeFollowing(uid: String): Flow<List<FollowEdge>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerUid", uid)
                .snapshots()
                .map { it.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapFlowError(error, OperationType.LIST, "follows") }
        )
    }

    fun observeFollowers(uid: String): Flow<List<FollowEdge>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("follows")
                .whereEqualTo("targetUid", uid)
                .snapshots()
                .map { it.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapFlowError(error, OperationType.LIST, "follows") }
        )
    }

    fun observeFriendRequests(uid: String): Flow<List<FriendRequestItem>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("friendRequests")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendRequestItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapFlowError(error, OperationType.LIST, "friendRequests") }
        )
    }

    fun observeFriendships(uid: String): Flow<List<FriendshipItem>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("friendships")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { it.toObjects(FriendshipItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapFlowError(error, OperationType.LIST, "friendships") }
        )
    }

    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("conversations")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapFlowError(error, OperationType.LIST, "conversations") }
        )
    }

    fun observeMessages(convId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        if (convId.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("conversations").document(convId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.createdAt?.seconds ?: Long.MAX_VALUE }, { it.createdAt?.nanoseconds ?: 0 }))
                }
                .catch { error -> unwrapFlowError(error, OperationType.LIST, "conversations/$convId/messages") }
        )
    }

    private suspend fun unwrapFlowError(error: Throwable, op: OperationType, path: String): Nothing {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        if (auth.currentUser != null) {
            handleFirestoreError(fsError ?: error, op, path)
        }
        throw error
    }

    suspend fun toggleFollow(me: PublicUser, target: PublicUser, currentlyFollowing: Boolean): Result<Boolean> {
        if (me.userId == target.userId) return Result.failure(IllegalArgumentException("Kendini takip edemezsin."))
        return try {
            val uid = requireUserId()
            val followId = "${uid}_${target.userId}"
            val followRef = db.collection("follows").document(followId)
            val meRef = db.collection("publicUsers").document(uid)
            val targetRef = db.collection("publicUsers").document(target.userId)

            if (currentlyFollowing) {
                val batch = db.batch()
                batch.delete(followRef)
                batch.update(meRef, mapOf("followingCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()))
                batch.update(targetRef, mapOf("followersCount" to FieldValue.increment(-1), "updatedAt" to FieldValue.serverTimestamp()))
                batch.commit().await()
                Result.success(false)
            } else {
                val batch = db.batch()
                batch.set(
                    followRef,
                    mapOf(
                        "followerUid" to uid,
                        "targetUid" to target.userId,
                        "followerName" to me.displayName.take(40),
                        "followerUsername" to me.username.take(28),
                        "followerAvatarPreset" to me.avatarPreset,
                        "targetName" to target.displayName.take(40),
                        "targetUsername" to target.username.take(28),
                        "targetAvatarPreset" to target.avatarPreset,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(meRef, mapOf("followingCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()))
                batch.update(targetRef, mapOf("followersCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp()))
                val notifRef = db.collection("notifications").document(target.userId).collection("items").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to target.userId,
                        "actorUid" to uid,
                        "actorName" to me.displayName.take(40),
                        "type" to "FOLLOW",
                        "title" to "Yeni Takipçi",
                        "body" to "${me.displayName} seni takip etmeye başladı.",
                        "targetId" to uid,
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.commit().await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "follows")
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(me: PublicUser, target: PublicUser): Result<Unit> {
        if (me.userId == target.userId) return Result.failure(IllegalArgumentException("Kendine istek gönderemezsin."))
        return try {
            val uid = requireUserId()
            val reqId = "${uid}_${target.userId}"
            val batch = db.batch()
            batch.set(
                db.collection("friendRequests").document(reqId),
                mapOf(
                    "fromUid" to uid,
                    "toUid" to target.userId,
                    "memberUids" to listOf(uid, target.userId),
                    "fromName" to me.displayName.take(40),
                    "fromUsername" to me.username.take(28),
                    "fromAvatarPreset" to me.avatarPreset,
                    "toName" to target.displayName.take(40),
                    "toUsername" to target.username.take(28),
                    "toAvatarPreset" to target.avatarPreset,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val notifRef = db.collection("notifications").document(target.userId).collection("items").document()
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to target.userId,
                    "actorUid" to uid,
                    "actorName" to me.displayName.take(40),
                    "type" to "FRIEND_REQ",
                    "title" to "Arkadaşlık İsteği",
                    "body" to "${me.displayName} sana arkadaşlık isteği gönderdi.",
                    "targetId" to uid,
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friendRequests")
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(request: FriendRequestItem, accept: Boolean, me: PublicUser): Result<Unit> {
        return try {
            val uid = requireUserId()
            val reqRef = db.collection("friendRequests").document(request.id)
            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to if (accept) "ACCEPTED" else "DECLINED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (accept) {
                val pId = pairId(request.fromUid, request.toUid)
                batch.set(
                    db.collection("friendships").document(pId),
                    mapOf(
                        "memberUids" to listOf(request.fromUid, request.toUid),
                        "userA" to request.fromUid,
                        "userB" to request.toUid,
                        "userAName" to request.fromName.take(40),
                        "userAUsername" to request.fromUsername.take(28),
                        "userBName" to request.toName.take(40),
                        "userBUsername" to request.toUsername.take(28),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.update(
                    db.collection("publicUsers").document(request.fromUid),
                    mapOf("friendsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.update(
                    db.collection("publicUsers").document(request.toUid),
                    mapOf("friendsCount" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                )
                val notifRef = db.collection("notifications").document(request.fromUid).collection("items").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to request.fromUid,
                        "actorUid" to uid,
                        "actorName" to me.displayName.take(40),
                        "type" to "FRIEND_ACCEPT",
                        "title" to "Artık Arkadaşsınız!",
                        "body" to "${me.displayName} arkadaşlık isteğini kabul etti.",
                        "targetId" to uid,
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "friendRequests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun openOrCreateConversation(me: PublicUser, target: PublicUser, isFriend: Boolean): Result<String> {
        return try {
            val uid = requireUserId()
            val convId = pairId(uid, target.userId)
            val convRef = db.collection("conversations").document(convId)
            val snap = convRef.get().await()
            if (!snap.exists()) {
                val status = if (isFriend || target.whoCanMessage == "EVERYONE") "ACTIVE" else "REQUEST"
                convRef.set(
                    mapOf(
                        "memberUids" to listOf(uid, target.userId),
                        "memberNames" to mapOf(uid to me.displayName, target.userId to target.displayName),
                        "memberUsernames" to mapOf(uid to me.username, target.userId to target.username),
                        "memberAvatars" to mapOf(uid to me.avatarPreset.toLong(), target.userId to target.avatarPreset.toLong()),
                        "status" to status,
                        "requestedBy" to uid,
                        "lastMessageText" to "",
                        "lastMessageType" to "TEXT",
                        "lastSenderUid" to uid,
                        "lastReadBy" to emptyMap<String, Any>(),
                        "mutedBy" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations")
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessage(
        convId: String,
        otherUid: String,
        me: PublicUser,
        text: String,
        msgType: String = "TEXT",
        mediaRef: String? = null,
        voiceDurationSec: Int? = null,
    ): Result<Unit> {
        val clean = text.trim()
        if (msgType == "TEXT" && clean.isEmpty()) return Result.failure(IllegalArgumentException("Mesaj boş olamaz."))
        if (clean.length > 1200) return Result.failure(IllegalArgumentException("Mesaj en fazla 1200 karakter olabilir."))
        return try {
            val uid = requireUserId()
            val convRef = db.collection("conversations").document(convId)
            val msgRef = convRef.collection("messages").document()
            val batch = db.batch()
            val msgMap = mutableMapOf<String, Any?>(
                "memberUids" to listOf(uid, otherUid),
                "senderUid" to uid,
                "senderName" to me.displayName.take(40),
                "text" to clean,
                "msgType" to msgType,
                "mediaRef" to mediaRef?.take(500),
                "voiceDurationSec" to voiceDurationSec,
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(msgRef, msgMap)
            val preview = when (msgType) {
                "IMAGE" -> "📷 Fotoğraf"
                "VOICE" -> "🎤 Sesli mesaj (${voiceDurationSec ?: 0}sn)"
                else -> clean.take(120)
            }
            batch.update(
                convRef,
                mapOf(
                    "lastMessageText" to preview,
                    "lastMessageType" to msgType,
                    "lastSenderUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val notifRef = db.collection("notifications").document(otherUid).collection("items").document()
            batch.set(
                notifRef,
                mapOf(
                    "recipientUid" to otherUid,
                    "actorUid" to uid,
                    "actorName" to me.displayName.take(40),
                    "type" to "MESSAGE",
                    "title" to me.displayName.take(40),
                    "body" to preview.take(200),
                    "targetId" to convId,
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "conversations/$convId/messages")
            Result.failure(e)
        }
    }

    suspend fun deleteDirectMessage(convId: String, msgId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(convId).collection("messages").document(msgId)
                .update(
                    mapOf(
                        "text" to "Bu mesaj silindi",
                        "deleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId/messages/$msgId")
            Result.failure(e)
        }
    }

    suspend fun toggleMuteConversation(convId: String, mute: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("conversations").document(convId)
                .update(
                    mapOf(
                        "mutedBy" to if (mute) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun acceptMessageRequest(convId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("conversations").document(convId)
                .update(mapOf("status" to "ACTIVE", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId")
            Result.failure(e)
        }
    }

    suspend fun markConversationRead(convId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("conversations").document(convId)
                .update("lastReadBy.$uid", FieldValue.serverTimestamp())
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "conversations/$convId")
            Result.failure(e)
        }
    }
}
