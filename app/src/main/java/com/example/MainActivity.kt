package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performSignOut
import com.example.data.*
import com.example.ui.EchoViewModel
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EchoLiveRoot()
        }
    }
}

private sealed interface OverlayRoute {
    data object None : OverlayRoute
    data object GoLiveSetup : OverlayRoute
    data class LiveRoom(val streamId: String) : OverlayRoute
    data class ChatThread(val convId: String, val otherUid: String, val otherName: String) : OverlayRoute
    data class UserProfile(val uid: String) : OverlayRoute
    data object Settings : OverlayRoute
    data object Notifications : OverlayRoute
    data object StreamerPanel : OverlayRoute
    data object AdminCoinPanel : OverlayRoute
}

@Composable
private fun EchoLiveRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        EchoLiveTheme(themeMode = "DARK", motionLevel = "HIGH") {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            val context = LocalContext.current
            val db = remember(context) {
                FirebaseFirestore.getInstance(
                    context.applicationContext.getString(R.string.firestore_database_id)
                )
            }
            val vm: EchoViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer { EchoViewModel(currentUserId = uid, db = db) }
                },
            )
            EchoAuthenticatedApp(vm = vm, onSignedOut = { currentUser = null })
        }
    }
}

@Composable
private fun EchoAuthenticatedApp(
    vm: EchoViewModel,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isProvisioned by vm.isProvisioned.collectAsStateWithLifecycle()
    val provisionError by vm.provisionError.collectAsStateWithLifecycle()
    val founderWelcome by vm.founderWelcome.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

    val me by vm.myPublicProfile.collectAsStateWithLifecycle()
    val privateUser by vm.myPrivateProfile.collectAsStateWithLifecycle()
    val activeUsers by vm.activeUsers.collectAsStateWithLifecycle()
    val liveStreams by vm.liveStreams.collectAsStateWithLifecycle()
    val myStreams by vm.myStreams.collectAsStateWithLifecycle()
    val pkBattles by vm.activePkBattles.collectAsStateWithLifecycle()
    val following by vm.following.collectAsStateWithLifecycle()
    val followers by vm.followers.collectAsStateWithLifecycle()
    val friendRequests by vm.friendRequests.collectAsStateWithLifecycle()
    val friendships by vm.friendships.collectAsStateWithLifecycle()
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val coinTransactions by vm.coinTransactions.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val announcements by vm.announcements.collectAsStateWithLifecycle()
    val unreadNotifs by vm.unreadNotifCount.collectAsStateWithLifecycle()

    val activeStream by vm.activeStream.collectAsStateWithLifecycle()
    val activeStreamChat by vm.activeStreamChat.collectAsStateWithLifecycle()
    val activeStreamGuests by vm.activeStreamGuests.collectAsStateWithLifecycle()
    val activeGiftEvents by vm.activeGiftEvents.collectAsStateWithLifecycle()
    val activePkBattle by vm.activePkBattle.collectAsStateWithLifecycle()
    val activeMessages by vm.activeMessages.collectAsStateWithLifecycle()

    val adminPrivateUsers by vm.adminPrivateUsers.collectAsStateWithLifecycle()
    val adminReports by vm.adminReports.collectAsStateWithLifecycle()
    val adminSecurityLogs by vm.adminSecurityLogs.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var showEditProfile by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val followingUids = remember(following) { following.map { it.targetUid }.toSet() }
    val friendUids = remember(friendships, vm.currentUserId) {
        friendships.mapNotNull { fr -> fr.memberUids.firstOrNull { it != vm.currentUserId } }.toSet()
    }
    val pendingOutgoingUids = remember(friendRequests, vm.currentUserId) {
        friendRequests.filter { it.status == "PENDING" && it.fromUid == vm.currentUserId }.map { it.toUid }.toSet()
    }

    // Keep PK observer synced with active stream
    LaunchedEffect(activeStream?.pkBattleId) {
        vm.selectPkBattle(activeStream?.pkBattleId)
    }

    EchoLiveTheme(
        themeMode = privateUser?.themeMode ?: "DARK",
        motionLevel = privateUser?.motionLevel ?: "HIGH",
    ) {
        EchoBackdrop {
            if (!isProvisioned) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (provisionError != null) {
                        GlassCard(modifier = Modifier.padding(24.dp)) {
                            Text("Bağlantı Hatası", style = MaterialTheme.typography.titleLarge, color = LiveCrimson)
                            Spacer(Modifier.height(8.dp))
                            Text(provisionError ?: "", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(12.dp))
                            Neon3DButton(text = "Tekrar Dene", onClick = { vm.provisionAccount() }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            TextButton(
                                onClick = { performSignOut(credentialManager, scope) { onSignedOut() } },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Çıkış Yap")
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = NeonCyan)
                            Spacer(Modifier.height(12.dp))
                            Text("ECHOLİVE hesabın hazırlanıyor...", color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                }
            } else {
                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = if (overlay == OverlayRoute.None) 82.dp else 12.dp),
                        )
                    },
                    bottomBar = {
                        if (overlay == OverlayRoute.None) {
                            EchoBottomNavBar(
                                currentTab = currentTab,
                                unreadMessages = unreadNotifs,
                                onSelect = { tab ->
                                    if (tab == MainTab.GO_LIVE) {
                                        overlay = OverlayRoute.GoLiveSetup
                                    } else {
                                        currentTab = tab
                                    }
                                },
                            )
                        }
                    },
                ) { _ ->
                    when (val r = overlay) {
                        OverlayRoute.None -> {
                            when (currentTab) {
                                MainTab.HOME -> HomeScreen(
                                    me = me,
                                    privateUser = privateUser,
                                    liveStreams = liveStreams,
                                    activeUsers = activeUsers,
                                    followingUids = followingUids,
                                    pkBattles = pkBattles,
                                    announcements = announcements,
                                    unreadNotifs = unreadNotifs,
                                    onOpenNotifications = { overlay = OverlayRoute.Notifications },
                                    onOpenMessages = { currentTab = MainTab.MESSAGES },
                                    onOpenSearch = { currentTab = MainTab.DISCOVER },
                                    onOpenProfile = { uid ->
                                        if (uid == vm.currentUserId) currentTab = MainTab.PROFILE
                                        else overlay = OverlayRoute.UserProfile(uid)
                                    },
                                    onJoinStream = { stream ->
                                        vm.selectStream(stream.id)
                                        scope.launch { vm.liveRepo.adjustViewerCount(stream.id, 1L) }
                                        overlay = OverlayRoute.LiveRoom(stream.id)
                                    },
                                    onToggleFollow = { vm.toggleFollow(it) },
                                    onGoLive = { overlay = OverlayRoute.GoLiveSetup },
                                    onClaimDailyBonus = { vm.claimDailyBonus() },
                                    onOpenAdminPanel = { overlay = OverlayRoute.AdminCoinPanel },
                                )

                                MainTab.DISCOVER -> DiscoverScreen(
                                    me = me,
                                    activeUsers = activeUsers,
                                    liveStreams = liveStreams,
                                    followingUids = followingUids,
                                    friendUids = friendUids,
                                    pendingOutgoingUids = pendingOutgoingUids,
                                    onOpenProfile = { uid ->
                                        if (uid == vm.currentUserId) currentTab = MainTab.PROFILE
                                        else overlay = OverlayRoute.UserProfile(uid)
                                    },
                                    onToggleFollow = { vm.toggleFollow(it) },
                                    onSendFriendRequest = { vm.sendFriendRequest(it) },
                                    onOpenChat = { user ->
                                        vm.openChatWith(user) { convId ->
                                            overlay = OverlayRoute.ChatThread(convId, user.userId, user.displayName)
                                        }
                                    },
                                    onJoinStream = { stream ->
                                        vm.selectStream(stream.id)
                                        overlay = OverlayRoute.LiveRoom(stream.id)
                                    },
                                )

                                MainTab.GO_LIVE -> {} // handled via overlay

                                MainTab.MESSAGES -> MessagesHubScreen(
                                    me = me,
                                    conversations = conversations,
                                    friendRequests = friendRequests,
                                    friendships = friendships,
                                    followers = followers,
                                    following = following,
                                    allUsers = activeUsers,
                                    onOpenConversation = { conv, other ->
                                        val oUid = conv.memberUids.firstOrNull { it != vm.currentUserId } ?: ""
                                        val oName = other?.displayName ?: conv.memberNames[oUid] ?: "Kullanıcı"
                                        vm.selectConversation(conv.id)
                                        overlay = OverlayRoute.ChatThread(conv.id, oUid, oName)
                                    },
                                    onRespondFriendRequest = { req, accept -> vm.respondFriendRequest(req, accept) },
                                    onOpenProfile = { uid ->
                                        if (uid == vm.currentUserId) currentTab = MainTab.PROFILE
                                        else overlay = OverlayRoute.UserProfile(uid)
                                    },
                                    onStartChatWith = { user ->
                                        vm.openChatWith(user) { convId ->
                                            overlay = OverlayRoute.ChatThread(convId, user.userId, user.displayName)
                                        }
                                    },
                                    onToggleFollow = { vm.toggleFollow(it) },
                                    onSendFriendRequest = { vm.sendFriendRequest(it) },
                                    onAcceptMessageRequest = { convId ->
                                        scope.launch { vm.socialRepo.acceptMessageRequest(convId) }
                                    },
                                )

                                MainTab.PROFILE -> {
                                    me?.let { myProf ->
                                        ProfileScreen(
                                            profile = myProf,
                                            isOwnProfile = true,
                                            privateUser = privateUser,
                                            myStreams = myStreams,
                                            coinTransactions = coinTransactions,
                                            isFollowing = false,
                                            isFriend = false,
                                            isRequestPending = false,
                                            isBlocked = false,
                                            onEditProfile = { showEditProfile = true },
                                            onOpenSettings = { overlay = OverlayRoute.Settings },
                                            onOpenStreamerPanel = { overlay = OverlayRoute.StreamerPanel },
                                            onOpenAdminPanel = { overlay = OverlayRoute.AdminCoinPanel },
                                            onToggleFollow = {},
                                            onSendFriendRequest = {},
                                            onMessage = {},
                                            onToggleBlock = {},
                                            onReport = { _, _ -> },
                                            onClaimDailyBonus = { vm.claimDailyBonus() },
                                            onCopiedToast = { vm.showToast("ECHO ID kopyalandı!") },
                                        )
                                    }
                                }
                            }
                        }

                        OverlayRoute.GoLiveSetup -> GoLiveSetupScreen(
                            onCancel = { overlay = OverlayRoute.None },
                            onStartLive = { title, cat, rules, url ->
                                vm.startStream(title, cat, rules, url) { streamId ->
                                    overlay = OverlayRoute.LiveRoom(streamId)
                                }
                            },
                        )

                        is OverlayRoute.LiveRoom -> {
                            val stream = activeStream ?: liveStreams.firstOrNull { it.id == r.streamId }
                            if (stream == null) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(color = NeonCyan)
                                        TextButton(onClick = { overlay = OverlayRoute.None }) { Text("Geri Dön") }
                                    }
                                }
                            } else {
                                LiveRoomScreen(
                                    stream = stream,
                                    me = me,
                                    privateUser = privateUser,
                                    chatMessages = activeStreamChat,
                                    guests = activeStreamGuests,
                                    giftEvents = activeGiftEvents,
                                    pkBattle = activePkBattle,
                                    allUsers = activeUsers,
                                    isFollowingHost = stream.hostUid in followingUids,
                                    onExit = {
                                        scope.launch { vm.liveRepo.adjustViewerCount(stream.id, -1L) }
                                        vm.selectStream(null)
                                        overlay = OverlayRoute.None
                                    },
                                    onEndStream = {
                                        vm.endStream(stream.id) { overlay = OverlayRoute.None }
                                    },
                                    onSendChat = { text ->
                                        me?.let { u ->
                                            scope.launch {
                                                vm.liveRepo.sendStreamChat(stream.id, u, text)
                                                    .onFailure { vm.showToast(friendlyErrorMessage(it)) }
                                            }
                                        }
                                    },
                                    onDeleteChat = { msgId ->
                                        scope.launch { vm.liveRepo.deleteStreamChatMessage(stream.id, msgId) }
                                    },
                                    onSendLikes = { count ->
                                        scope.launch {
                                            vm.liveRepo.sendLikes(stream.id, stream.hostUid, count, stream.pkBattleId)
                                        }
                                    },
                                    onSendGift = { gift, qty ->
                                        vm.sendGift(stream, gift, qty) {
                                            vm.showToast("${gift.emoji} ${qty}x ${gift.name} gönderildi!")
                                        }
                                    },
                                    onToggleFollowHost = {
                                        activeUsers.firstOrNull { it.userId == stream.hostUid }?.let { vm.toggleFollow(it) }
                                    },
                                    onRequestGuest = { slot ->
                                        me?.let { u ->
                                            scope.launch {
                                                vm.liveRepo.requestOrInviteGuest(stream, u, slot, false)
                                                    .onSuccess { vm.showToast("Konuk olma isteği gönderildi!") }
                                                    .onFailure { vm.showToast(friendlyErrorMessage(it)) }
                                            }
                                        }
                                    },
                                    onManageGuest = { gUid, status, mic, cam ->
                                        scope.launch {
                                            vm.liveRepo.updateGuestState(stream.id, gUid, status, mic, cam)
                                        }
                                    },
                                    onStartPk = { opp, mode, dur ->
                                        scope.launch {
                                            vm.liveRepo.startPkBattle(stream, opp, mode, dur)
                                                .onSuccess { vm.showToast("PK Savaşı başladı! ⚔️") }
                                                .onFailure { vm.showToast(friendlyErrorMessage(it)) }
                                        }
                                    },
                                    onFinishPk = { battle ->
                                        scope.launch {
                                            vm.liveRepo.finishPkBattle(battle)
                                                .onSuccess { winner -> vm.showToast("PK Bitti! Sonuç: $winner") }
                                        }
                                    },
                                    onMuteOrKick = { tUid, kick ->
                                        scope.launch {
                                            vm.liveRepo.muteOrKickInStream(stream.id, tUid, kick)
                                                .onSuccess { vm.showToast(if (kick) "Kullanıcı çıkarıldı." else "Kullanıcı susturuldu.") }
                                        }
                                    },
                                    onToggleMod = { tUid, add ->
                                        scope.launch {
                                            vm.liveRepo.toggleModerator(stream.id, tUid, add)
                                                .onSuccess { vm.showToast(if (add) "Moderatör atandı!" else "Moderatörlük alındı.") }
                                        }
                                    },
                                    onOpenProfile = { uid -> overlay = OverlayRoute.UserProfile(uid) },
                                )
                            }
                        }

                        is OverlayRoute.ChatThread -> {
                            val other = activeUsers.firstOrNull { it.userId == r.otherUid }
                            val conv = conversations.firstOrNull { it.id == r.convId }
                            ChatThreadScreen(
                                convId = r.convId,
                                me = me,
                                otherUser = other,
                                otherFallbackName = r.otherName,
                                messages = activeMessages,
                                isMuted = vm.currentUserId in (conv?.mutedBy ?: emptyList()),
                                isBlocked = r.otherUid in (privateUser?.blockedUids ?: emptyList()),
                                onBack = {
                                    vm.selectConversation(null)
                                    overlay = OverlayRoute.None
                                },
                                onSendMessage = { text, type, media, sec ->
                                    vm.sendDm(r.convId, r.otherUid, text, type, media, sec)
                                },
                                onDeleteMessage = { msgId ->
                                    scope.launch { vm.socialRepo.deleteDirectMessage(r.convId, msgId) }
                                },
                                onToggleMute = { mute ->
                                    scope.launch { vm.socialRepo.toggleMuteConversation(r.convId, mute) }
                                },
                                onToggleBlock = { block -> vm.toggleBlock(r.otherUid, block) },
                                onReport = { reason, details ->
                                    vm.submitReport(r.otherUid, "MESSAGE", r.convId, reason, details)
                                },
                                onOpenProfile = { uid -> overlay = OverlayRoute.UserProfile(uid) },
                            )
                        }

                        is OverlayRoute.UserProfile -> {
                            val target = activeUsers.firstOrNull { it.userId == r.uid }
                            if (target == null) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    TextButton(onClick = { overlay = OverlayRoute.None }) { Text("Kullanıcı bulunamadı — Geri") }
                                }
                            } else {
                                ProfileScreen(
                                    profile = target,
                                    isOwnProfile = false,
                                    privateUser = null,
                                    myStreams = emptyList(),
                                    coinTransactions = emptyList(),
                                    isFollowing = target.userId in followingUids,
                                    isFriend = target.userId in friendUids,
                                    isRequestPending = target.userId in pendingOutgoingUids,
                                    isBlocked = target.userId in (privateUser?.blockedUids ?: emptyList()),
                                    onBack = { overlay = OverlayRoute.None },
                                    onEditProfile = {},
                                    onOpenSettings = {},
                                    onOpenStreamerPanel = {},
                                    onOpenAdminPanel = {},
                                    onToggleFollow = { vm.toggleFollow(target) },
                                    onSendFriendRequest = { vm.sendFriendRequest(target) },
                                    onMessage = {
                                        vm.openChatWith(target) { convId ->
                                            overlay = OverlayRoute.ChatThread(convId, target.userId, target.displayName)
                                        }
                                    },
                                    onToggleBlock = {
                                        val isBlk = target.userId in (privateUser?.blockedUids ?: emptyList())
                                        vm.toggleBlock(target.userId, !isBlk)
                                    },
                                    onReport = { reason, details ->
                                        vm.submitReport(target.userId, "USER", target.userId, reason, details)
                                    },
                                    onClaimDailyBonus = {},
                                    onCopiedToast = { vm.showToast("ECHO ID kopyalandı!") },
                                )
                            }
                        }

                        OverlayRoute.Settings -> {
                            val pub = me
                            val priv = privateUser
                            if (pub != null && priv != null) {
                                SettingsScreen(
                                    publicUser = pub,
                                    privateUser = priv,
                                    allUsers = activeUsers,
                                    onBack = { overlay = OverlayRoute.None },
                                    onEditProfile = { showEditProfile = true },
                                    onSavePrivacy = { p, ho, hl, hv, wm, wg, wf ->
                                        scope.launch {
                                            vm.userRepo.updatePrivacySettings(p, ho, hl, hv, wm, wg, wf)
                                                .onSuccess { vm.showToast("Gizlilik ayarları kaydedildi.") }
                                                .onFailure { vm.showToast(friendlyErrorMessage(it)) }
                                        }
                                    },
                                    onSavePreferences = { nm, nf, ng, nl, np, npush, tm, ml, lang ->
                                        scope.launch {
                                            vm.userRepo.updatePrivatePreferences(nm, nf, ng, nl, np, npush, tm, ml, lang)
                                                .onSuccess { vm.showToast("Tercihler kaydedildi.") }
                                                .onFailure { vm.showToast(friendlyErrorMessage(it)) }
                                        }
                                    },
                                    onUnblockUser = { bUid -> vm.toggleBlock(bUid, false) },
                                    onSignOut = {
                                        performSignOut(credentialManager, scope) { onSignedOut() }
                                    },
                                    onDeactivate = {
                                        scope.launch {
                                            vm.userRepo.deactivateAccount()
                                                .onSuccess { performSignOut(credentialManager, scope) { onSignedOut() } }
                                                .onFailure { vm.showToast(friendlyErrorMessage(it)) }
                                        }
                                    },
                                    onDeleteAccount = {
                                        scope.launch {
                                            vm.userRepo.deleteAccountPermanently()
                                                .onSuccess { onSignedOut() }
                                                .onFailure { vm.showToast(friendlyErrorMessage(it)) }
                                        }
                                    },
                                )
                            }
                        }

                        OverlayRoute.Notifications -> NotificationsScreen(
                            notifications = notifications,
                            onBack = { overlay = OverlayRoute.None },
                            onMarkSeen = { id -> scope.launch { vm.userRepo.markNotificationSeen(id) } },
                        )

                        OverlayRoute.StreamerPanel -> {
                            me?.let { myProf ->
                                StreamerPanelScreen(
                                    me = myProf,
                                    myStreams = myStreams,
                                    onBack = { overlay = OverlayRoute.None },
                                    onStartLive = { overlay = OverlayRoute.GoLiveSetup },
                                )
                            }
                        }

                        OverlayRoute.AdminCoinPanel -> {
                            val myProf = me
                            if (myProf != null && myProf.isAdminRole) {
                                AdminCoinPanelScreen(
                                    me = myProf,
                                    allUsers = activeUsers,
                                    privateUsers = adminPrivateUsers,
                                    reports = adminReports,
                                    securityLogs = adminSecurityLogs,
                                    liveStreams = liveStreams,
                                    onBack = { overlay = OverlayRoute.None },
                                    onAdjustCoins = { target, delta, note -> vm.adminAdjustCoins(target, delta, note) },
                                    onUpdateVipAndBadges = { target, vip, badges -> vm.adminUpdateVip(target, vip, badges) },
                                    onSetUserRole = { target, role -> vm.adminSetRole(target, role) },
                                    onToggleBan = { target, ban -> vm.adminToggleBan(target, ban) },
                                    onResolveReport = { id, status, note -> vm.adminResolveReport(id, status, note) },
                                    onPublishAnnouncement = { t, b, s -> vm.adminPublishAnnouncement(t, b, s) },
                                )
                            } else {
                                overlay = OverlayRoute.None
                            }
                        }
                    }
                }
            }

            if (showEditProfile && me != null) {
                EditProfileDialog(
                    profile = me!!,
                    onDismiss = { showEditProfile = false },
                    onSave = { name, uname, bio, av, cov, frame, url ->
                        vm.updateProfile(name, uname, bio, av, cov, frame, url) {
                            showEditProfile = false
                        }
                    },
                )
            }

            if (founderWelcome) {
                AlertDialog(
                    onDismissRequest = { vm.dismissFounderWelcome() },
                    title = { Text("👑 ECHOLİVE Kurucusuna Hoş Geldin!", color = VipGold, fontWeight = FontWeight.Bold) },
                    text = {
                        Text(
                            "Bu platforma ilk kayıt olan kişi olduğun için hesabın kalıcı olarak KURUCU olarak atandı! VIP 10, Kurucu Rozeti ve 500.000 başlangıç jetonu tanımlandı. Profil ve Ana Sayfadaki 'Admin & Jeton Paneli' üzerinden tüm üyelere jeton gönderebilir, VIP ve rozet verebilirsin."
                        )
                    },
                    confirmButton = {
                        Button(onClick = {
                            vm.dismissFounderWelcome()
                            overlay = OverlayRoute.AdminCoinPanel
                        }) { Text("Admin Jeton Panelini Aç") }
                    },
                    dismissButton = {
                        TextButton(onClick = { vm.dismissFounderWelcome() }) { Text("Keşfetmeye Başla") }
                    },
                )
            }
        }
    }
}
