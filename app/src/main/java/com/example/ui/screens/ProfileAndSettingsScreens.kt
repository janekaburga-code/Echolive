package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ProfileScreen(
    profile: PublicUser,
    isOwnProfile: Boolean,
    privateUser: PrivateUser?,
    myStreams: List<LiveStream>,
    coinTransactions: List<CoinTransaction>,
    isFollowing: Boolean,
    isFriend: Boolean,
    isRequestPending: Boolean,
    isBlocked: Boolean,
    onBack: (() -> Unit)? = null,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStreamerPanel: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onToggleFollow: () -> Unit,
    onSendFriendRequest: () -> Unit,
    onMessage: () -> Unit,
    onToggleBlock: () -> Unit,
    onReport: (String, String) -> Unit,
    onClaimDailyBonus: () -> Unit,
    onCopiedToast: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var showReport by remember { mutableStateOf(false) }
    var showWallet by remember { mutableStateOf(false) }

    if (onBack != null) BackHandler { onBack() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Cover + Avatar Header
        item {
            Box(modifier = Modifier.fillMaxWidth().height(235.dp)) {
                if (profile.vipLevel >= 7 || profile.isFounder) {
                    val previewVip = if (LocalInspectionMode.current) painterResource(R.drawable.img_vip_banner) else null
                    AsyncImage(
                        model = R.drawable.img_vip_banner,
                        contentDescription = "VIP kapak görseli",
                        placeholder = previewVip,
                        error = previewVip,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(165.dp),
                    )
                } else {
                    Box(modifier = Modifier.fillMaxWidth().height(165.dp).background(coverBrush(profile.coverPreset)))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .background(Brush.verticalGradient(listOf(Color(0x5505060D), Color(0xCC05060D))))
                )

                // Top Bar over Cover
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = Color.White)
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                    if (isOwnProfile) {
                        Row {
                            IconButton(onClick = onEditProfile, modifier = Modifier.testTag("profile_edit_btn")) {
                                Icon(Icons.Filled.Edit, contentDescription = "Profili düzenle", tint = Color.White)
                            }
                            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_btn")) {
                                Icon(Icons.Filled.Settings, contentDescription = "Ayarlar", tint = Color.White)
                            }
                        }
                    }
                }

                // Avatar overlapping cover bottom
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp),
                ) {
                    EchoAvatar(
                        name = profile.displayName,
                        avatarPreset = profile.avatarPreset,
                        avatarUrl = profile.avatarUrl,
                        size = 86.dp,
                        frameId = profile.frameId,
                        isLive = profile.liveNow,
                        isOnline = profile.onlineNow && !profile.hideOnline,
                        vipLevel = profile.vipLevel,
                        role = profile.role,
                    )
                }
            }
        }

        // Identity + Bio + Actions
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(profile.displayName, style = MaterialTheme.typography.headlineMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("@${profile.username}", color = NeonCyan, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = LocalEchoColors.current.glassSurface,
                        border = BorderStroke(1.dp, LocalEchoColors.current.glassBorder),
                        modifier = Modifier.clickable {
                            clipboard.setText(AnnotatedString(profile.echoId))
                            onCopiedToast()
                        },
                    ) {
                        Text("ID: ${profile.echoId} 📋", fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                RoleBadgeChip(profile.role, profile.vipLevel)
                if (profile.bio.isNotBlank()) {
                    Text(profile.bio, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // Stats Row
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatCell(formatCompactCount(profile.followersCount), "Takipçi")
                        StatCell(formatCompactCount(profile.followingCount), "Takip")
                        StatCell(formatCompactCount(profile.friendsCount), "Arkadaş")
                        StatCell(formatCompactCount(profile.totalLikes), "Beğeni")
                    }
                }

                // XP Level Bar
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Seviye ${profile.level} · ${profile.xp} XP", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                        Text("VIP Bonus: +%${EchoCatalog.vipBonusPercent(profile.vipLevel)}", fontSize = 11.sp, color = VipGold)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { profile.levelProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                        color = ElectricViolet,
                        trackColor = Color.White.copy(0.12f),
                    )
                }

                if (isOwnProfile) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Neon3DButton(
                            text = "Profili Düzenle",
                            icon = Icons.Filled.Edit,
                            onClick = onEditProfile,
                            modifier = Modifier.weight(1f),
                        )
                        Neon3DButton(
                            text = "Ayarlar",
                            icon = Icons.Filled.Settings,
                            gradient = listOf(Color(0xFF1F284F), ElectricViolet),
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (profile.isAdminRole) {
                        Neon3DButton(
                            text = if (profile.isFounder) "👑 KURUCU ADMIN & JETON PANELİ" else "🛡️ ADMİN & JETON PANELİ",
                            icon = Icons.Filled.AdminPanelSettings,
                            gradient = listOf(VipAmber, VipGold),
                            onClick = onOpenAdminPanel,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "open_admin_panel_btn",
                        )
                    }
                    // Wallet Card
                    GlassCard(borderColor = VipGold.copy(0.6f), onClick = { showWallet = !showWallet }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("💰 Jeton Cüzdanı", style = MaterialTheme.typography.titleSmall, color = VipGold)
                                Text("${privateUser?.coinBalance ?: 0L} Jeton · Harcanan: ${privateUser?.totalCoinsSpent ?: 0L}", style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = onClaimDailyBonus) {
                                Text("+100 Bonus", color = VipGold, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (showWallet && coinTransactions.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            coinTransactions.take(6).forEach { tx ->
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(tx.note, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                    Text(
                                        if (tx.amount > 0) "+${tx.amount}" else "${tx.amount}",
                                        color = if (tx.amount > 0) EmeraldOnline else LiveCrimson,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                    // Streamer Panel Button
                    GlassCard(onClick = onOpenStreamerPanel) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Dashboard, contentDescription = null, tint = NeonCyan)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text("Yayıncı Paneli", style = MaterialTheme.typography.titleSmall)
                                    Text("${profile.totalStreams} yayın · ${profile.totalGiftPoints} hediye puanı", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                }
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = NeonCyan)
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Neon3DButton(
                            text = if (isFollowing) "Takipte" else "Takip Et",
                            gradient = if (isFollowing) listOf(Color(0xFF283058), Color(0xFF3A4475)) else listOf(NeonMagenta, ElectricViolet),
                            onClick = onToggleFollow,
                            modifier = Modifier.weight(1f),
                        )
                        Neon3DButton(
                            text = "Mesaj",
                            icon = Icons.Filled.ChatBubbleOutline,
                            gradient = listOf(Color(0xFF007799), NeonCyan),
                            onClick = onMessage,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onSendFriendRequest,
                            enabled = !isFriend && !isRequestPending,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                when {
                                    isFriend -> "Arkadaş ✓"
                                    isRequestPending -> "İstek Bekliyor"
                                    else -> "Arkadaş Ekle"
                                }
                            )
                        }
                        OutlinedButton(onClick = onToggleBlock) {
                            Text(if (isBlocked) "Engeli Kaldır" else "Engelle", color = LiveCrimson)
                        }
                        IconButton(onClick = { showReport = true }) {
                            Icon(Icons.Filled.Flag, contentDescription = "Şikayet et", tint = VipGold)
                        }
                    }
                }
            }
        }

        // Badges Showcase
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Rozetler (${profile.badges.size})", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val badgeIds = profile.badges.ifEmpty { listOf("newcomer") }
                    badgeIds.forEach { id ->
                        val def = EchoCatalog.badgeFor(id)
                        GlassCard(
                            borderColor = if (id == "founder" || id == "vip_10") VipGold else LocalEchoColors.current.glassBorder,
                            modifier = Modifier.width(126.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(def.emoji, fontSize = 26.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(def.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                                Text(def.description, style = MaterialTheme.typography.bodySmall, color = InkMuted, textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                    }
                }
            }
        }

        // PK & Stream History Stats
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("PK & Yayın İstatistikleri", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatCell("${profile.pkWins}", "PK Galibiyet")
                        StatCell("${profile.pkLosses}", "PK Yenilgi")
                        StatCell("${profile.pkStreak}", "Seri 🔥")
                        StatCell(formatCompactCount(profile.totalGiftPoints), "Hediye Puan")
                    }
                }
            }
        }

        if (isOwnProfile && myStreams.isNotEmpty()) {
            item {
                Text("Yayın Geçmişi", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp))
            }
            items(myStreams.take(5), key = { it.id }) { s ->
                GlassCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.title, style = MaterialTheme.typography.titleSmall)
                            Text("${s.category} · ${s.status}", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                        }
                        Text("❤ ${s.likeCount} · 🎁 ${s.giftPoints}", color = VipGold, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (showReport) {
        ReportUserDialog(
            targetName = profile.displayName,
            onDismiss = { showReport = false },
            onSubmit = { r, d -> showReport = false; onReport(r, d) },
        )
    }
}

@Composable
private fun StatCell(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
    }
}

