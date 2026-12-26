package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PublicUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val echoId: String = "",
    val displayName: String = "",
    val username: String = "",
    val bio: String = "",
    val avatarUrl: String? = null,
    val coverUrl: String? = null,
    val avatarPreset: Int = 0,
    val coverPreset: Int = 0,
    val frameId: String = "default",
    val role: String = "user",
    val vipLevel: Int = 1,
    val xp: Long = 0L,
    val badges: List<String> = emptyList(),
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val friendsCount: Long = 0L,
    val totalLikes: Long = 0L,
    val totalGiftPoints: Long = 0L,
    val totalStreams: Long = 0L,
    val totalStreamMinutes: Long = 0L,
    val pkWins: Long = 0L,
    val pkLosses: Long = 0L,
    val pkStreak: Long = 0L,
    val liveNow: Boolean = false,
    val onlineNow: Boolean = false,
    val privateAccount: Boolean = false,
    val hideOnline: Boolean = false,
    val hideLastSeen: Boolean = false,
    val hideVisitors: Boolean = false,
    val whoCanMessage: String = "EVERYONE",
    val whoCanGuest: String = "EVERYONE",
    val whoCanFollow: String = "EVERYONE",
    val banned: Boolean = false,
    val deactivated: Boolean = false,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isFounder: Boolean get() = role == "founder"
    val isAdminRole: Boolean get() = role == "founder" || role == "admin"
    val isModerator: Boolean get() = role == "moderator"
    val level: Int get() = (xp / 500L).toInt() + 1
    val levelProgress: Float get() = ((xp % 500L).toFloat() / 500f).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val coinBalance: Long = 0L,
    val totalCoinsSpent: Long = 0L,
    val totalCoinsReceived: Long = 0L,
    val dailyBonusStreak: Int = 0,
    val dailyBonusClaimedAt: Timestamp? = null,
    val blockedUids: List<String> = emptyList(),
    val mutedConvIds: List<String> = emptyList(),
    val notifMessages: Boolean = true,
    val notifFollows: Boolean = true,
    val notifGifts: Boolean = true,
    val notifLive: Boolean = true,
    val notifPk: Boolean = true,
    val notifPush: Boolean = true,
    val themeMode: String = "DARK",
    val motionLevel: String = "HIGH",
    val language: String = "tr",
    val deactivated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerUid: String = "",
    val targetUid: String = "",
    val followerName: String = "",
    val followerUsername: String = "",
    val followerAvatarPreset: Int = 0,
    val targetName: String = "",
    val targetUsername: String = "",
    val targetAvatarPreset: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendRequestItem(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val memberUids: List<String> = emptyList(),
    val fromName: String = "",
    val fromUsername: String = "",
    val fromAvatarPreset: Int = 0,
    val toName: String = "",
    val toUsername: String = "",
    val toAvatarPreset: Int = 0,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendshipItem(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val userA: String = "",
    val userB: String = "",
    val userAName: String = "",
    val userAUsername: String = "",
    val userBName: String = "",
    val userBUsername: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberUsernames: Map<String, String> = emptyMap(),
    val memberAvatars: Map<String, Long> = emptyMap(),
    val status: String = "ACTIVE",
    val requestedBy: String? = null,
    val lastMessageText: String = "",
    val lastMessageType: String = "TEXT",
    val lastSenderUid: String? = null,
    val lastReadBy: Map<String, Timestamp> = emptyMap(),
    val mutedBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val msgType: String = "TEXT",
    val mediaRef: String? = null,
    val voiceDurationSec: Int? = null,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LiveStream(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val hostUsername: String = "",
    val hostAvatarPreset: Int = 0,
    val hostAvatarUrl: String? = null,
    val hostVipLevel: Int = 1,
    val hostRole: String = "user",
    val title: String = "",
    val category: String = "Sohbet",
    val status: String = "LIVE",
    val viewerCount: Long = 1L,
    val likeCount: Long = 0L,
    val giftPoints: Long = 0L,
    val guestCount: Int = 0,
    val pkActive: Boolean = false,
    val pkBattleId: String? = null,
    val rulesText: String = "Saygılı ve keyifli bir yayın olsun.",
    val transportMode: String = "CAMERAX_LOCAL",
    val livekitRoomName: String = "",
    val moderatorUids: List<String> = emptyList(),
    val mutedUids: List<String> = emptyList(),
    val kickedUids: List<String> = emptyList(),
    val featured: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val endedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StreamChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderVipLevel: Int = 1,
    val senderRole: String = "user",
    val text: String = "",
    val msgType: String = "CHAT",
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StreamGuest(
    @DocumentId val id: String = "",
    val guestUid: String = "",
    val hostUid: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarPreset: Int = 0,
    val vipLevel: Int = 1,
    val slotIndex: Int = 1,
    val status: String = "REQUESTED",
    val micOn: Boolean = true,
    val cameraOn: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GiftEvent(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderAvatarPreset: Int = 0,
    val senderVipLevel: Int = 1,
    val receiverUid: String = "",
    val giftId: String = "",
    val giftName: String = "",
    val giftEmoji: String = "🎁",
    val quantity: Int = 1,
    val unitCost: Long = 10L,
    val totalCost: Long = 10L,
    val rarity: String = "COMMON",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PkBattle(
    @DocumentId val id: String = "",
    val mode: String = "1V1",
    val durationSec: Int = 60,
    val status: String = "ACTIVE",
    val hostUid: String = "",
    val hostName: String = "",
    val hostAvatarPreset: Int = 0,
    val opponentUid: String = "",
    val opponentName: String = "",
    val opponentAvatarPreset: Int = 0,
    val streamId: String = "",
    val participantUids: List<String> = emptyList(),
    val leftTeamUids: List<String> = emptyList(),
    val rightTeamUids: List<String> = emptyList(),
    val leftScore: Long = 0L,
    val rightScore: Long = 0L,
    val leftLikes: Long = 0L,
    val rightLikes: Long = 0L,
    val leftGifts: Long = 0L,
    val rightGifts: Long = 0L,
    val winnerSide: String = "NONE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CoinTransaction(
    @DocumentId val id: String = "",
    val targetUid: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val txType: String = "ADMIN_GRANT",
    val amount: Long = 0L,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val type: String = "SYSTEM",
    val title: String = "",
    val body: String = "",
    val targetId: String? = null,
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val targetUid: String = "",
    val targetType: String = "USER",
    val targetId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val severity: String = "INFO",
    val authorUid: String = "",
    val authorName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SecurityLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val action: String = "",
    val targetUid: String? = null,
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

// Static Catalogs (Reference Definitions — NOT demo user data)
data class GiftDef(
    val id: String,
    val name: String,
    val emoji: String,
    val cost: Long,
    val rarity: String,
    val isFullScreen: Boolean = false,
)

data class BadgeDef(
    val id: String,
    val label: String,
    val description: String,
    val emoji: String,
)

data class FrameDef(
    val id: String,
    val label: String,
    val minVip: Int,
)

data class CoinPackageInfo(
    val id: String,
    val coins: Long,
    val bonus: Long,
    val label: String,
)

object EchoCatalog {
    val streamCategories = listOf(
        "Tümü", "Sohbet", "Müzik", "Oyun", "PK Arena", "Eğlence", "Sanat", "Podcast", "Dans", "VIP"
    )

    val gifts = listOf(
        GiftDef("heart", "Kalp", "❤️", 1L, "COMMON"),
        GiftDef("rose", "Gül", "🌹", 10L, "COMMON"),
        GiftDef("chocolate", "Çikolata", "🍫", 25L, "COMMON"),
        GiftDef("panda", "Panda", "🐼", 50L, "RARE"),
        GiftDef("cat", "Kedi", "🐱", 80L, "RARE"),
        GiftDef("lion", "Aslan", "🦁", 250L, "EPIC", true),
        GiftDef("sportscar", "Spor Araba", "🏎️", 600L, "EPIC", true),
        GiftDef("yacht", "Yat", "🛥️", 1200L, "LEGENDARY", true),
        GiftDef("dragon", "Ejderha", "🐉", 2500L, "LEGENDARY", true),
        GiftDef("meteor", "Meteor", "☄️", 4000L, "LEGENDARY", true),
        GiftDef("galaxy", "Galaxy", "🌌", 6500L, "VIP", true),
        GiftDef("crown", "Kraliyet Tacı", "👑", 10000L, "VIP", true),
        GiftDef("vip_throne", "VIP Tahtı", "💎", 20000L, "VIP", true),
    )

    val badges = listOf(
        BadgeDef("founder", "Kurucu", "ECHOLİVE ilk kurucu hesabı", "👑"),
        BadgeDef("admin", "Yönetici", "Platform yöneticisi", "🛡️"),
        BadgeDef("moderator", "Moderatör", "Topluluk moderatörü", "⚔️"),
        BadgeDef("pioneer", "Öncü", "İlk üyeler arasında", "⚡"),
        BadgeDef("newcomer", "Yeni Üye", "ECHOLİVE topluluğuna katıldı", "✨"),
        BadgeDef("vip_10", "VIP 10", "Zirve VIP seviyesi", "💎"),
        BadgeDef("social_star", "Sosyal Yıldız", "10+ arkadaş edindi", "🤝"),
        BadgeDef("broadcaster", "Yayıncı", "İlk canlı yayınını açtı", "🎙️"),
        BadgeDef("pk_champ", "PK Şampiyonu", "PK savaş galibi", "⚔️"),
        BadgeDef("gift_legend", "Hediye Efsanesi", "Yüksek hediye puanı", "🎁"),
        BadgeDef("verified", "Onaylı", "Topluluk tarafından onaylı", "✔️"),
    )

    val frames = listOf(
        FrameDef("default", "Standart", 1),
        FrameDef("neon_cyan", "Neon Dalga", 1),
        FrameDef("violet_pulse", "Mor Nabız", 2),
        FrameDef("magenta_glow", "Magenta Aura", 4),
        FrameDef("royal_gold", "Kraliyet Altın", 7),
        FrameDef("founder_cosmos", "Kurucu Kozmos", 10),
    )

    val coinPackages = listOf(
        CoinPackageInfo("starter", 500, 50, "Başlangıç Paketi"),
        CoinPackageInfo("popular", 2000, 300, "Popüler Paket"),
        CoinPackageInfo("creator", 5000, 1000, "Yayıncı Paketi"),
        CoinPackageInfo("vip_box", 15000, 4000, "VIP Efsane"),
    )

    val quickEmojis = listOf("🔥", "💜", "👏", "😍", "🎉", "😂", "👑", "✨", "⚡", "🌹", "💎", "🤝")

    fun badgeFor(id: String): BadgeDef =
        badges.firstOrNull { it.id == id } ?: BadgeDef(id, id, "Özel rozet", "🏅")

    fun vipTitle(level: Int): String = "VIP ${level.coerceIn(1, 10)}"
    fun vipBonusPercent(level: Int): Int = level.coerceIn(1, 10) * 5
}

fun pairId(a: String, b: String): String =
    if (a <= b) "${a}_${b}" else "${b}_${a}"

fun formatCompactCount(value: Long): String = when {
    value >= 1_000_000 -> String.format(java.util.Locale.US, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(java.util.Locale.US, "%.1fK", value / 1_000.0)
    else -> value.toString()
}
