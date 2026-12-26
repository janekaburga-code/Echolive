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

class LiveAndPkRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Önce Google ile giriş yapın.")

    fun observeLiveStreams(): Flow<List<LiveStream>> = flow {
        requireUserId()
        emitAll(
            db.collection("streams")
                .whereEqualTo("status", "LIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveStream::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.viewerCount }
                }
                .catch { error -> unwrapError(error, OperationType.LIST, "streams") }
        )
    }

    fun observeMyStreams(uid: String): Flow<List<LiveStream>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        emitAll(
            db.collection("streams")
                .whereEqualTo("hostUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LiveStream::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapError(error, OperationType.LIST, "streams") }
        )
    }

    fun observeStream(streamId: String): Flow<LiveStream?> = flow {
        requireUserId()
        emitAll(
            db.collection("streams").document(streamId)
                .snapshots()
                .map { it.toObject(LiveStream::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapError(error, OperationType.GET, "streams/$streamId") }
        )
    }

    fun observeStreamChat(streamId: String): Flow<List<StreamChatMessage>> = flow {
        requireUserId()
        emitAll(
            db.collection("streams").document(streamId).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(100)
                .snapshots()
                .map { it.toObjects(StreamChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapError(error, OperationType.LIST, "streams/$streamId/chatMessages") }
        )
    }

    fun observeStreamGuests(streamId: String): Flow<List<StreamGuest>> = flow {
        requireUserId()
        emitAll(
            db.collection("streams").document(streamId).collection("guests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StreamGuest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.slotIndex }
                }
                .catch { error -> unwrapError(error, OperationType.LIST, "streams/$streamId/guests") }
        )
    }

    fun observeGiftEvents(streamId: String): Flow<List<GiftEvent>> = flow {
        requireUserId()
        emitAll(
            db.collection("streams").document(streamId).collection("giftEvents")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(25)
                .snapshots()
                .map { it.toObjects(GiftEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapError(error, OperationType.LIST, "streams/$streamId/giftEvents") }
        )
    }

    fun observeActivePkBattles(): Flow<List<PkBattle>> = flow {
        requireUserId()
        emitAll(
            db.collection("pkBattles")
                .whereEqualTo("status", "ACTIVE")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PkBattle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> unwrapError(error, OperationType.LIST, "pkBattles") }
        )
    }

    fun observePkBattle(battleId: String): Flow<PkBattle?> = flow {
        requireUserId()
        emitAll(
            db.collection("pkBattles").document(battleId)
                .snapshots()
                .map { it.toObject(PkBattle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapError(error, OperationType.GET, "pkBattles/$battleId") }
        )
    }

    private suspend fun unwrapError(error: Throwable, op: OperationType, path: String): Nothing {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        if (auth.currentUser != null) {
            handleFirestoreError(fsError ?: error, op, path)
        }
        throw error
    }

    suspend fun startStream(
        me: PublicUser,
        title: String,
        category: String,
        rulesText: String,
        serverUrl: String = "",
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.length !in 2..100) return Result.failure(IllegalArgumentException("Yayın başlığı 2-100 karakter olmalıdır."))
        return try {
            val uid = requireUserId()
            val ref = db.collection("streams").document()
            val mode = if (serverUrl.isNotBlank()) "LIVEKIT_READY" else "CAMERAX_LOCAL"
            val batch = db.batch()
            val streamMap = mutableMapOf<String, Any?>(
                "hostUid" to uid,
                "hostName" to me.displayName.take(40),
                "hostUsername" to me.username.take(28),
                "hostAvatarPreset" to me.avatarPreset,
                "hostAvatarUrl" to me.avatarUrl?.take(480),
                "hostVipLevel" to me.vipLevel,
                "hostRole" to me.role,
                "title" to cleanTitle,
                "category" to category.take(32),
                "status" to "LIVE",
                "viewerCount" to 1L,
                "likeCount" to 0L,
                "giftPoints" to 0L,
                "guestCount" to 0,
                "pkActive" to false,
                "rulesText" to rulesText.trim().take(400),
                "transportMode" to mode,
                "livekitRoomName" to "echo_${ref.id.take(12)}",
                "moderatorUids" to emptyList<String>(),
                "mutedUids" to emptyList<String>(),
                "kickedUids" to emptyList<String>(),
                "featured" to me.isFounder,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            batch.set(ref, streamMap)
            val newBadges = if ("broadcaster" in me.badges) me.badges else (me.badges + "broadcaster").take(40)
            batch.update(
                db.collection("publicUsers").document(uid),
                mapOf(
                    "liveNow" to true,
                    "totalStreams" to FieldValue.increment(1),
                    "xp" to FieldValue.increment(50),
                    "badges" to newBadges,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "streams")
            Result.failure(e)
        }
    }

    suspend fun endStream(streamId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("streams").document(streamId),
                mapOf(
                    "status" to "ENDED",
                    "pkActive" to false,
                    "endedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("publicUsers").document(uid),
                mapOf(
                    "liveNow" to false,
                    "totalStreamMinutes" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "streams/$streamId")
            Result.failure(e)
        }
    }

    suspend fun adjustViewerCount(streamId: String, delta: Long): Result<Unit> {
        return try {
            requireUserId()
            db.collection("streams").document(streamId)
                .update(
                    mapOf(
                        "viewerCount" to FieldValue.increment(delta),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun sendStreamChat(
        streamId: String,
        me: PublicUser,
        text: String,
        msgType: String = "CHAT",
    ): Result<Unit> {
        val clean = text.trim()
        if (clean.isEmpty() || clean.length > 400) return Result.failure(IllegalArgumentException("Mesaj 1-400 karakter olmalıdır."))
        return try {
            val uid = requireUserId()
            db.collection("streams").document(streamId).collection("chatMessages").document().set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to me.displayName.take(40),
                    "senderVipLevel" to me.vipLevel,
                    "senderRole" to me.role,
                    "text" to clean,
                    "msgType" to msgType,
                    "deleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "streams/$streamId/chatMessages")
            Result.failure(e)
        }
    }

    suspend fun deleteStreamChatMessage(streamId: String, msgId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("streams").document(streamId).collection("chatMessages").document(msgId)
                .update(mapOf("text" to "Moderatör tarafından silindi", "deleted" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "streams/$streamId/chatMessages/$msgId")
            Result.failure(e)
        }
    }

    suspend fun sendLikes(streamId: String, hostUid: String, count: Long, pkBattleId: String? = null): Result<Unit> {
        return try {
            requireUserId()
            val safeCount = count.coerceIn(1L, 50L)
            val batch = db.batch()
            batch.update(
                db.collection("streams").document(streamId),
                mapOf("likeCount" to FieldValue.increment(safeCount), "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("publicUsers").document(hostUid),
                mapOf("totalLikes" to FieldValue.increment(safeCount), "updatedAt" to FieldValue.serverTimestamp())
            )
            if (!pkBattleId.isNullOrBlank()) {
                batch.update(
                    db.collection("pkBattles").document(pkBattleId),
                    mapOf(
                        "leftLikes" to FieldValue.increment(safeCount),
                        "leftScore" to FieldValue.increment(safeCount),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "streams/$streamId")
            Result.failure(e)
        }
    }

    suspend fun sendGift(
        stream: LiveStream,
        me: PublicUser,
        gift: GiftDef,
        quantity: Int,
    ): Result<Long> {
        val qty = quantity.coerceIn(1, 99)
        val totalCost = gift.cost * qty
        return try {
            val uid = requireUserId()
            val privateRef = db.collection("privateUsers").document(uid)
            val streamRef = db.collection("streams").document(stream.id)
            val hostRef = db.collection("publicUsers").document(stream.hostUid)
            val giftEventRef = streamRef.collection("giftEvents").document()
            val chatRef = streamRef.collection("chatMessages").document()
            val txRef = db.collection("coinTransactions").document()
            val notifRef = db.collection("notifications").document(stream.hostUid).collection("items").document()

            val remaining = db.runTransaction { tx ->
                val pSnap = tx.get(privateRef)
                val currentBal = (pSnap.get("coinBalance") as? Number)?.toLong() ?: 0L
                val totalSpent = (pSnap.get("totalCoinsSpent") as? Number)?.toLong() ?: 0L
                if (currentBal < totalCost) {
                    throw IllegalStateException("Yetersiz jeton bakiyesi. Gerekli: $totalCost, Mevcut: $currentBal")
                }
                val newBal = currentBal - totalCost
                tx.update(
                    privateRef,
                    mapOf(
                        "coinBalance" to newBal,
                        "totalCoinsSpent" to (totalSpent + totalCost),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    giftEventRef,
                    mapOf(
                        "senderUid" to uid,
                        "senderName" to me.displayName.take(40),
                        "senderAvatarPreset" to me.avatarPreset,
                        "senderVipLevel" to me.vipLevel,
                        "receiverUid" to stream.hostUid,
                        "giftId" to gift.id,
                        "giftName" to gift.name,
                        "giftEmoji" to gift.emoji,
                        "quantity" to qty,
                        "unitCost" to gift.cost,
                        "totalCost" to totalCost,
                        "rarity" to gift.rarity,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    chatRef,
                    mapOf(
                        "senderUid" to uid,
                        "senderName" to me.displayName.take(40),
                        "senderVipLevel" to me.vipLevel,
                        "senderRole" to me.role,
                        "text" to "${gift.emoji} ${qty}x ${gift.name} gönderdi! (+${totalCost} puan)",
                        "msgType" to "GIFT",
                        "deleted" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.update(
                    streamRef,
                    mapOf(
                        "giftPoints" to FieldValue.increment(totalCost),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.update(
                    hostRef,
                    mapOf(
                        "totalGiftPoints" to FieldValue.increment(totalCost),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                if (!stream.pkBattleId.isNullOrBlank() && stream.pkActive) {
                    tx.update(
                        db.collection("pkBattles").document(stream.pkBattleId),
                        mapOf(
                            "leftGifts" to FieldValue.increment(totalCost),
                            "leftScore" to FieldValue.increment(totalCost * 2),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                tx.set(
                    txRef,
                    mapOf(
                        "targetUid" to uid,
                        "actorUid" to uid,
                        "actorName" to me.displayName.take(40),
                        "txType" to "GIFT_SENT",
                        "amount" to -totalCost,
                        "note" to "${stream.hostName} yayınına ${qty}x ${gift.name}",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to stream.hostUid,
                        "actorUid" to uid,
                        "actorName" to me.displayName.take(40),
                        "type" to "GIFT",
                        "title" to "Hediye Geldi! ${gift.emoji}",
                        "body" to "${me.displayName} sana ${qty}x ${gift.name} gönderdi.",
                        "targetId" to stream.id,
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                newBal
            }.await()
            Result.success(remaining)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "streams/${stream.id}/giftEvents")
            Result.failure(e)
        }
    }

    suspend fun requestOrInviteGuest(stream: LiveStream, user: PublicUser, slotIndex: Int, isInvite: Boolean): Result<Unit> {
        return try {
            requireUserId()
            val status = if (isInvite) "INVITED" else "REQUESTED"
            db.collection("streams").document(stream.id).collection("guests").document(user.userId).set(
                mapOf(
                    "guestUid" to user.userId,
                    "hostUid" to stream.hostUid,
                    "displayName" to user.displayName.take(40),
                    "username" to user.username.take(28),
                    "avatarPreset" to user.avatarPreset,
                    "vipLevel" to user.vipLevel,
                    "slotIndex" to slotIndex.coerceIn(1, 8),
                    "status" to status,
                    "micOn" to true,
                    "cameraOn" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "streams/${stream.id}/guests/${user.userId}")
            Result.failure(e)
        }
    }

    suspend fun updateGuestState(
        streamId: String,
        guestUid: String,
        status: String? = null,
        micOn: Boolean? = null,
        cameraOn: Boolean? = null,
        slotIndex: Int? = null,
    ): Result<Unit> {
        return try {
            requireUserId()
            val map = mutableMapOf<String, Any?>(
                "status" to status,
                "micOn" to micOn,
                "cameraOn" to cameraOn,
                "slotIndex" to slotIndex?.coerceIn(1, 8),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("streams").document(streamId).collection("guests").document(guestUid)
                .update(map)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "streams/$streamId/guests/$guestUid")
            Result.failure(e)
        }
    }

    suspend fun startPkBattle(
        stream: LiveStream,
        opponent: PublicUser,
        mode: String,
        durationSec: Int,
    ): Result<String> {
        return try {
            val uid = requireUserId()
            val battleRef = db.collection("pkBattles").document()
            val batch = db.batch()
            batch.set(
                battleRef,
                mapOf(
                    "mode" to mode,
                    "durationSec" to durationSec,
                    "status" to "ACTIVE",
                    "hostUid" to uid,
                    "hostName" to stream.hostName.take(40),
                    "hostAvatarPreset" to stream.hostAvatarPreset,
                    "opponentUid" to opponent.userId,
                    "opponentName" to opponent.displayName.take(40),
                    "opponentAvatarPreset" to opponent.avatarPreset,
                    "streamId" to stream.id,
                    "participantUids" to listOf(uid, opponent.userId),
                    "leftTeamUids" to listOf(uid),
                    "rightTeamUids" to listOf(opponent.userId),
                    "leftScore" to 0L,
                    "rightScore" to 0L,
                    "leftLikes" to 0L,
                    "rightLikes" to 0L,
                    "leftGifts" to 0L,
                    "rightGifts" to 0L,
                    "winnerSide" to "NONE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("streams").document(stream.id),
                mapOf(
                    "pkActive" to true,
                    "pkBattleId" to battleRef.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(battleRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "pkBattles")
            Result.failure(e)
        }
    }

    suspend fun finishPkBattle(battle: PkBattle): Result<String> {
        return try {
            requireUserId()
            val winner = when {
                battle.leftScore > battle.rightScore -> "LEFT"
                battle.rightScore > battle.leftScore -> "RIGHT"
                else -> "DRAW"
            }
            val batch = db.batch()
            batch.update(
                db.collection("pkBattles").document(battle.id),
                mapOf(
                    "status" to "FINISHED",
                    "winnerSide" to winner,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("streams").document(battle.streamId),
                mapOf("pkActive" to false, "updatedAt" to FieldValue.serverTimestamp())
            )
            if (winner == "LEFT") {
                batch.update(
                    db.collection("publicUsers").document(battle.hostUid),
                    mapOf("pkWins" to FieldValue.increment(1), "pkStreak" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.update(
                    db.collection("publicUsers").document(battle.opponentUid),
                    mapOf("pkLosses" to FieldValue.increment(1), "pkStreak" to 0L, "updatedAt" to FieldValue.serverTimestamp())
                )
            } else if (winner == "RIGHT") {
                batch.update(
                    db.collection("publicUsers").document(battle.opponentUid),
                    mapOf("pkWins" to FieldValue.increment(1), "pkStreak" to FieldValue.increment(1), "updatedAt" to FieldValue.serverTimestamp())
                )
                batch.update(
                    db.collection("publicUsers").document(battle.hostUid),
                    mapOf("pkLosses" to FieldValue.increment(1), "pkStreak" to 0L, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(winner)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "pkBattles/${battle.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleModerator(streamId: String, targetUid: String, add: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("streams").document(streamId).update(
                mapOf(
                    "moderatorUids" to if (add) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "streams/$streamId")
            Result.failure(e)
        }
    }

    suspend fun muteOrKickInStream(streamId: String, targetUid: String, kick: Boolean): Result<Unit> {
        return try {
            requireUserId()
            val field = if (kick) "kickedUids" else "mutedUids"
            db.collection("streams").document(streamId).update(
                mapOf(field to FieldValue.arrayUnion(targetUid), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "streams/$streamId")
            Result.failure(e)
        }
    }
}