@Composable
fun EditProfileDialog(
    profile: PublicUser,
    onDismiss: () -> Unit,
    onSave: (displayName: String, username: String, bio: String, avatarPreset: Int, coverPreset: Int, frameId: String, avatarUrl: String?) -> Unit,
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.username) }
    var bio by remember { mutableStateOf(profile.bio) }
    var avatarPreset by remember { mutableIntStateOf(profile.avatarPreset) }
    var coverPreset by remember { mutableIntStateOf(profile.coverPreset) }
    var frameId by remember { mutableStateOf(profile.frameId) }
    var selectedAvatarUri by remember { mutableStateOf(profile.avatarUrl) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) selectedAvatarUri = uri.toString().take(480)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Profili Düzenle") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EchoAvatar(name = displayName, avatarPreset = avatarPreset, avatarUrl = selectedAvatarUri, size = 56.dp, frameId = frameId, vipLevel = profile.vipLevel, role = profile.role)
                    OutlinedButton(onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Text("Fotoğraf Seç")
                    }
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 40) displayName = it },
                    label = { Text("Ad Soyad / Görünür İsim") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_display_name"),
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { if (it.length <= 28) username = it.lowercase().replace(Regex("[^a-z0-9_]"), "") },
                    label = { Text("Kullanıcı Adı (@)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_username"),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 220) bio = it },
                    label = { Text("Biyografi") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Avatar Rengi", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..7).forEach { i ->
                        FilterChip(selected = avatarPreset == i, onClick = { avatarPreset = i; selectedAvatarUri = null }, label = { Text("#${i + 1}") })
                    }
                }
                Text("Kapak Teması", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..5).forEach { i ->
                        FilterChip(selected = coverPreset == i, onClick = { coverPreset = i }, label = { Text("Tema ${i + 1}") })
                    }
                }
                Text("Profil Çerçevesi", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EchoCatalog.frames.forEach { f ->
                        val unlocked = profile.vipLevel >= f.minVip || profile.isFounder
                        FilterChip(
                            selected = frameId == f.id,
                            enabled = unlocked,
                            onClick = { frameId = f.id },
                            label = { Text(if (unlocked) f.label else "${f.label} (VIP${f.minVip})", fontSize = 11.sp) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, username, bio, avatarPreset, coverPreset, frameId, selectedAvatarUri) },
                enabled = displayName.trim().length >= 2 && username.trim().length >= 3,
                modifier = Modifier.testTag("save_profile_btn"),
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
    )
}

