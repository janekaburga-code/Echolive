package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    me: PublicUser?,
    privateUser: PrivateUser?,
    liveStreams: List<LiveStream>,
    activeUsers: List<PublicUser>,
    followingUids: Set<String>,
    pkBattles: List<PkBattle>,
    announcements: List<Announcement>,
    unreadNotifs: Int,
    onOpenNotifications: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onJoinStream: (LiveStream) -> Unit,
    onToggleFollow: (PublicUser) -> Unit,
    onGoLive: () -> Unit,
    onClaimDailyBonus: () -> Unit,
    onOpenAdminPanel: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf("Tümü") }
    val filteredStreams = remember(liveStreams, selectedCategory) {
        when (selectedCategory) {
            "Tümü" -> liveStreams
            "PK Arena" -> liveStreams.filter { it.pkActive }
            else -> liveStreams.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }
    val followedStreams = remember(liveStreams, followingUids) {
        liveStreams.filter { it.hostUid in followingUids }
    }
    val pkStreams = remember(liveStreams) { liveStreams.filter { it.pkActive } }
    val featuredUsers = remember(activeUsers) { activeUsers.take(12) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top App Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            EchoBrandLogo()
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("home_search_btn"),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Ara", tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(
                    onClick = onOpenMessages,
                    modifier = Modifier.testTag("home_messages_btn"),
                ) {
                    Icon(Icons.Outlined.MailOutline, contentDescription = "Mesaj kutusu", tint = MaterialTheme.colorScheme.onBackground)
                }
                Box {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notif_btn"),
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Bildirimler", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    if (unreadNotifs > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-6).dp, y = 8.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(LiveCrimson),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (unreadNotifs > 9) "9+" else "$unreadNotifs", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { me?.userId?.let(onOpenProfile) }
                        .testTag("home_avatar_btn"),
                ) {
                    EchoAvatar(
                        name = me?.displayName ?: "E",
                        avatarPreset = me?.avatarPreset ?: 0,
                        avatarUrl = me?.avatarUrl,
                        size = 34.dp,
                        frameId = me?.frameId ?: "default",
                        vipLevel = me?.vipLevel ?: 1,
                        role = me?.role ?: "user",
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 4.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Founder Admin Quick Banner
            if (me?.isAdminRole == true) {
                item {
                    GlassCard(
                        borderColor = VipGold.copy(alpha = 0.7f),
                        elevated = true,
                        onClick = onOpenAdminPanel,
                        modifier = Modifier.testTag("home_admin_banner"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(VipGold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = VipGold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (me.isFounder) "Kurucu Admin & Jeton Paneli" else "Admin Kontrol Paneli",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VipGold,
                                )
                                Text(
                                    "Üyelere jeton gönder, VIP & rozet ver, şikayetleri yönet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = VipGold)
                        }
                    }
                }
            }

            // Announcement Banner
            if (announcements.isNotEmpty()) {
                item {
                    val topAnn = announcements.first()
                    GlassCard(borderColor = NeonCyan.copy(alpha = 0.55f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = NeonCyan)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topAnn.title, style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                                Text(topAnn.body, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Hero Stage Banner + Daily Bonus & Coin Balance
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, GlassBorder, RoundedCornerShape(24.dp)),
                ) {
                    val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_echolive) else null
                    AsyncImage(
                        model = R.drawable.img_hero_echolive,
                        contentDescription = "ECHOLİVE canlı sahne",
                        placeholder = previewHero,
                        error = previewHero,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xE605060D), Color(0x8805060D), Color(0x3305060D))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Hoş geldin, ${me?.displayName?.substringBefore(" ") ?: "Üye"}", style = MaterialTheme.typography.titleLarge, color = Color.White)
                                Text("💰 ${formatCompactCount(privateUser?.coinBalance ?: 0L)} Jeton", style = MaterialTheme.typography.labelMedium, color = VipGold)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = VipGold.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, VipGold),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onClaimDailyBonus)
                                    .testTag("daily_bonus_btn"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = VipGold, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("+100 Bonus", color = VipGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Neon3DButton(
                                text = "Yayın Başlat",
                                icon = Icons.Filled.Videocam,
                                onClick = onGoLive,
                                modifier = Modifier.height(44.dp),
                            )
                            Text(
                                "${liveStreams.size} aktif yayın · ${activeUsers.size} üye",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Categories
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EchoCatalog.streamCategories.forEach { category ->
                        val selected = selectedCategory == category
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else LocalEchoColors.current.glassSurface,
                            border = BorderStroke(1.dp, if (selected) NeonCyan else LocalEchoColors.current.glassBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectedCategory = category }
                                .testTag("cat_$category"),
                        ) {
                            Text(
                                text = category,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Featured Streamers / Members
            item {
                SectionHeader("Öne Çıkan Üyeler & Yayıncılar", "Keşfet") { onOpenSearch() }
                Spacer(Modifier.height(8.dp))
                if (featuredUsers.isEmpty()) {
                    ShimmerBox(modifier = Modifier.fillMaxWidth().height(76.dp))
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(featuredUsers, key = { it.userId }) { user ->
                            Column(
                                modifier = Modifier
                                    .width(72.dp)
                                    .clickable { onOpenProfile(user.userId) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                EchoAvatar(
                                    name = user.displayName,
                                    avatarPreset = user.avatarPreset,
                                    avatarUrl = user.avatarUrl,
                                    size = 54.dp,
                                    frameId = user.frameId,
                                    isLive = user.liveNow,
                                    isOnline = user.onlineNow && !user.hideOnline,
                                    vipLevel = user.vipLevel,
                                    role = user.role,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    user.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // PK Arena Banner
            if (pkStreams.isNotEmpty() || pkBattles.isNotEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, NeonMagenta.copy(0.6f), RoundedCornerShape(20.dp))
                            .clickable { pkStreams.firstOrNull()?.let(onJoinStream) },
                    ) {
                        val previewPk = if (LocalInspectionMode.current) painterResource(R.drawable.img_pk_arena) else null
                        AsyncImage(
                            model = R.drawable.img_pk_arena,
                            contentDescription = "PK Arena",
                            placeholder = previewPk,
                            error = previewPk,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x6605060D))
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("⚔️ CANLI PK SAVAŞLARI", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text("${pkBattles.size} aktif mücadele devam ediyor", style = MaterialTheme.typography.bodySmall, color = NeonCyan)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = NeonMagenta,
                            ) {
                                Text("İZLE", modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Followed Streams
            if (followedStreams.isNotEmpty()) {
                item {
                    SectionHeader("Takip Edilen Canlı Yayınlar")
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(followedStreams, key = { it.id }) { stream ->
                            LiveStreamCard(
                                stream = stream,
                                isFollowing = true,
                                onJoin = { onJoinStream(stream) },
                                onToggleFollow = {
                                    activeUsers.firstOrNull { it.userId == stream.hostUid }?.let(onToggleFollow)
                                },
                                modifier = Modifier.width(260.dp),
                            )
                        }
                    }
                }
            }

            // Popular / Filtered Live Streams
            item {
                SectionHeader(if (selectedCategory == "Tümü") "Popüler Canlı Yayınlar" else "$selectedCategory Yayınları")
            }

            if (filteredStreams.isEmpty()) {
                item {
                    EmptyEchoState(
                        icon = Icons.Filled.LiveTv,
                        title = "Şu an aktif yayın yok",
                        subtitle = "Demo içerik kullanılmıyor. İlk gerçek canlı yayını sen başlat ve topluluğu topla!",
                        actionLabel = "İlk Yayını Başlat",
                        onAction = onGoLive,
                    )
                }
            } else {
                items(filteredStreams, key = { it.id }) { stream ->
                    LiveStreamCard(
                        stream = stream,
                        isFollowing = stream.hostUid in followingUids,
                        onJoin = { onJoinStream(stream) },
                        onToggleFollow = {
                            activeUsers.firstOrNull { it.userId == stream.hostUid }?.let(onToggleFollow)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionText: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (actionText != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionText, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
fun LiveStreamCard(
    stream: LiveStream,
    isFollowing: Boolean,
    onJoin: () -> Unit,
    onToggleFollow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val followBg by animateColorAsState(
        if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else NeonMagenta,
        label = "follow_bg",
    )
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = if (stream.pkActive) NeonMagenta.copy(0.65f) else LocalEchoColors.current.glassBorder,
        onClick = onJoin,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                EchoAvatar(
                    name = stream.hostName,
                    avatarPreset = stream.hostAvatarPreset,
                    avatarUrl = stream.hostAvatarUrl,
                    size = 46.dp,
                    isLive = true,
                    vipLevel = stream.hostVipLevel,
                    role = stream.hostRole,
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stream.hostName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("@${stream.hostUsername}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = followBg,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggleFollow),
            ) {
                Text(
                    if (isFollowing) "Takipte" else "+ Takip",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(stream.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                MetaChip(stream.category, NeonCyan)
                MetaChip("👁 ${formatCompactCount(stream.viewerCount)}", Color.White)
                if (stream.pkActive) MetaChip("⚔️ PK", NeonMagenta)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onJoin),
            ) {
                Text(
                    "Katıl",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun MetaChip(text: String, tint: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.5.dp, tint.copy(alpha = 0.4f)),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun DiscoverScreen(
    me: PublicUser?,
    activeUsers: List<PublicUser>,
    liveStreams: List<LiveStream>,
    followingUids: Set<String>,
    friendUids: Set<String>,
    pendingOutgoingUids: Set<String>,
    onOpenProfile: (String) -> Unit,
    onToggleFollow: (PublicUser) -> Unit,
    onSendFriendRequest: (PublicUser) -> Unit,
    onOpenChat: (PublicUser) -> Unit,
    onJoinStream: (LiveStream) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Üyeler & Arkadaş Ekle, 1 = Liderlik Tablosu
    var leaderPeriod by remember { mutableStateOf("Günlük") }
    var leaderMetric by remember { mutableStateOf("XP") }

    val filteredUsers = remember(activeUsers, query, me?.userId) {
        val q = query.trim().lowercase()
        activeUsers.filter { user ->
            q.isEmpty() ||
                user.displayName.lowercase().contains(q) ||
                user.username.lowercase().contains(q) ||
                user.echoId.lowercase().contains(q)
        }
    }

    val rankedUsers = remember(activeUsers, leaderMetric) {
        when (leaderMetric) {
            "Hediye" -> activeUsers.sortedByDescending { it.totalGiftPoints }
            "Beğeni" -> activeUsers.sortedByDescending { it.totalLikes }
            "PK" -> activeUsers.sortedByDescending { it.pkWins }
            "Takipçi" -> activeUsers.sortedByDescending { it.followersCount }
            else -> activeUsers.sortedByDescending { it.xp }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Text("Keşfet & Liderlik", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("İsim, @kullanıcıadı veya ECHO ID ara...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Temizle")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("discover_search_input"),
        )
        Spacer(Modifier.height(12.dp))

        TabRow(selectedTabIndex = tabIndex, containerColor = Color.Transparent) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Üyeler & Arkadaş") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Liderlik Tablosu") })
        }
        Spacer(Modifier.height(12.dp))

        if (tabIndex == 0) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filteredUsers.isEmpty()) {
                    item {
                        EmptyEchoState(
                            icon = Icons.Filled.PersonSearch,
                            title = "Kullanıcı bulunamadı",
                            subtitle = "Farklı bir isim, kullanıcı adı veya ECHO ID deneyin.",
                        )
                    }
                } else {
                    items(filteredUsers, key = { it.userId }) { user ->
                        val isSelf = user.userId == me?.userId
                        val isFollow = user.userId in followingUids
                        val isFriend = user.userId in friendUids
                        val isPending = user.userId in pendingOutgoingUids
                        UserDirectoryCard(
                            user = user,
                            isSelf = isSelf,
                            isFollowing = isFollow,
                            isFriend = isFriend,
                            isRequestPending = isPending,
                            onClick = { onOpenProfile(user.userId) },
                            onFollow = { onToggleFollow(user) },
                            onAddFriend = { onSendFriendRequest(user) },
                            onMessage = { onOpenChat(user) },
                        )
                    }
                }
            }
        } else {
            // Leaderboard Tab
            LazyColumn(
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Günlük", "Haftalık", "Aylık").forEach { p ->
                            FilterChip(
                                selected = leaderPeriod == p,
                                onClick = { leaderPeriod = p },
                                label = { Text(p) },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("XP", "Hediye", "Beğeni", "PK", "Takipçi").forEach { m ->
                            FilterChip(
                                selected = leaderMetric == m,
                                onClick = { leaderMetric = m },
                                label = { Text(m) },
                            )
                        }
                    }
                }

                if (rankedUsers.isNotEmpty()) {
                    item {
                        TopThreePodium(
                            topUsers = rankedUsers.take(3),
                            metric = leaderMetric,
                            onOpenProfile = onOpenProfile,
                        )
                    }
                }

                items(rankedUsers.drop(3), key = { it.userId }) { user ->
                    val rank = rankedUsers.indexOf(user) + 1
                    val score = metricValue(user, leaderMetric)
                    GlassCard(onClick = { onOpenProfile(user.userId) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("#$rank", style = MaterialTheme.typography.titleMedium, color = NeonCyan, modifier = Modifier.width(34.dp))
                            EchoAvatar(
                                name = user.displayName,
                                avatarPreset = user.avatarPreset,
                                avatarUrl = user.avatarUrl,
                                size = 40.dp,
                                vipLevel = user.vipLevel,
                                role = user.role,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                RoleBadgeChip(user.role, user.vipLevel)
                            }
                            Text(formatCompactCount(score), style = MaterialTheme.typography.titleSmall, color = VipGold)
                        }
                    }
                }
            }
        }
    }
}

private fun metricValue(user: PublicUser, metric: String): Long = when (metric) {
    "Hediye" -> user.totalGiftPoints
    "Beğeni" -> user.totalLikes
    "PK" -> user.pkWins
    "Takipçi" -> user.followersCount
    else -> user.xp
}

@Composable
private fun TopThreePodium(
    topUsers: List<PublicUser>,
    metric: String,
    onOpenProfile: (String) -> Unit,
) {
    GlassCard(borderColor = VipGold.copy(alpha = 0.55f), elevated = true) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom,
        ) {
            if (topUsers.size > 1) PodiumSpot(topUsers[1], 2, Color(0xFFC0D0E8), metric, onOpenProfile)
            if (topUsers.isNotEmpty()) PodiumSpot(topUsers[0], 1, VipGold, metric, onOpenProfile)
            if (topUsers.size > 2) PodiumSpot(topUsers[2], 3, Color(0xFFD98E54), metric, onOpenProfile)
        }
    }
}

@Composable
private fun PodiumSpot(
    user: PublicUser,
    rank: Int,
    accent: Color,
    metric: String,
    onClick: (String) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(96.dp)
            .clickable { onClick(user.userId) },
    ) {
        Text(if (rank == 1) "👑 #1" else "#$rank", color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        EchoAvatar(
            name = user.displayName,
            avatarPreset = user.avatarPreset,
            avatarUrl = user.avatarUrl,
            size = if (rank == 1) 64.dp else 50.dp,
            frameId = user.frameId,
            vipLevel = user.vipLevel,
            role = user.role,
        )
        Spacer(Modifier.height(4.dp))
        Text(user.displayName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${formatCompactCount(metricValue(user, metric))} $metric", fontSize = 11.sp, color = accent, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun UserDirectoryCard(
    user: PublicUser,
    isSelf: Boolean,
    isFollowing: Boolean,
    isFriend: Boolean,
    isRequestPending: Boolean,
    onClick: () -> Unit,
    onFollow: () -> Unit,
    onAddFriend: () -> Unit,
    onMessage: () -> Unit,
) {
    GlassCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            EchoAvatar(
                name = user.displayName,
                avatarPreset = user.avatarPreset,
                avatarUrl = user.avatarUrl,
                size = 48.dp,
                frameId = user.frameId,
                isLive = user.liveNow,
                isOnline = user.onlineNow && !user.hideOnline,
                vipLevel = user.vipLevel,
                role = user.role,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(user.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("@${user.username} · ${user.echoId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                RoleBadgeChip(user.role, user.vipLevel)
            }
        }
        if (!isSelf) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onFollow,
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(if (isFollowing) "Takipte" else "Takip Et", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onAddFriend,
                    enabled = !isFriend && !isRequestPending,
                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(
                        when {
                            isFriend -> "Arkadaş ✓"
                            isRequestPending -> "Bekliyor"
                            else -> "Arkadaş Ekle"
                        },
                        fontSize = 12.sp,
                    )
                }
                IconButton(onClick = onMessage) {
                    Icon(Icons.Filled.ChatBubbleOutline, contentDescription = "Mesaj gönder", tint = NeonCyan)
                }
            }
        }
    }
}
