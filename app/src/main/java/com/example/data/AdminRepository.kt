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

class AdminRepository(private val db: FirebaseFirestore) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Önce Google ile giriş yapın.")

    fun observeAllPrivateUsers(): Flow<List<PrivateUser>> = flow {
        requireUserId()
        emitAll(
            db.collection("privateUsers")
                .snapshots()
                .map { it.toObjects(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapError(error, OperationType.LIST, "privateUsers") }
        )
    }

    fun observeReports(): Flow<List<ReportItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapError(error, OperationType.LIST, "reports") }
        )
    }

    fun observeSecurityLogs(): Flow<List<SecurityLog>> = flow {
        requireUserId()
        emitAll(
            db.collection("securityLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { it.toObjects(SecurityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error -> unwrapError(error, OperationType.LIST, "securityLogs") }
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

    /**
     * Founder / Admin coin management: grants or deducts coins on any user's
     * protected /privateUsers doc, records immutable ledger + security log + notification.
     */
    suspend fun adjustUserCoins(
        admin: PublicUser,
        targetUid: String,
        targetName: String,
        delta: Long,
        note: String,
    ): Result<Long> {
        if (delta == 0L) return Result.failure(IllegalArgumentException("Tutar 0 olamaz."))
        val cleanNote = note.trim().ifBlank {
            if (delta > 0) "Kurucu jeton tanımlaması" else "Kurucu jeton düzenlemesi"
        }.take(200)
        return try {
            val actorUid = requireUserId()
            val privateRef = db.collection("privateUsers").document(targetUid)
            val txRef = db.collection("coinTransactions").document()
            val logRef = db.collection("securityLogs").document()
            val notifRef = db.collection("notifications").document(targetUid).collection("items").document()

            val updatedBalance = db.runTransaction { tx ->
                val snap = tx.get(privateRef)
                val current = (snap.get("coinBalance") as? Number)?.toLong() ?: 0L
                val totalRec = (snap.get("totalCoinsReceived") as? Number)?.toLong() ?: 0L
                val next = (current + delta).coerceAtLeast(0L)
                val nextRec = if (delta > 0) totalRec + delta else totalRec
                tx.update(
                    privateRef,
                    mapOf(
                        "coinBalance" to next,
                        "totalCoinsReceived" to nextRec,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "targetUid" to targetUid,
                        "actorUid" to actorUid,
                        "actorName" to admin.displayName.take(40),
                        "txType" to (if (delta > 0) "ADMIN_GRANT" else "ADMIN_DEDUCT"),
                        "amount" to delta,
                        "note" to cleanNote,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    logRef,
                    mapOf(
                        "actorUid" to actorUid,
                        "actorName" to admin.displayName.take(40),
                        "action" to (if (delta > 0) "COIN_GRANT" else "COIN_DEDUCT"),
                        "targetUid" to targetUid,
                        "detail" to "$targetName kullanıcısına ${if (delta > 0) "+$delta" else "$delta"} jeton ($cleanNote)".take(290),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                tx.set(
                    notifRef,
                    mapOf(
                        "recipientUid" to targetUid,
                        "actorUid" to actorUid,
                        "actorName" to admin.displayName.take(40),
                        "type" to "COIN_GRANT",
                        "title" to if (delta > 0) "Jeton Yüklendi! 💰" else "Jeton Güncellemesi",
                        "body" to "${if (delta > 0) "+$delta" else "$delta"} jeton hesabına işlendi: $cleanNote".take(230),
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                next
            }.await()
            Result.success(updatedBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "privateUsers/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun setUserVipAndBadges(
        admin: PublicUser,
        targetUid: String,
        targetName: String,
        vipLevel: Int,
        badges: List<String>,
    ): Result<Unit> {
        val safeVip = vipLevel.coerceIn(1, 10)
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("publicUsers").document(targetUid),
                mapOf(
                    "vipLevel" to safeVip,
                    "badges" to badges.distinct().take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("securityLogs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to admin.displayName.take(40),
                    "action" to "VIP_BADGE_UPDATE",
                    "targetUid" to targetUid,
                    "detail" to "$targetName VIP $safeVip ve ${badges.size} rozet olarak güncellendi.".take(290),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("notifications").document(targetUid).collection("items").document(),
                mapOf(
                    "recipientUid" to targetUid,
                    "actorUid" to actorUid,
                    "actorName" to admin.displayName.take(40),
                    "type" to "VIP_UP",
                    "title" to "VIP Seviyen Güncellendi!",
                    "body" to "Artık VIP $safeVip seviyesindesin. Yeni rozetlerini profilinde gör!",
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "publicUsers/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun setUserRole(admin: PublicUser, target: PublicUser, newRole: String): Result<Unit> {
        if (!admin.isFounder) return Result.failure(IllegalStateException("Rol ataması yalnızca Kurucu tarafından yapılabilir."))
        if (target.isFounder) return Result.failure(IllegalArgumentException("Kurucu rolü değiştirilemez."))
        val safeRole = when (newRole) {
            "admin", "moderator", "user" -> newRole
            else -> return Result.failure(IllegalArgumentException("Geçersiz rol seçimi."))
        }
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            val adminRef = db.collection("admins").document(target.userId)
            if (safeRole == "admin") {
                batch.set(
                    adminRef,
                    mapOf(
                        "uid" to target.userId,
                        "grantedBy" to actorUid,
                        "role" to "admin",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.delete(adminRef)
            }
            val cleanedBadges = target.badges.filterNot { it == "admin" || it == "moderator" || it == "founder" }
            val newBadges = when (safeRole) {
                "admin" -> (cleanedBadges + "admin").distinct().take(40)
                "moderator" -> (cleanedBadges + "moderator").distinct().take(40)
                else -> cleanedBadges.take(40)
            }
            val roleLabel = when (safeRole) {
                "admin" -> "Admin"
                "moderator" -> "Moderatör"
                else -> "Üye"
            }
            batch.update(
                db.collection("publicUsers").document(target.userId),
                mapOf(
                    "role" to safeRole,
                    "badges" to newBadges,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("securityLogs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to admin.displayName.take(40),
                    "action" to "ROLE_UPDATE",
                    "targetUid" to target.userId,
                    "detail" to "${target.displayName} rolü $roleLabel olarak güncellendi.".take(290),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("notifications").document(target.userId).collection("items").document(),
                mapOf(
                    "recipientUid" to target.userId,
                    "actorUid" to actorUid,
                    "actorName" to admin.displayName.take(40),
                    "type" to "SYSTEM",
                    "title" to "Rolün Güncellendi!",
                    "body" to "Kurucu tarafından yeni rolün: $roleLabel",
                    "seen" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "admins/${target.userId}")
            Result.failure(e)
        }
    }

    suspend fun toggleBanUser(admin: PublicUser, target: PublicUser, ban: Boolean): Result<Unit> {
        if (target.isFounder) return Result.failure(IllegalArgumentException("Kurucu yasaklanamaz."))
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("publicUsers").document(target.userId),
                mapOf("banned" to ban, "liveNow" to false, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("securityLogs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to admin.displayName.take(40),
                    "action" to if (ban) "BAN_USER" else "UNBAN_USER",
                    "targetUid" to target.userId,
                    "detail" to "${target.displayName} ${if (ban) "yasaklandı" else "yasağı kaldırıldı"}.".take(290),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "publicUsers/${target.userId}")
            Result.failure(e)
        }
    }

    suspend fun resolveReport(admin: PublicUser, reportId: String, status: String, note: String): Result<Unit> {
        return try {
            val actorUid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("reports").document(reportId),
                mapOf(
                    "status" to status,
                    "resolutionNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("securityLogs").document(),
                mapOf(
                    "actorUid" to actorUid,
                    "actorName" to admin.displayName.take(40),
                    "action" to "RESOLVE_REPORT",
                    "targetUid" to reportId,
                    "detail" to "Şikayet durumu: $status".take(290),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun publishAnnouncement(admin: PublicUser, title: String, body: String, severity: String): Result<Unit> {
        if (title.trim().length < 2 || body.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Başlık ve içerik girin."))
        }
        return try {
            val actorUid = requireUserId()
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.trim().take(100),
                    "body" to body.trim().take(600),
                    "severity" to severity,
                    "authorUid" to actorUid,
                    "authorName" to admin.displayName.take(40),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }
}