@Composable
fun SettingsScreen(
    publicUser: PublicUser,
    privateUser: PrivateUser,
    allUsers: List<PublicUser>,
    onBack: () -> Unit,
    onEditProfile: () -> Unit,
    onSavePrivacy: (Boolean, Boolean, Boolean, Boolean, String, String, String) -> Unit,
    onSavePreferences: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, String, String, String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onSignOut: () -> Unit,
    onDeactivate: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    BackHandler { onBack() }

    var privateAccount by remember(publicUser) { mutableStateOf(publicUser.privateAccount) }
    var hideOnline by remember(publicUser) { mutableStateOf(publicUser.hideOnline) }
    var hideLastSeen by remember(publicUser) { mutableStateOf(publicUser.hideLastSeen) }
    var hideVisitors by remember(publicUser) { mutableStateOf(publicUser.hideVisitors) }
    var whoMsg by remember(publicUser) { mutableStateOf(publicUser.whoCanMessage) }
    var whoGuest by remember(publicUser) { mutableStateOf(publicUser.whoCanGuest) }
    var whoFollow by remember(publicUser) { mutableStateOf(publicUser.whoCanFollow) }

    var notifMsg by remember(privateUser) { mutableStateOf(privateUser.notifMessages) }
    var notifFollow by remember(privateUser) { mutableStateOf(privateUser.notifFollows) }
    var notifGift by remember(privateUser) { mutableStateOf(privateUser.notifGifts) }
    var notifLive by remember(privateUser) { mutableStateOf(privateUser.notifLive) }
    var notifPk by remember(privateUser) { mutableStateOf(privateUser.notifPk) }
    var notifPush by remember(privateUser) { mutableStateOf(privateUser.notifPush) }
    var themeMode by remember(privateUser) { mutableStateOf(privateUser.themeMode) }
    var motionLevel by remember(privateUser) { mutableStateOf(privateUser.motionLevel) }
    var language by remember(privateUser) { mutableStateOf(privateUser.language) }

    var showDeleteConfirm1 by remember { mutableStateOf(false) }
    var showDeleteConfirm2 by remember { mutableStateOf(false) }
    var showDeactivateConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
            }
            Text("Ayarlar & Hesap Yönetimi", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hesap Ayarları
            GlassCard {
                Text("Hesap", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                Spacer(Modifier.height(6.dp))
                Text("E-posta: ${privateUser.email ?: "Google Hesabı"}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Text("ECHO ID: ${publicUser.echoId}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEditProfile) { Text("Ad / Profil Değiştir") }
                    OutlinedButton(onClick = onSignOut) { Text("Çıkış Yap") }
                }
            }

            // Gizlilik
            GlassCard {
                Text("Gizlilik Ayarları", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                SettingSwitch("Gizli Hesap", privateAccount) { privateAccount = it }
                SettingSwitch("Çevrimiçi Durumunu Gizle", hideOnline) { hideOnline = it }
                SettingSwitch("Son Görülme Bilgisini Gizle", hideLastSeen) { hideLastSeen = it }
                SettingSwitch("Profil Ziyaretçilerini Gizle", hideVisitors) { hideVisitors = it }
                Text("Kimler mesaj gönderebilir?", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("EVERYONE" to "Herkes", "FRIENDS" to "Arkadaşlar", "NOBODY" to "Hiç kimse").forEach { (k, l) ->
                        FilterChip(selected = whoMsg == k, onClick = { whoMsg = k }, label = { Text(l, fontSize = 11.sp) })
                    }
                }
                Text("Kimler konuk olabilir?", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("EVERYONE" to "Herkes", "FOLLOWING" to "Takip", "FRIENDS" to "Arkadaşlar").forEach { (k, l) ->
                        FilterChip(selected = whoGuest == k, onClick = { whoGuest = k }, label = { Text(l, fontSize = 11.sp) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    onSavePrivacy(privateAccount, hideOnline, hideLastSeen, hideVisitors, whoMsg, whoGuest, whoFollow)
                }) { Text("Gizliliği Kaydet") }
            }

            // Bildirim & Görünüm
            GlassCard {
                Text("Bildirimler & Görünüm", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                SettingSwitch("Mesaj Bildirimleri", notifMsg) { notifMsg = it }
                SettingSwitch("Takip Bildirimleri", notifFollow) { notifFollow = it }
                SettingSwitch("Hediye Bildirimleri", notifGift) { notifGift = it }
                SettingSwitch("Canlı Yayın Bildirimleri", notifLive) { notifLive = it }
                SettingSwitch("PK Bildirimleri", notifPk) { notifPk = it }
                SettingSwitch("Push Bildirimleri", notifPush) { notifPush = it }
                Text("Tema", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("DARK" to "Koyu", "LIGHT" to "Açık", "AUTO" to "Otomatik").forEach { (k, l) ->
                        FilterChip(selected = themeMode == k, onClick = { themeMode = k }, label = { Text(l) })
                    }
                }
                Text("Animasyon Yoğunluğu", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("HIGH" to "Yüksek", "BALANCED" to "Dengeli", "LOW" to "Düşük").forEach { (k, l) ->
                        FilterChip(selected = motionLevel == k, onClick = { motionLevel = k }, label = { Text(l) })
                    }
                }
                Text("Dil", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("tr" to "Türkçe", "en" to "English").forEach { (k, l) ->
                        FilterChip(selected = language == k, onClick = { language = k }, label = { Text(l) })
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    onSavePreferences(notifMsg, notifFollow, notifGift, notifLive, notifPk, notifPush, themeMode, motionLevel, language)
                }) { Text("Tercihleri Kaydet") }
            }

            // Engellenenler
            GlassCard {
                Text("Engellenen Kullanıcılar (${privateUser.blockedUids.size})", style = MaterialTheme.typography.titleMedium, color = VipGold)
                if (privateUser.blockedUids.isEmpty()) {
                    Text("Engellenen kullanıcı yok.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                } else {
                    privateUser.blockedUids.forEach { bUid ->
                        val name = allUsers.firstOrNull { it.userId == bUid }?.displayName ?: bUid.take(10)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(name)
                            TextButton(onClick = { onUnblockUser(bUid) }) { Text("Kaldır") }
                        }
                    }
                }
            }

            // Tehlikeli Bölge: Devre Dışı & Kalıcı Hesap Silme
            GlassCard(borderColor = LiveCrimson.copy(0.6f)) {
                Text("Hesap Güvenliği & Silme", style = MaterialTheme.typography.titleMedium, color = LiveCrimson)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showDeactivateConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Hesabı Devre Dışı Bırak", color = VipGold) }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { showDeleteConfirm1 = true },
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                    modifier = Modifier.fillMaxWidth().testTag("delete_account_btn"),
                ) { Text("Hesabı Kalıcı Olarak Sil", color = Color.White) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDeactivateConfirm) {
        AlertDialog(
            onDismissRequest = { showDeactivateConfirm = false },
            title = { Text("Hesabı Devre Dışı Bırak") },
            text = { Text("Profilin gizlenir ve oturumun kapatılır. Emin misin?") },
            confirmButton = { Button(onClick = { showDeactivateConfirm = false; onDeactivate() }) { Text("Devre Dışı Bırak") } },
            dismissButton = { TextButton(onClick = { showDeactivateConfirm = false }) { Text("İptal") } },
        )
    }

    if (showDeleteConfirm1) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm1 = false },
            title = { Text("Hesabı Silmek İstediğine Emin Misin?") },
            text = { Text("Bu işlem profilini, rozetlerini ve hesap bilgilerini kalıcı olarak silecektir.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                    onClick = { showDeleteConfirm1 = false; showDeleteConfirm2 = true },
                ) { Text("Devam Et") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm1 = false }) { Text("Vazgeç") } },
        )
    }

    if (showDeleteConfirm2) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm2 = false },
            title = { Text("Son Onay — Geri Alınamaz!") },
            text = { Text("ECHOLİVE hesabın ve Firebase kimliğin kalıcı olarak silinecek. Onaylıyor musun?") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                    onClick = { showDeleteConfirm2 = false; onDeleteAccount() },
                ) { Text("Kalıcı Olarak Sil") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm2 = false }) { Text("İptal") } },
        )
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkSeen: (String) -> Unit,
) {
    BackHandler { onBack() }
    Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri") }
            Text("Bildirimler", style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (notifications.isEmpty()) {
                item {
                    EmptyEchoState(
                        icon = Icons.Filled.NotificationsNone,
                        title = "Bildirim yok",
                        subtitle = "Takip, hediye, jeton, arkadaşlık ve canlı yayın bildirimleri burada görünür.",
                    )
                }
            } else {
                items(notifications, key = { it.id }) { n ->
                    GlassCard(
                        borderColor = if (!n.seen) NeonCyan else LocalEchoColors.current.glassBorder,
                        onClick = { if (!n.seen) onMarkSeen(n.id) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                when (n.type) {
                                    "COIN_GRANT", "DAILY_BONUS" -> Icons.Filled.MonetizationOn
                                    "GIFT" -> Icons.Filled.CardGiftcard
                                    "FOLLOW", "FRIEND_REQ", "FRIEND_ACCEPT" -> Icons.Filled.PersonAdd
                                    "MESSAGE" -> Icons.Filled.ChatBubble
                                    "VIP_UP" -> Icons.Filled.WorkspacePremium
                                    else -> Icons.Filled.Notifications
                                },
                                contentDescription = null,
                                tint = if (!n.seen) VipGold else NeonCyan,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall)
                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!n.seen) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NeonMagenta))
                            }
                        }
                    }
                }
            }
        }
    }
}
