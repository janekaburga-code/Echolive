package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class EchoViewModel(
    val currentUserId: String,
    db: FirebaseFirestore,
) : ViewModel() {

    val userRepo = UserRepository(db)
    val socialRepo = SocialRepository(db)
    val liveRepo = LiveAndPkRepository(db)
    val adminRepo = AdminRepository(db)
    val transportService: LiveTransportService = EchoLiveTransportService()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _founderWelcome = MutableStateFlow(false)
    val founderWelcome: StateFlow<Boolean> = _founderWelcome.asStateFlow()

    private val _isProvisioned = MutableStateFlow(false)
    val isProvisioned: StateFlow<Boolean> = _isProvisioned.asStateFlow()

    private val _provisionError = MutableStateFlow<String?>(null)
    val provisionError: StateFlow<String?> = _provisionError.asStateFlow()

    // Active sub-flows keyed by selected IDs
    private val _activeStreamId = MutableStateFlow<String?>(null)
    private val _activeConversationId = MutableStateFlow<String?>(null)
    private val _activePkBattleId = MutableStateFlow<String?>(null)

    private fun <T> Flow<T>.toSafeState(initial: T): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val myPublicProfile: StateFlow<PublicUser?> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(null) else userRepo.observePublicUser(currentUserId)
        }.toSafeState(null)

    val myPrivateProfile: StateFlow<PrivateUser?> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(null) else userRepo.observePrivateUser(currentUserId)
        }.toSafeState(null)

    val activeUsers: StateFlow<List<PublicUser>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else userRepo.observeActiveUsers()
        }.toSafeState(emptyList())

    val liveStreams: StateFlow<List<LiveStream>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else liveRepo.observeLiveStreams()
        }.toSafeState(emptyList())

    val myStreams: StateFlow<List<LiveStream>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else liveRepo.observeMyStreams(currentUserId)
        }.toSafeState(emptyList())

    val activePkBattles: StateFlow<List<PkBattle>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else liveRepo.observeActivePkBattles()
        }.toSafeState(emptyList())

    val following: StateFlow<List<FollowEdge>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else socialRepo.observeFollowing(currentUserId)
        }.toSafeState(emptyList())

    val followers: StateFlow<List<FollowEdge>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else socialRepo.observeFollowers(currentUserId)
        }.toSafeState(emptyList())

    val friendRequests: StateFlow<List<FriendRequestItem>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else socialRepo.observeFriendRequests(currentUserId)
        }.toSafeState(emptyList())

    val friendships: StateFlow<List<FriendshipItem>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else socialRepo.observeFriendships(currentUserId)
        }.toSafeState(emptyList())

    val conversations: StateFlow<List<Conversation>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else socialRepo.observeConversations(currentUserId)
        }.toSafeState(emptyList())

    val coinTransactions: StateFlow<List<CoinTransaction>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else userRepo.observeCoinTransactions(currentUserId)
        }.toSafeState(emptyList())

    val notifications: StateFlow<List<AppNotification>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else userRepo.observeNotifications(currentUserId)
        }.toSafeState(emptyList())

    val announcements: StateFlow<List<Announcement>> =
        _isProvisioned.flatMapLatest { ready ->
            if (!ready) flowOf(emptyList()) else userRepo.observeAnnouncements()
        }.toSafeState(emptyList())

    // Admin streams (active only when user is founder/admin)
    private val isAdminFlow: Flow<Boolean> = myPublicProfile.map { it?.isAdminRole == true }.distinctUntilChanged()

    val adminPrivateUsers: StateFlow<List<PrivateUser>> =
        isAdminFlow.flatMapLatest { ok ->
            if (!ok) flowOf(emptyList()) else adminRepo.observeAllPrivateUsers()
        }.toSafeState(emptyList())

    val adminReports: StateFlow<List<ReportItem>> =
        isAdminFlow.flatMapLatest { ok ->
            if (!ok) flowOf(emptyList()) else adminRepo.observeReports()
        }.toSafeState(emptyList())

    val adminSecurityLogs: StateFlow<List<SecurityLog>> =
        isAdminFlow.flatMapLatest { ok ->
            if (!ok) flowOf(emptyList()) else adminRepo.observeSecurityLogs()
        }.toSafeState(emptyList())

    // Active Stream room observers
    val activeStream: StateFlow<LiveStream?> =
        _activeStreamId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else liveRepo.observeStream(id)
        }.toSafeState(null)

    val activeStreamChat: StateFlow<List<StreamChatMessage>> =
        _activeStreamId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else liveRepo.observeStreamChat(id)
        }.toSafeState(emptyList())

    val activeStreamGuests: StateFlow<List<StreamGuest>> =
        _activeStreamId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else liveRepo.observeStreamGuests(id)
        }.toSafeState(emptyList())

    val activeGiftEvents: StateFlow<List<GiftEvent>> =
        _activeStreamId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else liveRepo.observeGiftEvents(id)
        }.toSafeState(emptyList())

    val activePkBattle: StateFlow<PkBattle?> =
        _activePkBattleId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else liveRepo.observePkBattle(id)
        }.toSafeState(null)

    val activeMessages: StateFlow<List<ChatMessage>> =
        _activeConversationId.flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else socialRepo.observeMessages(id)
        }.toSafeState(emptyList())

    val unreadNotifCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.seen } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val pendingFriendReqCount: StateFlow<Int> = friendRequests
        .map { list -> list.count { it.status == "PENDING" && it.toUid == currentUserId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    init {
        provisionAccount()
    }

    fun provisionAccount() {
        viewModelScope.launch {
            _provisionError.value = null
            userRepo.ensureAccountProvisioned()
                .onSuccess { isFounder ->
                    _isProvisioned.value = true
                    if (isFounder) {
                        _founderWelcome.value = true
                    }
                }
                .onFailure { err ->
                    _provisionError.value = friendlyErrorMessage(err)
                }
        }
    }

    fun dismissFounderWelcome() {
        _founderWelcome.value = false
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun selectStream(streamId: String?) {
        _activeStreamId.value = streamId
        if (streamId != null) {
            transportService.prepareRoom("echo_${streamId.take(12)}")
        } else {
            transportService.disconnect()
        }
    }

    fun selectPkBattle(battleId: String?) {
        _activePkBattleId.value = battleId
    }

    fun selectConversation(convId: String?) {
        _activeConversationId.value = convId
        if (!convId.isNullOrBlank()) {
            viewModelScope.launch { socialRepo.markConversationRead(convId) }
        }
    }

    fun isFollowing(targetUid: String): Boolean =
        following.value.any { it.targetUid == targetUid }

    fun isFriend(targetUid: String): Boolean =
        friendships.value.any { targetUid in it.memberUids }

    fun hasPendingOutgoingRequest(targetUid: String): Boolean =
        friendRequests.value.any { it.fromUid == currentUserId && it.toUid == targetUid && it.status == "PENDING" }

    fun toggleFollow(target: PublicUser) {
        val me = myPublicProfile.value ?: return
        val currently = isFollowing(target.userId)
        viewModelScope.launch {
            socialRepo.toggleFollow(me, target, currently)
                .onSuccess { nowFollowing ->
                    showToast(if (nowFollowing) "${target.displayName} takip edildi" else "Takipten çıkıldı")
                }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun sendFriendRequest(target: PublicUser) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            socialRepo.sendFriendRequest(me, target)
                .onSuccess { showToast("Arkadaşlık isteği gönderildi!") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun respondFriendRequest(request: FriendRequestItem, accept: Boolean) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            socialRepo.respondFriendRequest(request, accept, me)
                .onSuccess { showToast(if (accept) "Artık arkadaşsınız! 🤝" else "İstek reddedildi.") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun openChatWith(target: PublicUser, onOpened: (String) -> Unit) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            socialRepo.openOrCreateConversation(me, target, isFriend(target.userId))
                .onSuccess { convId ->
                    selectConversation(convId)
                    onOpened(convId)
                }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun sendDm(convId: String, otherUid: String, text: String, msgType: String = "TEXT", mediaRef: String? = null, voiceSec: Int? = null) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            socialRepo.sendDirectMessage(convId, otherUid, me, text, msgType, mediaRef, voiceSec)
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun claimDailyBonus() {
        viewModelScope.launch {
            userRepo.claimDailyBonus()
                .onSuccess { showToast("Günlük bonus alındı! Yeni bakiye: $it jeton") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarPreset: Int,
        coverPreset: Int,
        frameId: String,
        avatarUrl: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            userRepo.updateProfile(displayName, username, bio, avatarPreset, coverPreset, frameId, avatarUrl)
                .onSuccess {
                    showToast("Profil güncellendi ✨")
                    onSuccess()
                }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun submitReport(targetUid: String, targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            userRepo.submitReport(targetUid, targetType, targetId, reason, details)
                .onSuccess { showToast("Şikayetiniz incelemeye alındı.") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun toggleBlock(targetUid: String, block: Boolean) {
        viewModelScope.launch {
            userRepo.toggleBlockUser(targetUid, block)
                .onSuccess { showToast(if (block) "Kullanıcı engellendi." else "Engel kaldırıldı.") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun startStream(title: String, category: String, rules: String, serverUrl: String, onStarted: (String) -> Unit) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            liveRepo.startStream(me, title, category, rules, serverUrl)
                .onSuccess { streamId ->
                    selectStream(streamId)
                    transportService.markPublishing()
                    showToast("Canlı yayın başladı! 🎙️")
                    onStarted(streamId)
                }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun endStream(streamId: String, onEnded: () -> Unit = {}) {
        viewModelScope.launch {
            liveRepo.endStream(streamId)
                .onSuccess {
                    selectStream(null)
                    selectPkBattle(null)
                    showToast("Yayın sonlandırıldı.")
                    onEnded()
                }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun sendGift(stream: LiveStream, gift: GiftDef, qty: Int, onSent: (GiftDef) -> Unit = {}) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            liveRepo.sendGift(stream, me, gift, qty)
                .onSuccess {
                    onSent(gift)
                }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    // Admin actions
    fun adminAdjustCoins(target: PublicUser, delta: Long, note: String, onDone: () -> Unit = {}) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            adminRepo.adjustUserCoins(me, target.userId, target.displayName, delta, note)
                .onSuccess { newBal ->
                    showToast("${target.displayName} yeni bakiye: $newBal jeton")
                    onDone()
                }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun adminUpdateVip(target: PublicUser, vipLevel: Int, badges: List<String>) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            adminRepo.setUserVipAndBadges(me, target.userId, target.displayName, vipLevel, badges)
                .onSuccess { showToast("${target.displayName} VIP $vipLevel olarak güncellendi.") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun adminSetRole(target: PublicUser, newRole: String) {
        val me = myPublicProfile.value ?: return
        val label = when (newRole) {
            "admin" -> "Admin"
            "moderator" -> "Moderatör"
            else -> "Üye"
        }
        viewModelScope.launch {
            adminRepo.setUserRole(me, target, newRole)
                .onSuccess { showToast("${target.displayName} rolü $label olarak güncellendi.") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun adminToggleBan(target: PublicUser, ban: Boolean) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            adminRepo.toggleBanUser(me, target, ban)
                .onSuccess { showToast(if (ban) "Kullanıcı yasaklandı." else "Yasak kaldırıldı.") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun adminPublishAnnouncement(title: String, body: String, severity: String) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            adminRepo.publishAnnouncement(me, title, body, severity)
                .onSuccess { showToast("Sistem duyurusu yayınlandı!") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }

    fun adminResolveReport(reportId: String, status: String, note: String) {
        val me = myPublicProfile.value ?: return
        viewModelScope.launch {
            adminRepo.resolveReport(me, reportId, status, note)
                .onSuccess { showToast("Şikayet güncellendi: $status") }
                .onFailure { showToast(friendlyErrorMessage(it)) }
        }
    }
}
