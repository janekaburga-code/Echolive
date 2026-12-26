package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun StreamerPanelScreen(
    me: PublicUser,
    myStreams: List<LiveStream>,
    onBack: () -> Unit,
    onStartLive: () -> Unit,
) {
    BackHandler { onBack() }
    val totalViewers = remember(myStreams) { myStreams.sumOf { it.viewerCount } }
    val totalLikes = remember(myStreams) { myStreams.sumOf { it.likeCount } }
    val totalGifts = remember(myStreams) { myStreams.sumOf { it.giftPoints } }

    Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri") }
            Text("Yayıncı Paneli", style = MaterialTheme.typography.titleLarge)
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GlassCard(borderColor = NeonCyan.copy(0.6f), elevated = true) {
                    Text("Toplam Performans", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        PanelStat("${myStreams.size}", "Yayın")
                        PanelStat(formatCompactCount(totalViewers), "İzleyici")
                        PanelStat(formatCompactCount(totalLikes), "Beğeni")
                        PanelStat(formatCompactCount(totalGifts), "Hediye")
                    }
                    Spacer(Modifier.height(12.dp))
                    Neon3DButton(
                        text = "Yeni Yayın Başlat",
                        icon = Icons.Filled.Videocam,
                        onClick = onStartLive,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                GlassCard {
                    Text("Yayın Süresi & Takipçi", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text("Toplam Yayın Süresi: ${me.totalStreamMinutes} dk", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                    Text("Toplam Takipçi: ${me.followersCount}", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                    Text("PK Serisi: ${me.pkStreak} (${me.pkWins}G / ${me.pkLosses}M)", style = MaterialTheme.typography.bodyMedium, color = VipGold)
                }
            }
            item { Text("Yayın Geçmişi", style = MaterialTheme.typography.titleMedium) }
            if (myStreams.isEmpty()) {
                item {
                    EmptyEchoState(
                        icon = Icons.Filled.History,
                        title = "Henüz yayın geçmişin yok",
                        subtitle = "İlk yayınını açtığında tüm istatistiklerin gerçek zamanlı olarak burada listelenir.",
                    )
                }
            } else {
                items(myStreams, key = { it.id }) { stream ->
                    GlassCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stream.title, style = MaterialTheme.typography.titleSmall)
                                Text("${stream.category} · ${stream.status}", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("👁 ${stream.viewerCount}", fontSize = 11.sp)
                                Text("🎁 ${stream.giftPoints}", color = VipGold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
    }
}

@Composable
fun AdminCoinPanelScreen(
    me: PublicUser,
    allUsers: List<PublicUser>,
    privateUsers: List<PrivateUser>,
    reports: List<ReportItem>,
    securityLogs: List<SecurityLog>,
    liveStreams: List<LiveStream>,
    onBack: () -> Unit,
    onAdjustCoins: (PublicUser, Long, String) -> Unit,
    onUpdateVipAndBadges: (PublicUser, Int, List<String>) -> Unit,
    onSetUserRole: (PublicUser, String) -> Unit,
    onToggleBan: (PublicUser, Boolean) -> Unit,
    onResolveReport: (String, String, String) -> Unit,
    onPublishAnnouncement: (String, String, String) -> Unit,
) {
    BackHandler { onBack() }
    var tab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<PublicUser?>(null) }

    val filteredUsers = remember(allUsers, search) {
        val q = search.trim().lowercase()
        allUsers.filter {
            q.isEmpty() ||
                it.displayName.lowercase().contains(q) ||
                it.username.lowercase().contains(q) ||
                it.echoId.lowercase().contains(q)
        }
    }
    val privateMap = remember(privateUsers) { privateUsers.associateBy { it.userId } }

    Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri") }
            Column {
                Text(
                    if (me.isFounder) "👑 Kurucu Admin & Jeton Paneli" else "🛡️ Admin Kontrol Paneli",
                    style = MaterialTheme.typography.titleLarge,
                    color = VipGold,
                )
                Text("Gerçek Firestore sunucu kurallarıyla korunuyor", style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
        }

        // KPI Summary
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AdminMiniKpi("${allUsers.size}", "Üye", NeonCyan, Modifier.weight(1f))
            AdminMiniKpi("${liveStreams.size}", "Canlı", NeonMagenta, Modifier.weight(1f))
            AdminMiniKpi("${reports.count { it.status == "OPEN" }}", "Şikayet", LiveCrimson, Modifier.weight(1f))
            AdminMiniKpi(formatCompactCount(privateUsers.sumOf { it.coinBalance }), "Jeton", VipGold, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))

        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 16.dp, containerColor = Color.Transparent) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Jeton & Üyeler") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Şikayetler (${reports.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Duyuru") })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Güvenlik Log") })
        }
        Spacer(Modifier.height(10.dp))

        when (tab) {
            0 -> {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Üye ara (isim, @kullanıcıadı, ECHO ID)...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("admin_user_search"),
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredUsers, key = { it.userId }) { user ->
                        val priv = privateMap[user.userId]
                        GlassCard(
                            borderColor = if (user.isFounder) VipGold else LocalEchoColors.current.glassBorder,
                            onClick = { selectedUser = user },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                EchoAvatar(name = user.displayName, avatarPreset = user.avatarPreset, size = 44.dp, vipLevel = user.vipLevel, role = user.role)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${user.username} · ${user.echoId}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                                    Spacer(Modifier.height(3.dp))
                                    RoleBadgeChip(user.role, user.vipLevel)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("💰 ${priv?.coinBalance ?: 0L}", color = VipGold, fontWeight = FontWeight.Bold)
                                    if (user.banned) Text("YASAKLI", color = LiveCrimson, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text("Yönet ›", color = NeonCyan, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (reports.isEmpty()) {
                        item {
                            EmptyEchoState(Icons.Filled.VerifiedUser, "Açık şikayet yok", "Topluluk tertemiz!")
                        }
                    } else {
                        items(reports, key = { it.id }) { rep ->
                            GlassCard {
                                Text("${rep.targetType} · ${rep.reason}", style = MaterialTheme.typography.titleSmall, color = LiveCrimson)
                                if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodySmall)
                                Text("Durum: ${rep.status}", fontSize = 11.sp, color = NeonCyan)
                                if (rep.status == "OPEN") {
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { onResolveReport(rep.id, "RESOLVED", "İncelendi ve çözüldü.") }) { Text("Çözüldü") }
                                        OutlinedButton(onClick = { onResolveReport(rep.id, "DISMISSED", "Reddedildi.") }) { Text("Reddet") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                var annTitle by remember { mutableStateOf("") }
                var annBody by remember { mutableStateOf("") }
                var severity by remember { mutableStateOf("INFO") }
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassCard {
                        Text("Sistem Duyurusu Yayınla", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = annTitle,
                            onValueChange = { if (it.length <= 100) annTitle = it },
                            label = { Text("Başlık") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = annBody,
                            onValueChange = { if (it.length <= 600) annBody = it },
                            label = { Text("Duyuru Metni") },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("INFO", "EVENT", "VIP", "URGENT").forEach { s ->
                                FilterChip(selected = severity == s, onClick = { severity = s }, label = { Text(s) })
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Neon3DButton(
                            text = "Duyuruyu Yayınla",
                            icon = Icons.Filled.Campaign,
                            enabled = annTitle.trim().length >= 2 && annBody.trim().length >= 2,
                            onClick = {
                                onPublishAnnouncement(annTitle, annBody, severity)
                                annTitle = ""
                                annBody = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            3 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (securityLogs.isEmpty()) {
                        item { Text("Henüz güvenlik logu yok.", color = InkMuted) }
                    } else {
                        items(securityLogs, key = { it.id }) { log ->
                            GlassCard {
                                Text(log.action, style = MaterialTheme.typography.labelLarge, color = VipGold)
                                Text(log.detail, style = MaterialTheme.typography.bodySmall)
                                Text("Yapan: ${log.actorName}", fontSize = 10.sp, color = InkSubtle)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedUser?.let { target ->
        AdminUserManageDialog(
            target = target,
            currentCoins = privateMap[target.userId]?.coinBalance ?: 0L,
            canEditRoles = me.isFounder,
            onDismiss = { selectedUser = null },
            onAdjustCoins = { delta, note -> onAdjustCoins(target, delta, note) },
            onSaveVipBadges = { vip, badges -> onUpdateVipAndBadges(target, vip, badges) },
            onSetRole = { role -> onSetUserRole(target, role) },
            onToggleBan = { ban -> onToggleBan(target, ban) },
        )
    }
}

@Composable
private fun AdminMiniKpi(value: String, label: String, color: Color, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(label, color = Color.White.copy(0.8f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun AdminUserManageDialog(
    target: PublicUser,
    currentCoins: Long,
    canEditRoles: Boolean,
    onDismiss: () -> Unit,
    onAdjustCoins: (Long, String) -> Unit,
    onSaveVipBadges: (Int, List<String>) -> Unit,
    onSetRole: (String) -> Unit,
    onToggleBan: (Boolean) -> Unit,
) {
    var coinAmountText by remember { mutableStateOf("1000") }
    var coinNote by remember { mutableStateOf("") }
    var vipLevel by remember { mutableFloatStateOf(target.vipLevel.toFloat()) }
    var badges by remember { mutableStateOf(target.badges.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${target.displayName} Yönetimi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Mevcut Bakiye: 💰 $currentCoins Jeton", color = VipGold, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = coinAmountText,
                    onValueChange = { coinAmountText = it.filter { ch -> ch.isDigit() }.take(9) },
                    label = { Text("Jeton Miktarı") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_coin_amount_input"),
                )
                OutlinedTextField(
                    value = coinNote,
                    onValueChange = { if (it.length <= 200) coinNote = it },
                    label = { Text("Açıklama (opsiyonel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                // Quick Grant Chips
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(100L, 500L, 1000L, 5000L, 10000L, 50000L).forEach { amt ->
                        FilterChip(
                            selected = false,
                            onClick = { onAdjustCoins(amt, coinNote) },
                            label = { Text("+$amt") },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val amt = coinAmountText.toLongOrNull() ?: 0L
                            if (amt > 0L) onAdjustCoins(amt, coinNote)
                        },
                        modifier = Modifier.weight(1f).testTag("admin_grant_coins_btn"),
                    ) { Text("+ Jeton At") }
                    OutlinedButton(
                        onClick = {
                            val amt = coinAmountText.toLongOrNull() ?: 0L
                            if (amt > 0L) onAdjustCoins(-amt, coinNote)
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("- Düş", color = LiveCrimson) }
                }

                HorizontalDivider()
                Text("VIP Seviyesi: VIP ${vipLevel.toInt()}", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                Slider(
                    value = vipLevel,
                    onValueChange = { vipLevel = it },
                    valueRange = 1f..10f,
                    steps = 8,
                )
                Text("Rozetler", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EchoCatalog.badges.forEach { b ->
                        val active = b.id in badges
                        FilterChip(
                            selected = active,
                            onClick = {
                                badges = if (active) badges - b.id else badges + b.id
                            },
                            label = { Text("${b.emoji} ${b.label}", fontSize = 11.sp) },
                        )
                    }
                }
                Button(
                    onClick = { onSaveVipBadges(vipLevel.toInt(), badges.toList()) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("VIP & Rozetleri Kaydet") }

                if (canEditRoles && !target.isFounder) {
                    HorizontalDivider()
                    Text("Rol Ata (Yalnızca Kurucu)", style = MaterialTheme.typography.titleSmall, color = VipGold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("user" to "Üye", "moderator" to "Moderatör", "admin" to "Admin").forEach { (rKey, rLabel) ->
                            FilterChip(
                                selected = target.role == rKey,
                                onClick = { onSetRole(rKey) },
                                label = { Text(rLabel, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { onToggleBan(!target.banned) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (target.banned) "Yasağı Kaldır" else "Kullanıcıyı Yasakla", color = LiveCrimson) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Kapat") }
        },
    )
}
