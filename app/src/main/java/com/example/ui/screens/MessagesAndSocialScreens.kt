package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun MessagesHubScreen(
    me: PublicUser?,
    conversations: List<Conversation>,
    friendRequests: List<FriendRequestItem>,
    friendships: List<FriendshipItem>,
    followers: List<FollowEdge>,
    following: List<FollowEdge>,
    allUsers: List<PublicUser>,
    onOpenConversation: (Conversation, PublicUser?) -> Unit,
    onRespondFriendRequest: (FriendRequestItem, Boolean) -> Unit,
    onOpenProfile: (String) -> Unit,
    onStartChatWith: (PublicUser) -> Unit,
    onToggleFollow: (PublicUser) -> Unit,
    onSendFriendRequest: (PublicUser) -> Unit,
    onAcceptMessageRequest: (String) -> Unit,
) {
    val myUid = me?.userId ?: return
    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }

    val activeConvs = remember(conversations, search) {
        conversations.filter { it.status == "ACTIVE" }.filter { conv ->
            if (search.isBlank()) true
            else {
                val otherName = conv.memberNames.entries.firstOrNull { it.key != myUid }?.value ?: ""
                otherName.contains(search, ignoreCase = true) || conv.lastMessageText.contains(search, ignoreCase = true)
            }
        }
    }
    val msgRequests = remember(conversations, myUid) {
        conversations.filter { it.status == "REQUEST" && it.requestedBy != myUid }
    }
    val incomingFriendReqs = remember(friendRequests, myUid) {
        friendRequests.filter { it.status == "PENDING" && it.toUid == myUid }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Text("Mesajlar & Sosyal Ağ", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Sohbet veya arkadaş ara...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("messages_search_input"),
        )
        Spacer(Modifier.height(10.dp))

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp, containerColor = Color.Transparent) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Sohbetler (${activeConvs.size})") })
            val reqTotal = incomingFriendReqs.size + msgRequests.size
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("İstekler ($reqTotal)") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Arkadaşlar (${friendships.size})") })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Takip (${followers.size}/${following.size})") })
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (selectedTab) {
                0 -> {
                    if (activeConvs.isEmpty()) {
                        item {
                            EmptyEchoState(
                                icon = Icons.Filled.ChatBubbleOutline,
                                title = "Henüz sohbet yok",
                                subtitle = "Aşağıdaki üyelerden biriyle hemen gerçek zamanlı sohbet başlatabilirsin.",
                            )
                        }
                        val suggestions = allUsers.filter { it.userId != myUid }.take(6)
                        items(suggestions, key = { it.userId }) { u ->
                            GlassCard(onClick = { onStartChatWith(u) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EchoAvatar(name = u.displayName, avatarPreset = u.avatarPreset, size = 42.dp, isOnline = u.onlineNow && !u.hideOnline)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${u.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("Yaz", color = NeonCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        items(activeConvs, key = { it.id }) { conv ->
                            val otherUid = conv.memberUids.firstOrNull { it != myUid } ?: ""
                            val otherUser = allUsers.firstOrNull { it.userId == otherUid }
                            val otherName = otherUser?.displayName ?: conv.memberNames[otherUid] ?: "Kullanıcı"
                            val muted = myUid in conv.mutedBy
                            GlassCard(onClick = { onOpenConversation(conv, otherUser) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EchoAvatar(
                                        name = otherName,
                                        avatarPreset = otherUser?.avatarPreset ?: (conv.memberAvatars[otherUid]?.toInt() ?: 0),
                                        avatarUrl = otherUser?.avatarUrl,
                                        size = 48.dp,
                                        isOnline = (otherUser?.onlineNow == true) && (otherUser.hideOnline == false),
                                        vipLevel = otherUser?.vipLevel ?: 1,
                                        role = otherUser?.role ?: "user",
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(otherName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (muted) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(Icons.Filled.VolumeOff, contentDescription = "Sessizde", tint = InkSubtle, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Text(
                                            conv.lastMessageText.ifBlank { "Sohbeti başlat..." },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = InkSubtle)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (incomingFriendReqs.isNotEmpty()) {
                        item { Text("Arkadaşlık İstekleri", style = MaterialTheme.typography.titleMedium, color = NeonCyan) }
                        items(incomingFriendReqs, key = { it.id }) { req ->
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    EchoAvatar(name = req.fromName, avatarPreset = req.fromAvatarPreset, size = 44.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.fromName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${req.fromUsername}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    Button(
                                        onClick = { onRespondFriendRequest(req, true) },
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier.heightIn(min = 40.dp),
                                    ) { Text("Kabul", fontSize = 12.sp) }
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(onClick = { onRespondFriendRequest(req, false) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Reddet", tint = LiveCrimson)
                                    }
                                }
                            }
                        }
                    }
                    if (msgRequests.isNotEmpty()) {
                        item { Text("Mesaj İstekleri", style = MaterialTheme.typography.titleMedium, color = NeonMagenta) }
                        items(msgRequests, key = { it.id }) { conv ->
                            val otherUid = conv.memberUids.firstOrNull { it != myUid } ?: ""
                            val otherName = conv.memberNames[otherUid] ?: "Kullanıcı"
                            GlassCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(otherName, style = MaterialTheme.typography.titleSmall)
                                        Text(conv.lastMessageText, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                    }
                                    Button(onClick = { onAcceptMessageRequest(conv.id) }) { Text("Onayla") }
                                }
                            }
                        }
                    }
                    if (incomingFriendReqs.isEmpty() && msgRequests.isEmpty()) {
                        item {
                            EmptyEchoState(
                                icon = Icons.Filled.GroupAdd,
                                title = "Bekleyen istek yok",
                                subtitle = "Yeni arkadaşlık veya mesaj istekleri burada görünür.",
                            )
                        }
                    }
                }

                2 -> {
                    if (friendships.isEmpty()) {
                        item {
                            EmptyEchoState(
                                icon = Icons.Filled.Diversity3,
                                title = "Henüz arkadaşın yok",
                                subtitle = "Keşfet bölümünden gerçek üyeleri ekleyerek arkadaş ağını kur!",
                            )
                        }
                    } else {
                        items(friendships, key = { it.id }) { fr ->
                            val otherUid = if (fr.userA == myUid) fr.userB else fr.userA
                            val otherUser = allUsers.firstOrNull { it.userId == otherUid }
                            val name = otherUser?.displayName ?: if (fr.userA == myUid) fr.userBName else fr.userAName
                            GlassCard(onClick = { onOpenProfile(otherUid) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EchoAvatar(name = name, avatarPreset = otherUser?.avatarPreset ?: 0, size = 44.dp, isOnline = otherUser?.onlineNow == true)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleSmall)
                                        Text("Arkadaş 🤝", style = MaterialTheme.typography.bodySmall, color = EmeraldOnline)
                                    }
                                    IconButton(onClick = { otherUser?.let(onStartChatWith) }) {
                                        Icon(Icons.Filled.ChatBubble, contentDescription = "Mesaj yaz", tint = NeonCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item { Text("Takipçiler (${followers.size})", style = MaterialTheme.typography.titleMedium, color = NeonCyan) }
                    if (followers.isEmpty()) {
                        item { Text("Henüz takipçin yok.", color = InkMuted, modifier = Modifier.padding(vertical = 8.dp)) }
                    } else {
                        items(followers, key = { it.id }) { edge ->
                            GlassCard(onClick = { onOpenProfile(edge.followerUid) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EchoAvatar(name = edge.followerName, avatarPreset = edge.followerAvatarPreset, size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(edge.followerName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${edge.followerUsername}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    allUsers.firstOrNull { it.userId == edge.followerUid }?.let { u ->
                                        TextButton(onClick = { onSendFriendRequest(u) }) { Text("Arkadaş Ekle", fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("Takip Edilenler (${following.size})", style = MaterialTheme.typography.titleMedium, color = NeonMagenta)
                    }
                    if (following.isEmpty()) {
                        item { Text("Henüz kimseyi takip etmiyorsun.", color = InkMuted, modifier = Modifier.padding(vertical = 8.dp)) }
                    } else {
                        items(following, key = { it.id }) { edge ->
                            GlassCard(onClick = { onOpenProfile(edge.targetUid) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EchoAvatar(name = edge.targetName, avatarPreset = edge.targetAvatarPreset, size = 40.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(edge.targetName, style = MaterialTheme.typography.titleSmall)
                                        Text("@${edge.targetUsername}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    }
                                    allUsers.firstOrNull { it.userId == edge.targetUid }?.let { u ->
                                        TextButton(onClick = { onToggleFollow(u) }) { Text("Çıkar", color = LiveCrimson, fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatThreadScreen(
    convId: String,
    me: PublicUser?,
    otherUser: PublicUser?,
    otherFallbackName: String,
    messages: List<ChatMessage>,
    isMuted: Boolean,
    isBlocked: Boolean,
    onBack: () -> Unit,
    onSendMessage: (text: String, msgType: String, mediaRef: String?, voiceSec: Int?) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onToggleBlock: (Boolean) -> Unit,
    onReport: (String, String) -> Unit,
    onOpenProfile: (String) -> Unit,
) {
    BackHandler { onBack() }
    val myUid = me?.userId ?: return
    val targetName = otherUser?.displayName ?: otherFallbackName
    var input by remember { mutableStateOf("") }
    var showEmoji by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var recordingVoice by remember { mutableStateOf(false) }
    var voiceSec by remember { mutableIntStateOf(0) }
    var showReportDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onSendMessage("Fotoğraf paylaşıldı", "IMAGE", uri.toString().take(480), null)
        }
    }

    LaunchedEffect(recordingVoice) {
        if (recordingVoice) {
            voiceSec = 0
            while (recordingVoice && voiceSec < 120) {
                delay(1000L)
                voiceSec += 1
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Header
        Surface(
            color = LocalEchoColors.current.glassElevated,
            border = BorderStroke(1.dp, LocalEchoColors.current.glassBorder),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { otherUser?.userId?.let(onOpenProfile) },
                ) {
                    EchoAvatar(
                        name = targetName,
                        avatarPreset = otherUser?.avatarPreset ?: 0,
                        avatarUrl = otherUser?.avatarUrl,
                        size = 40.dp,
                        isOnline = otherUser?.onlineNow == true && otherUser.hideOnline == false,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(targetName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (otherUser?.onlineNow == true && otherUser.hideOnline == false) "Çevrimiçi" else "Son görülme gizli/çevrimdışı",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (otherUser?.onlineNow == true && otherUser.hideOnline == false) EmeraldOnline else InkSubtle,
                        )
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Seçenekler")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (isMuted) "Sesi Aç" else "Sohbeti Sessize Al") },
                            onClick = { showMenu = false; onToggleMute(!isMuted) },
                        )
                        DropdownMenuItem(
                            text = { Text(if (isBlocked) "Engeli Kaldır" else "Kullanıcıyı Engelle") },
                            onClick = { showMenu = false; onToggleBlock(!isBlocked) },
                        )
                        DropdownMenuItem(
                            text = { Text("Şikayet Et", color = LiveCrimson) },
                            onClick = { showMenu = false; showReportDialog = true },
                        )
                    }
                }
            }
        }

        // Message List
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages.isEmpty()) {
                item {
                    EmptyEchoState(
                        icon = Icons.Filled.WavingHand,
                        title = "İlk mesajı sen gönder!",
                        subtitle = "$targetName ile gerçek zamanlı birebir sohbet hazır.",
                    )
                }
            }
            items(messages, key = { it.id }) { msg ->
                val mine = msg.senderUid == myUid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (mine) 18.dp else 4.dp,
                            bottomEnd = if (mine) 4.dp else 18.dp,
                        ),
                        color = if (mine) MaterialTheme.colorScheme.primary else LocalEchoColors.current.glassElevated,
                        border = BorderStroke(1.dp, if (mine) Color.White.copy(0.2f) else LocalEchoColors.current.glassBorder),
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .clickable(enabled = mine && !msg.deleted) {
                                onDeleteMessage(msg.id)
                            },
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            when (msg.msgType) {
                                "IMAGE" -> {
                                    if (!msg.mediaRef.isNullOrBlank()) {
                                        AsyncImage(
                                            model = msg.mediaRef,
                                            contentDescription = "Gönderilen fotoğraf",
                                            modifier = Modifier.size(180.dp).clip(RoundedCornerShape(12.dp)),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                    }
                                    Text(msg.text, color = Color.White, style = MaterialTheme.typography.bodySmall)
                                }
                                "VOICE" -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Oynat", tint = NeonCyan)
                                        Text("Sesli Mesaj · ${msg.voiceDurationSec ?: 1} sn", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                else -> {
                                    Text(
                                        msg.text,
                                        color = if (msg.deleted) InkSubtle else Color.White,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                            }
                            if (mine) {
                                Row(modifier = Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.DoneAll, contentDescription = "Okundu", tint = NeonCyan, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Emoji Strip
        if (showEmoji) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LocalEchoColors.current.glassElevated)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EchoCatalog.quickEmojis.forEach { e ->
                    Text(
                        text = e,
                        fontSize = 24.sp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { input += e },
                    )
                }
            }
        }

        // Composer
        Surface(color = LocalEchoColors.current.glassElevated) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { showEmoji = !showEmoji }) {
                    Icon(Icons.Filled.EmojiEmotions, contentDescription = "Emoji", tint = VipGold)
                }
                IconButton(onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(Icons.Filled.Image, contentDescription = "Fotoğraf", tint = NeonCyan)
                }
                IconButton(onClick = {
                    if (recordingVoice) {
                        recordingVoice = false
                        onSendMessage("Sesli mesaj", "VOICE", null, voiceSec.coerceAtLeast(1))
                    } else {
                        recordingVoice = true
                    }
                }) {
                    Icon(
                        if (recordingVoice) Icons.Filled.StopCircle else Icons.Filled.Mic,
                        contentDescription = "Sesli mesaj",
                        tint = if (recordingVoice) LiveCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 1200) input = it },
                    placeholder = { Text(if (recordingVoice) "Ses kaydı: ${voiceSec}sn..." else "Mesaj yaz...") },
                    enabled = !isBlocked,
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f).testTag("dm_input"),
                )
                IconButton(
                    enabled = input.isNotBlank() && !isBlocked,
                    onClick = {
                        onSendMessage(input.trim(), "TEXT", null, null)
                        input = ""
                    },
                    modifier = Modifier.testTag("dm_send_btn"),
                ) {
                    Icon(Icons.Filled.Send, contentDescription = "Gönder", tint = NeonCyan)
                }
            }
        }
    }

    if (showReportDialog) {
        ReportUserDialog(
            targetName = targetName,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                onReport(reason, details)
            },
        )
    }
}

@Composable
fun ReportUserDialog(
    targetName: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit,
) {
    var reason by remember { mutableStateOf("Spam veya Taciz") }
    var details by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$targetName — Şikayet Et") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Spam veya Taciz", "Uygunsuz İçerik", "Dolandırıcılık", "Taklit Hesap").forEach { r ->
                        FilterChip(selected = reason == r, onClick = { reason = r }, label = { Text(r, fontSize = 11.sp) })
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 500) details = it },
                    label = { Text("Açıklama (opsiyonel)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(reason, details) }) { Text("Gönder") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        },
    )
}
