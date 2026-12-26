package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import java.util.Locale

class UserRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Devam etmek için Google ile giriş yapın.")

    fun currentEmail(): String? = auth.currentUser?.email

    fun currentDisplayName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }?.take(36)
            ?: auth.currentUser?.email?.substringBefore("@")?.take(36)
            ?: "Echo Kullanıcı"

    /**
     * Ensures the signed-in Google account has split public/private records.
     * The VERY FIRST registered user atomically claims immutable /system/founder.
     */
    suspend fun ensureAccountProvisioned(): Result<Boolean> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            val publicRef = db.collection("publicUsers").document(uid)
            val privateRef = db.collection("privateUsers").document(uid)
            val founderRef = db.collection("system").document("founder")

            val existingPublic = publicRef.get().await()
            val existingPrivate = privateRef.get().await()
            if (existingPublic.exists() && existingPrivate.exists()) {
                // Touch online presence silently
                try {
                    publicRef.update(
                        mapOf(
                            "onlineNow" to true,
                            "lastSeenAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                } catch (_: Exception) {
                    // Non-fatal presence update
                }
                return Result.success(false)
            }

            val claimedAsFounder = db.runTransaction { tx ->
                // Firestore requires ALL transaction reads before ANY writes
                val founderSnap = tx.get(founderRef)
                val publicSnap = tx.get(publicRef)
                val privateSnap = tx.get(privateRef)

                val becomeFounder = !founderSnap.exists()
                val founderExistsWithMe = founderSnap.exists() && founderSnap.getString("founderUid") == uid
                val grantFounder = becomeFounder || founderExistsWithMe

                val safeName = currentDisplayName().trim().let {
                    if (it.length < 2) "Echo Üyesi" else it.take(38)
                }
                val rawUser = (auth.currentUser?.email?.substringBefore("@") ?: "echo_${uid.take(6)}")
                    .lowercase(Locale.US)
                    .replace(Regex("[^a-z0-9_]"), "_")
                    .take(20)
                val username = if (rawUser.length < 3) "echo_${uid.take(6)}" else "${rawUser}_${uid.take(4)}"
                val echoId = "ECHO_${uid.take(6).uppercase(Locale.US)}"
                val safeEmail = auth.currentUser?.email?.take(160)
                val safeAvatarPreset = (uid.hashCode() and Int.MAX_VALUE) % 8

                if (becomeFounder) {
                    tx.set(
                        founderRef,
                        mapOf(
                            "founderUid" to uid,
                            "claimedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                if (!publicSnap.exists()) {
                    val publicMap = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "echoId" to echoId,
                        "displayName" to safeName,
                        "username" to username,
                        "bio" to if (grantFounder) "ECHOLİVE Kurucusu 👑" else "ECHOLİVE dünyasında yeni!",
                        "avatarUrl" to auth.currentUser?.photoUrl?.toString()?.take(480),
                        "avatarPreset" to safeAvatarPreset,
                        "coverPreset" to (if (grantFounder) 0 else 1),
                        "frameId" to (if (grantFounder) "founder_cosmos" else "neon_cyan"),
                        "role" to (if (grantFounder) "founder" else "user"),
                        "vipLevel" to (if (grantFounder) 10 else 1),
                        "xp" to (if (grantFounder) 5000L else 0L),
                        "badges" to (if (grantFounder) listOf("founder", "vip_10", "pioneer", "verified") else listOf("newcomer")),
                        "followersCount" to 0L,
                        "followingCount" to 0L,
                        "friendsCount" to 0L,
                        "totalLikes" to 0L,
                        "totalGiftPoints" to 0L,
                        "totalStreams" to 0L,
                        "totalStreamMinutes" to 0L,
                        "pkWins" to 0L,
                        "pkLosses" to 0L,
                        "pkStreak" to 0L,
                        "liveNow" to false,
                        "onlineNow" to true,
                        "privateAccount" to false,
                        "hideOnline" to false,
                        "hideLastSeen" to false,
                        "hideVisitors" to false,
                        "whoCanMessage" to "EVERYONE",
                        "whoCanGuest" to "EVERYONE",
                        "whoCanFollow" to "EVERYONE",
                        "banned" to false,
                        "deactivated" to false,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    tx.set(publicRef, publicMap)
                }

                if (!privateSnap.exists()) {
                    val privateMap = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "email" to safeEmail,
                        "coinBalance" to (if (grantFounder) 500000L else 0L),
                        "totalCoinsSpent" to 0L,
                        "totalCoinsReceived" to 0L,
                        "dailyBonusStreak" to 0,
                        "blockedUids" to emptyList<String>(),
                        "mutedConvIds" to emptyList<String>(),
                        "notifMessages" to true,
                        "notifFollows" to true,
                        "notifGifts" to true,
                        "notifLive" to true,
                        "notifPk" to true,
                        "notifPush" to true,
                        "themeMode" to "DARK",
                        "motionLevel" to "HIGH",
                        "language" to "tr",
                        "deactivated" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null }
                    tx.set(privateRef, privateMap)
                }

                becomeFounder
            }.await()

            Result.success(claimedAsFounder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "publicUsers/$uid")
            Result.failure(e)
        }
    }

    fun observePublicUser(uid: String): Flow<PublicUser?> = flow {
        if (uid.isBlank()) {
            emit(null); return@flow
        }
        val path = "publicUsers/$uid"
        emitAll(
            db.collection("publicUsers").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(PublicUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePrivateUser(uid: String): Flow<PrivateUser?> = flow {
        if (uid.isBlank()) {
            emit(null); return@flow
        }
        val path = "privateUsers/$uid"
        emitAll(
            db.collection("privateUsers").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeActiveUsers(): Flow<List<PublicUser>> = flow {
        val uid = requireUserId()
        val path = "publicUsers"
        emitAll(
            db.collection("publicUsers")
                .whereEqualTo("deactivated", false)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.xp }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCoinTransactions(uid: String): Flow<List<CoinTransaction>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        val path = "coinTransactions"
        emitAll(
            db.collection("coinTransactions")
                .whereEqualTo("targetUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        .take(60)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
        if (uid.isBlank()) { emit(emptyList()); return@flow }
        val path = "notifications/$uid/items"
        emitAll(
            db.collection("notifications").document(uid).collection("items")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, "announcements")
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarPreset: Int,
        coverPreset: Int,
        frameId: String,
        avatarUrl: String? = null,
    ): Result<Unit> {
        val cleanName = displayName.trim()
        val cleanUser = username.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "")
        if (cleanName.length !in 2..40) return Result.failure(IllegalArgumentException("İsim 2-40 karakter olmalıdır."))
        if (cleanUser.length !in 3..28) return Result.failure(IllegalArgumentException("Kullanıcı adı 3-28 karakter olmalıdır (a-z, 0-9, _)."))
        if (bio.length > 220) return Result.failure(IllegalArgumentException("Biyografi en fazla 220 karakter olabilir."))
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "displayName" to cleanName,
                "username" to cleanUser,
                "bio" to bio.trim(),
                "avatarPreset" to avatarPreset.coerceIn(0, 20),
                "coverPreset" to coverPreset.coerceIn(0, 12),
                "frameId" to frameId,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (avatarUrl != null && avatarUrl.length <= 500) {
                payload["avatarUrl"] = avatarUrl
            }
            db.collection("publicUsers").document(uid)
                .update(payload.filterValues { it != null })
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "publicUsers/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun updatePrivacySettings(
        privateAccount: Boolean,
        hideOnline: Boolean,
        hideLastSeen: Boolean,
        hideVisitors: Boolean,
        whoCanMessage: String,
        whoCanGuest: String,
        whoCanFollow: String,
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("publicUsers").document(uid).update(
                mapOf(
                    "privateAccount" to privateAccount,
                    "hideOnline" to hideOnline,
                    "hideLastSeen" to hideLastSeen,
                    "hideVisitors" to hideVisitors,
                    "whoCanMessage" to whoCanMessage,
                    "whoCanGuest" to whoCanGuest,
                    "whoCanFollow" to whoCanFollow,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "publicUsers/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun updatePrivatePreferences(
        notifMessages: Boolean,
        notifFollows: Boolean,
        notifGifts: Boolean,
        notifLive: Boolean,
        notifPk: Boolean,
        notifPush: Boolean,
        themeMode: String,
        motionLevel: String,
        language: String,
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("privateUsers").document(uid).update(
                mapOf(
                    "notifMessages" to notifMessages,
                    "notifFollows" to notifFollows,
                    "notifGifts" to notifGifts,
                    "notifLive" to notifLive,
                    "notifPk" to notifPk,
                    "notifPush" to notifPush,
                    "themeMode" to themeMode,
                    "motionLevel" to motionLevel,
                    "language" to language,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "privateUsers/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun claimDailyBonus(): Result<Long> {
        return try {
            val uid = requireUserId()
            val privateRef = db.collection("privateUsers").document(uid)
            val txRef = db.collection("coinTransactions").document()
            val notifRef = db.collection("notifications").document(uid).collection("items").document()

            val newBalance = db.runTransaction { tx ->
                val snap = tx.get(privateRef)
                val lastClaim = snap.getTimestamp("dailyBonusClaimedAt")
                val nowMs = System.currentTimeMillis()
                if (lastClaim != null && (nowMs - lastClaim.toDate().time) < 20 * 60 * 60 * 1000L) {
                    throw IllegalStateException("Günlük bonusunu zaten aldın. Yarın tekrar gel!")
                }
                val currentBal = (snap.get("coinBalance") as? Number)?.toLong() ?: 0L
                val streak = (snap.get("dailyBonusStreak") as? Number)?.toInt() ?: 0
                val updated = currentBal + 100L
                tx.update(
                    privateRef,
                    mapOf(
                        "coinBalance" to updated,
                        "dailyBonusStreak" to (streak + 1),
                        "dailyBonusClaimedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "targetUid" to uid,
                        "actorUid" to uid,
                        "actorName" to currentDisplayName(),
                        "txType" to "DAILY_BONUS",
                        "amount" to 100L,
                        "note" to "Günlük giriş bonusu (+100 jeton)",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to uid,
                        "actorUid" to uid,
                        "actorName" to "ECHOLİVE",
                        "type" to "DAILY_BONUS",
                        "title" to "Günlük Bonus Alındı!",
                        "body" to "Hesabına +100 jeton eklendi. Seri: ${streak + 1} gün.",
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                updated
            }.await()
            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "privateUsers/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun markNotificationSeen(notifId: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            db.collection("notifications").document(uid).collection("items").document(notifId)
                .update("seen", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/${auth.currentUser?.uid}/items/$notifId")
            Result.failure(e)
        }
    }

    suspend fun toggleBlockUser(targetUid: String, block: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("privateUsers").document(uid)
            ref.update(
                mapOf(
                    "blockedUids" to if (block) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "privateUsers/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetUid: String,
        targetType: String,
        targetId: String,
        reason: String,
        details: String,
    ): Result<Unit> {
        if (reason.trim().length < 2) return Result.failure(IllegalArgumentException("Şikayet nedeni belirtin."))
        return try {
            val uid = requireUserId()
            db.collection("reports").document().set(
                mapOf(
                    "reporterUid" to uid,
                    "targetUid" to targetUid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to reason.trim().take(60),
                    "details" to details.trim().take(500),
                    "status" to "OPEN",
                    "resolutionNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    suspend fun deactivateAccount(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("publicUsers").document(uid),
                mapOf("deactivated" to true, "liveNow" to false, "onlineNow" to false, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("privateUsers").document(uid),
                mapOf("deactivated" to true, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "publicUsers/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes user's public/private profile docs and Firebase Auth account.
     * Note: If Firebase requires recent login, returns a friendly Turkish error telling user to re-login.
     */
    suspend fun deleteAccountPermanently(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: throw IllegalStateException("Aktif oturum bulunamadı.")
            val uid = user.uid
            // Clean up profile documents first while still authenticated
            val batch = db.batch()
            batch.delete(db.collection("publicUsers").document(uid))
            batch.delete(db.collection("privateUsers").document(uid))
            batch.commit().await()
            // Delete Auth account
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}")
            val msg = if (e.message?.contains("RECENT_LOGIN", ignoreCase = true) == true) {
                "Güvenlik nedeniyle hesabınızı silmeden önce çıkış yapıp yeniden Google ile giriş yapın."
            } else {
                friendlyErrorMessage(e)
            }
            Result.failure(IllegalStateException(msg, e))
        }
    }
}
