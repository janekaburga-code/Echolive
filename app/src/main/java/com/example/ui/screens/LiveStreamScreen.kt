package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun GoLiveSetupScreen(
    onCancel: () -> Unit,
    onStartLive: (title: String, category: String, rules: String, serverUrl: String) -> Unit,
) {
    BackHandler { onCancel() }
    val context = LocalContext.current
    var hasCamera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var hasMic by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCamera = result[Manifest.permission.CAMERA] == true || hasCamera
        hasMic = result[Manifest.permission.RECORD_AUDIO] == true || hasMic
    }

    var frontCamera by remember { mutableStateOf(true) }
    var cameraEnabled by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Sohbet") }
    var rules by remember { mutableStateOf("Saygılı, samimi ve keyifli bir yayın olsun.") }
    var livekitUrl by remember { mutableStateOf("") }
    var showAdvanced by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(VoidObsidian)) {
        if (hasCamera && cameraEnabled) {
            CameraXLivePreview(
                frontCamera = frontCamera,
                cameraEnabled = true,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            EchoBackdrop(modifier = Modifier.fillMaxSize()) {}
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0x9905060D), Color(0x4405060D), Color(0xEE05060D))))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.Filled.Close, contentDescription = "Kapat", tint = Color.White)
                }
                Text("Canlı Yayın Stüdyosu", style = MaterialTheme.typography.titleLarge, color = Color.White)
                IconButton(onClick = { frontCamera = !frontCamera }) {
                    Icon(Icons.Filled.Cameraswitch, contentDescription = "Kamerayı çevir", tint = NeonCyan)
                }
            }

            if (!hasCamera || !hasMic) {
                GlassCard(borderColor = VipGold.copy(alpha = 0.6f)) {
                    Text("Kamera ve Mikrofon İzinleri", style = MaterialTheme.typography.titleSmall, color = VipGold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Gerçek yayın görüntüsü ve sesli etkileşim için izin verin.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
                    }) {
                        Text("İzin Ver")
                    }
                }
            }

            GlassCard(elevated = true) {
                Text("Yayın Bilgileri", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Yayın Başlığı") },
                    placeholder = { Text("Örn: Gece Sohbeti & Müzik 🔥") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("golive_title_input"),
                )
                Spacer(Modifier.height(10.dp))
                Text("Kategori", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EchoCatalog.streamCategories.filter { it != "Tümü" }.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = rules,
                    onValueChange = { if (it.length <= 400) rules = it },
                    label = { Text("Yayın Kuralları") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = cameraEnabled, onCheckedChange = { cameraEnabled = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Kamera Açık", color = Color.White, fontSize = 13.sp)
                    }
                    TextButton(onClick = { showAdvanced = !showAdvanced }) {
                        Text(if (showAdvanced) "Altyapıyı Gizle" else "LiveKit/WebRTC Ayarı", color = NeonCyan, fontSize = 12.sp)
                    }
                }
                if (showAdvanced) {
                    OutlinedTextField(
                        value = livekitUrl,
                        onValueChange = { livekitUrl = it },
                        label = { Text("LiveKit / WebRTC Sunucu URL (Opsiyonel)") },
                        placeholder = { Text("wss://livekit.ornek.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Neon3DButton(
                    text = "CANLI YAYINI BAŞLAT",
                    icon = Icons.Filled.Sensors,
                    enabled = title.trim().length >= 2,
                    gradient = listOf(LiveCrimson, NeonMagenta, ElectricViolet),
                    onClick = { onStartLive(title.trim(), category, rules, livekitUrl.trim()) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "start_live_button",
                )
            }
        }
    }
}

data class FloatingHeart(val id: Long, val xOffset: Float)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveRoomScreen(
    stream: LiveStream,
    me: PublicUser?,
    privateUser: PrivateUser?,
    chatMessages: List<StreamChatMessage>,
    guests: List<StreamGuest>,
    giftEvents: List<GiftEvent>,
    pkBattle: PkBattle?,
    allUsers: List<PublicUser>,
    isFollowingHost: Boolean,
    onExit: () -> Unit,
    onEndStream: () -> Unit,
    onSendChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onSendLikes: (Long) -> Unit,
    onSendGift: (GiftDef, Int) -> Unit,
    onToggleFollowHost: () -> Unit,
    onRequestGuest: (Int) -> Unit,
    onManageGuest: (String, String?, Boolean?, Boolean?) -> Unit,
    onStartPk: (PublicUser, String, Int) -> Unit,
    onFinishPk: (PkBattle) -> Unit,
    onMuteOrKick: (String, Boolean) -> Unit,
    onToggleMod: (String, Boolean) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    BackHandler { onExit() }
    val context = LocalContext.current
    val isHost = stream.hostUid == me?.userId
    val isMod = me?.userId in stream.moderatorUids || me?.isAdminRole == true
    val isMuted = me?.userId in stream.mutedUids

    var frontCamera by remember { mutableStateOf(true) }
    var micOn by remember { mutableStateOf(true) }
    var camOn by remember { mutableStateOf(true) }
    var chatText by remember { mutableStateOf("") }
    var showGiftSheet by remember { mutableStateOf(false) }
    var showGuestSheet by remember { mutableStateOf(false) }
    var showPkSheet by remember { mutableStateOf(false) }
    var showModSheet by remember { mutableStateOf(false) }

    // Rare full-screen gift banner overlay
    var activeBannerGift by remember { mutableStateOf<GiftEvent?>(null) }
    val latestGiftId = giftEvents.firstOrNull()?.id
    LaunchedEffect(latestGiftId) {
        val g = giftEvents.firstOrNull()
        if (g != null && g.rarity in listOf("EPIC", "LEGENDARY", "VIP")) {
            activeBannerGift = g
            delay(3200L)
            activeBannerGift = null
        }
    }

    // PK Countdown Timer
    var pkRemainingSec by remember(pkBattle?.id, pkBattle?.durationSec) {
        mutableIntStateOf(pkBattle?.durationSec ?: 60)
    }
    LaunchedEffect(pkBattle?.id, pkBattle?.status) {
        if (pkBattle != null && pkBattle.status == "ACTIVE") {
            while (pkRemainingSec > 0) {
                delay(1000L)
                pkRemainingSec -= 1
            }
            if (isHost && pkBattle.status == "ACTIVE") {
                onFinishPk(pkBattle)
            }
        }
    }

    // Multi-tap hearts
    var heartList by remember { mutableStateOf<List<FloatingHeart>>(emptyList()) }
    var pendingLikes by remember { mutableLongStateOf(0L) }
    LaunchedEffect(pendingLikes) {
        if (pendingLikes > 0L) {
            delay(700L)
            val batch = pendingLikes
            pendingLikes = 0L
            onSendLikes(batch)
        }
    }

    val hasCameraPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                val id = System.nanoTime()
                val offset = ((id % 100) - 50).toFloat()
                heartList = (heartList + FloatingHeart(id, offset)).takeLast(14)
                pendingLikes += 1L
            }
    ) {
        // Live Video Layer (CameraX for host, ambient dynamic studio canvas for viewers / WebRTC ready)
        if (isHost && hasCameraPerm) {
            CameraXLivePreview(
                frontCamera = frontCamera,
                cameraEnabled = camOn,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            EchoBackdrop(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(bottom = 140.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EchoAvatar(
                        name = stream.hostName,
                        avatarPreset = stream.hostAvatarPreset,
                        avatarUrl = stream.hostAvatarUrl,
                        size = 112.dp,
                        isLive = true,
                        vipLevel = stream.hostVipLevel,
                        role = stream.hostRole,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(stream.title, color = Color.White, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NeonCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, NeonCyan.copy(0.5f)),
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Text(
                            if (stream.transportMode == "LIVEKIT_READY") "LiveKit/WebRTC Hazır Oda: ${stream.livekitRoomName}" else "Gerçek Zamanlı Oda · ${stream.category}",
                            color = NeonCyan,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xBB05060D), Color.Transparent, Color(0xCC05060D))))
        )

        // Floating Heart Particles
        heartList.forEach { heart ->
            FloatingHeartView(
                xOffset = heart.xOffset,
                onFinished = { heartList = heartList.filterNot { it.id == heart.id } },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 36.dp, bottom = 120.dp),
            )
        }

        // Main HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            // Top Bar: Host Info + Viewers + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xAA0A0D1E),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.clickable { onOpenProfile(stream.hostUid) },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EchoAvatar(
                            name = stream.hostName,
                            avatarPreset = stream.hostAvatarPreset,
                            size = 34.dp,
                            isLive = true,
                            role = stream.hostRole,
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(stream.hostName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("👁 ${formatCompactCount(stream.viewerCount)} · ❤ ${formatCompactCount(stream.likeCount)}", color = NeonCyan, fontSize = 10.sp)
                        }
                        if (!isHost) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isFollowingHost) Color.White.copy(0.2f) else NeonMagenta,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onToggleFollowHost),
                            ) {
                                Text(
                                    if (isFollowingHost) "Takipte" else "Takip",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VipGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, VipGold.copy(0.7f)),
                    ) {
                        Text(
                            "💰 ${formatCompactCount(privateUser?.coinBalance ?: 0L)}",
                            color = VipGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                    IconButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "ECHOLİVE canlı yayınına katıl: ${stream.title} (${stream.hostName})")
                        }
                        context.startActivity(Intent.createChooser(share, "Yayını Paylaş"))
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = "Paylaş", tint = Color.White)
                    }
                    IconButton(onClick = if (isHost) onEndStream else onExit, modifier = Modifier.testTag("live_exit_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Çıkış", tint = LiveCrimson)
                    }
                }
            }

            // PK Battle Bar
            if (pkBattle != null && pkBattle.status == "ACTIVE") {
                Spacer(Modifier.height(8.dp))
                PkLiveBar(battle = pkBattle, remainingSec = pkRemainingSec, isHost = isHost, onFinish = { onFinishPk(pkBattle) })
            }

            // Multi-Guest 1+8 Seat Strip
            val joinedGuests = guests.filter { it.status == "JOINED" }
            if (joinedGuests.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    joinedGuests.forEach { guest ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xCC121730),
                            border = BorderStroke(1.dp, NeonCyan.copy(0.55f)),
                            modifier = Modifier.clickable { onOpenProfile(guest.guestUid) },
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp).width(68.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                EchoAvatar(name = guest.displayName, avatarPreset = guest.avatarPreset, size = 34.dp)
                                Text(guest.displayName, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(
                                        if (guest.micOn) Icons.Filled.Mic else Icons.Filled.MicOff,
                                        contentDescription = null,
                                        tint = if (guest.micOn) EmeraldOnline else LiveCrimson,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text("#${guest.slotIndex}", color = VipGold, fontSize = 9.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Latest Gift Toast
            val topGift = giftEvents.firstOrNull()
            if (topGift != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BrushColorOrSurface(topGift.rarity),
                    border = BorderStroke(1.dp, VipGold.copy(0.7f)),
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(topGift.giftEmoji, fontSize = 22.sp)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("${topGift.senderName} → ${topGift.giftName}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("x${topGift.quantity} · +${topGift.totalCost} puan", color = VipGold, fontSize = 10.sp)
                        }
                    }
                }
            }

            // Live Chat List
            LazyColumn(
                modifier = Modifier.fillMaxWidth().height(190.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(chatMessages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (msg.msgType == "GIFT") VipGold.copy(alpha = 0.22f) else Color(0x8805060D))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .clickable(enabled = isHost || isMod) {
                                onDeleteChat(msg.id)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "V${msg.senderVipLevel} ",
                            color = if (msg.senderRole == "founder") VipGold else NeonCyan,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${msg.senderName}: ",
                            color = Color(0xFFD8C6FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            msg.text,
                            color = if (msg.deleted) InkSubtle else Color.White,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bottom Action Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = chatText,
                    onValueChange = { if (it.length <= 400) chatText = it },
                    placeholder = { Text(if (isMuted) "Susturuldun" else "Yorum yaz...", color = InkMuted, fontSize = 13.sp) },
                    enabled = !isMuted,
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("live_chat_input"),
                    trailingIcon = {
                        IconButton(onClick = {
                            if (chatText.isNotBlank()) {
                                onSendChat(chatText)
                                chatText = ""
                            }
                        }) {
                            Icon(Icons.Filled.Send, contentDescription = "Gönder", tint = NeonCyan)
                        }
                    },
                )
                IconButton(onClick = { showGuestSheet = true }) {
                    Icon(Icons.Filled.Groups, contentDescription = "Konuklar", tint = NeonCyan)
                }
                if (isHost) {
                    IconButton(onClick = { showPkSheet = true }) {
                        Icon(Icons.Filled.SportsKabaddi, contentDescription = "PK Başlat", tint = NeonMagenta)
                    }
                    IconButton(onClick = { micOn = !micOn }) {
                        Icon(if (micOn) Icons.Filled.Mic else Icons.Filled.MicOff, contentDescription = "Mikrofon", tint = if (micOn) EmeraldOnline else LiveCrimson)
                    }
                    IconButton(onClick = { showModSheet = true }) {
                        Icon(Icons.Filled.Shield, contentDescription = "Moderatör", tint = VipGold)
                    }
                } else {
                    IconButton(
                        onClick = { showGiftSheet = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(NeonMagenta, VipGold)))
                            .testTag("live_gift_btn"),
                    ) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = "Hediye gönder", tint = Color.White)
                    }
                }
            }
        }

        // Full-Screen Rare Gift Animation Overlay
        AnimatedVisibility(
            visible = activeBannerGift != null,
            enter = scaleIn(tween(350)) + fadeIn(),
            exit = fadeOut(tween(400)),
            modifier = Modifier.align(Alignment.Center),
        ) {
            activeBannerGift?.let { g ->
                GlassCard(borderColor = VipGold, elevated = true) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(18.dp)) {
                        Text(g.giftEmoji, fontSize = 72.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("${g.rarity} HEDİYE!", color = VipGold, style = MaterialTheme.typography.titleLarge)
                        Text("${g.senderName} → ${g.quantity}x ${g.giftName}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }

        // Gift Picker Bottom Sheet
        if (showGiftSheet) {
            ModalBottomSheet(onDismissRequest = { showGiftSheet = false }) {
                var selectedQty by remember { mutableIntStateOf(1) }
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Hediye Gönder", style = MaterialTheme.typography.titleLarge)
                        Text("💰 ${privateUser?.coinBalance ?: 0L} Jeton", color = VipGold, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 5, 10, 50).forEach { q ->
                            FilterChip(selected = selectedQty == q, onClick = { selectedQty = q }, label = { Text("x$q") })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.height(320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(EchoCatalog.gifts, key = { it.id }) { gift ->
                            GlassCard(
                                borderColor = when (gift.rarity) {
                                    "VIP" -> VipGold
                                    "LEGENDARY" -> NeonMagenta
                                    "EPIC" -> ElectricViolet
                                    else -> LocalEchoColors.current.glassBorder
                                },
                                onClick = {
                                    onSendGift(gift, selectedQty)
                                    showGiftSheet = false
                                },
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    Text(gift.emoji, fontSize = 28.sp)
                                    Text(gift.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text("🪙 ${gift.cost * selectedQty}", color = VipGold, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Guest 1+8 Sheet
        if (showGuestSheet) {
            ModalBottomSheet(onDismissRequest = { showGuestSheet = false }) {
                Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                    Text("Çoklu Konuk Sistemi (1 + 8)", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    if (!isHost) {
                        val nextSlot = ((guests.maxOfOrNull { it.slotIndex } ?: 0) + 1).coerceIn(1, 8)
                        Neon3DButton(
                            text = "Konuk Olma İsteği Gönder (Koltuk #$nextSlot)",
                            icon = Icons.Filled.PersonAdd,
                            onClick = { onRequestGuest(nextSlot); showGuestSheet = false },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    guests.forEach { guest ->
                        GlassCard(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                EchoAvatar(name = guest.displayName, avatarPreset = guest.avatarPreset, size = 38.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${guest.displayName} (Koltuk #${guest.slotIndex})", style = MaterialTheme.typography.titleSmall)
                                    Text("Durum: ${guest.status}", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                                }
                                if (isHost) {
                                    if (guest.status == "REQUESTED") {
                                        TextButton(onClick = { onManageGuest(guest.guestUid, "JOINED", true, true) }) { Text("Kabul") }
                                    }
                                    IconButton(onClick = { onManageGuest(guest.guestUid, null, !guest.micOn, null) }) {
                                        Icon(if (guest.micOn) Icons.Filled.Mic else Icons.Filled.MicOff, contentDescription = "Mik", tint = NeonCyan)
                                    }
                                    IconButton(onClick = { onManageGuest(guest.guestUid, "REMOVED", false, false) }) {
                                        Icon(Icons.Filled.PersonRemove, contentDescription = "Çıkar", tint = LiveCrimson)
                                    }
                                }
                            }
                        }
                    }
                    if (guests.isEmpty()) {
                        Text("Henüz konuk isteği yok.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                    }
                }
            }
        }

        // PK Launch Sheet
        if (showPkSheet) {
            ModalBottomSheet(onDismissRequest = { showPkSheet = false }) {
                var selectedMode by remember { mutableStateOf("1V1") }
                var selectedDur by remember { mutableIntStateOf(60) }
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("PK Savaşı Başlat", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1V1", "2V2", "3V3", "5V5").forEach { m ->
                            FilterChip(selected = selectedMode == m, onClick = { selectedMode = m }, label = { Text(m) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 180, 300).forEach { d ->
                            FilterChip(selected = selectedDur == d, onClick = { selectedDur = d }, label = { Text("${d}sn") })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val opponents = allUsers.filter { it.userId != me?.userId }
                    if (opponents.isEmpty()) {
                        Text("Henüz rakip üye yok. İkinci kullanıcı katıldığında PK açılabilir.", color = InkMuted)
                    } else {
                        opponents.take(8).forEach { opp ->
                            GlassCard(modifier = Modifier.padding(vertical = 4.dp), onClick = {
                                onStartPk(opp, selectedMode, selectedDur)
                                showPkSheet = false
                            }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EchoAvatar(name = opp.displayName, avatarPreset = opp.avatarPreset, size = 38.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(opp.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text("VS Başlat", color = NeonMagenta, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Moderator Sheet
        if (showModSheet) {
            ModalBottomSheet(onDismissRequest = { showModSheet = false }) {
                Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                    Text("Moderatör Yönetimi", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    allUsers.filter { it.userId != me?.userId }.take(15).forEach { user ->
                        val mod = user.userId in stream.moderatorUids
                        GlassCard(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(user.displayName, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                TextButton(onClick = { onToggleMod(user.userId, !mod) }) {
                                    Text(if (mod) "Mod Al" else "Mod Yap", color = VipGold)
                                }
                                TextButton(onClick = { onMuteOrKick(user.userId, false) }) {
                                    Text("Sustur", color = NeonCyan)
                                }
                                TextButton(onClick = { onMuteOrKick(user.userId, true) }) {
                                    Text("Çıkar", color = LiveCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun BrushColorOrSurface(rarity: String): Color = when (rarity) {
    "VIP" -> Color(0xCC3B2600)
    "LEGENDARY" -> Color(0xCC3F0A2F)
    "EPIC" -> Color(0xCC211042)
    else -> Color(0xAA0C1024)
}

@Composable
private fun PkLiveBar(battle: PkBattle, remainingSec: Int, isHost: Boolean, onFinish: () -> Unit) {
    val total = (battle.leftScore + battle.rightScore).coerceAtLeast(1L)
    val leftRatio = (battle.leftScore.toFloat() / total.toFloat()).coerceIn(0.08f, 0.92f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xCC0A0D1E))
            .border(1.dp, NeonMagenta.copy(0.7f), RoundedCornerShape(16.dp))
            .padding(10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${battle.hostName} (${battle.leftScore})", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("⚔️ ${battle.mode} · ${remainingSec}s", color = VipGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("(${battle.rightScore}) ${battle.opponentName}", color = NeonMagenta, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp))) {
            Box(modifier = Modifier.weight(leftRatio).fillMaxHeight().background(NeonCyan))
            Box(modifier = Modifier.weight(1f - leftRatio).fillMaxHeight().background(NeonMagenta))
        }
        if (isHost) {
            TextButton(onClick = onFinish, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("PK'yı Bitir", color = VipGold, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun FloatingHeartView(xOffset: Float, onFinished: () -> Unit, modifier: Modifier) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
        onFinished()
    }
    Icon(
        imageVector = Icons.Filled.Favorite,
        contentDescription = null,
        tint = if (xOffset >= 0) NeonMagenta else NeonCyan,
        modifier = modifier
            .offset(x = xOffset.dp, y = (-progress.value * 260f).dp)
            .scale(0.8f + progress.value * 0.6f)
            .alpha(1f - progress.value)
            .size(28.dp),
    )
}
