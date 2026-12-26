package com.example.ui.components

import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.*

@Composable
fun EchoBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val extra = LocalEchoColors.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val baseBrush = Brush.verticalGradient(
                    colors = listOf(extra.backgroundTop, extra.backgroundBottom)
                )
                val glow1 = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.10f),
                    radius = size.maxDimension * 0.45f,
                )
                val glow2 = Brush.radialGradient(
                    colors = listOf(secondary.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.28f),
                    radius = size.maxDimension * 0.40f,
                )
                val glow3 = Brush.radialGradient(
                    colors = listOf(tertiary.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.25f, size.height * 0.88f),
                    radius = size.maxDimension * 0.42f,
                )
                onDrawBehind {
                    drawRect(baseBrush)
                    if (extra.isDark) {
                        drawRect(glow1)
                        drawRect(glow2)
                        drawRect(glow3)
                    }
                }
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    borderColor: Color = LocalEchoColors.current.glassBorder,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val extra = LocalEchoColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val bgColor = if (elevated) extra.glassElevated else extra.glassSurface
    Surface(
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = bgColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (elevated) 6.dp else 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun Neon3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    gradient: List<Color> = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary),
    enabled: Boolean = true,
    loading: Boolean = false,
    testTag: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "btn_scale"
    )
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 52.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = gradient.first(),
                spotColor = gradient.last(),
            )
            .clip(shape)
            .background(
                if (enabled) Brush.horizontalGradient(gradient)
                else Brush.horizontalGradient(listOf(Color.Gray.copy(0.4f), Color.Gray.copy(0.3f)))
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                enabled = enabled && !loading,
                onClick = onClick,
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.5.dp,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val avatarPalettes = listOf(
    listOf(Color(0xFF9B5CFF), Color(0xFF00E5FF)),
    listOf(Color(0xFFFF2E93), Color(0xFF9B5CFF)),
    listOf(Color(0xFF00E5FF), Color(0xFF00A8FF)),
    listOf(Color(0xFFFFD166), Color(0xFFFF2E93)),
    listOf(Color(0xFF00E676), Color(0xFF00B0FF)),
    listOf(Color(0xFF7B2FF7), Color(0xFFF107A3)),
    listOf(Color(0xFFFF6B6B), Color(0xFFFFD166)),
    listOf(Color(0xFF4FACFE), Color(0xFF00F2FE)),
)

fun coverBrush(preset: Int): Brush {
    val pair = avatarPalettes[(preset.coerceAtLeast(0)) % avatarPalettes.size]
    return Brush.linearGradient(listOf(pair[0].copy(alpha = 0.85f), pair[1].copy(alpha = 0.55f), VoidObsidian))
}

@Composable
fun EchoAvatar(
    name: String,
    avatarPreset: Int = 0,
    avatarUrl: String? = null,
    size: Dp = 48.dp,
    frameId: String = "default",
    isLive: Boolean = false,
    isOnline: Boolean = false,
    vipLevel: Int = 1,
    role: String = "user",
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionIntensity.current
    val pulse = if (motion == "LOW" || (!isLive && role != "founder" && vipLevel < 8)) {
        1f
    } else {
        val infinite = rememberInfiniteTransition(label = "avatar_pulse")
        infinite.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                tween(1400, easing = FastOutSlowInEasing),
                RepeatMode.Reverse,
            ),
            label = "ring_scale"
        ).value
    }

    val ringColors = when {
        role == "founder" || frameId == "founder_cosmos" -> listOf(VipGold, NeonMagenta, ElectricViolet, NeonCyan)
        isLive -> listOf(LiveCrimson, NeonMagenta, VipGold)
        frameId == "royal_gold" || vipLevel >= 7 -> listOf(VipGold, VipAmber, Color(0xFFFFE59A))
        frameId == "magenta_glow" -> listOf(NeonMagenta, ElectricViolet)
        frameId == "violet_pulse" -> listOf(ElectricViolet, NeonCyan)
        else -> listOf(NeonCyan.copy(alpha = 0.7f), ElectricViolet.copy(alpha = 0.7f))
    }

    val palette = avatarPalettes[(avatarPreset.coerceAtLeast(0)) % avatarPalettes.size]
    val initials = remember(name) {
        name.trim().split(" ").filter { it.isNotBlank() }
            .take(2).joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "E" }
    }

    Box(modifier = modifier.size(size + 8.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size + 6.dp)
                .scale(pulse)
                .border(
                    width = if (role == "founder" || isLive || vipLevel >= 5) 2.5.dp else 1.5.dp,
                    brush = Brush.sweepGradient(ringColors),
                    shape = CircleShape,
                )
        )
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(palette)),
            contentAlignment = Alignment.Center,
        ) {
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = "$name profil fotoğrafı",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = initials,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.34f).sp,
                )
            }
        }
        if (isLive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(6.dp))
                    .background(LiveCrimson)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text("CANLI", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        } else if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-2).dp, y = (-2).dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(EmeraldOnline)
                    .border(2.dp, VoidObsidian, CircleShape)
            )
        }
    }
}

@Composable
fun RoleBadgeChip(role: String, vipLevel: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (role == "founder") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = VipGold.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, VipGold),
            ) {
                Text(
                    "👑 KURUCU",
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    color = VipGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else if (role == "admin") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = NeonCyan.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, NeonCyan),
            ) {
                Text(
                    "🛡️ ADMİN",
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    color = NeonCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else if (role == "moderator") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ElectricViolet.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, ElectricViolet),
            ) {
                Text(
                    "⚔️ MOD",
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    color = Color(0xFFDCC9FF),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (vipLevel >= 7) VipGold.copy(alpha = 0.16f) else ElectricViolet.copy(alpha = 0.22f),
            border = BorderStroke(1.dp, if (vipLevel >= 7) VipGold.copy(0.7f) else ElectricViolet.copy(0.7f)),
        ) {
            Text(
                "VIP $vipLevel",
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                color = if (vipLevel >= 7) VipGold else Color(0xFFDCC9FF),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun EmptyEchoState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Neon3DButton(text = actionLabel, onClick = onAction, icon = Icons.Filled.Add)
            }
        }
    }
}

@Composable
fun ShimmerBox(modifier: Modifier = Modifier, cornerRadius: Dp = 14.dp) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = 0f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "shimmer_x"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
                    start = Offset(x - 300f, 0f),
                    end = Offset(x, 120f),
                )
            )
    )
}

@Composable
fun EchoBrandLogo(modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.echolive_icon_fg) else null
        AsyncImage(
            model = R.drawable.echolive_icon_fg,
            contentDescription = "ECHOLİVE logosu",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "ECHOLİVE",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

enum class MainTab(val route: String, val label: String) {
    HOME("home", "Ana Sayfa"),
    DISCOVER("discover", "Keşfet"),
    GO_LIVE("go_live", "Yayın"),
    MESSAGES("messages", "Mesajlar"),
    PROFILE("profile", "Profil"),
}

@Composable
fun EchoBottomNavBar(
    currentTab: MainTab,
    unreadMessages: Int,
    onSelect: (MainTab) -> Unit,
) {
    val extra = LocalEchoColors.current
    val pulse = rememberInfiniteTransition(label = "golive_pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    ).value

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars),
        color = extra.glassElevated,
        border = BorderStroke(1.dp, extra.glassBorder.copy(alpha = 0.45f)),
        tonalElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            NavBarItem(
                selected = currentTab == MainTab.HOME,
                label = "Ana Sayfa",
                icon = if (currentTab == MainTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                onClick = { onSelect(MainTab.HOME) },
                testTag = "nav_home",
            )
            NavBarItem(
                selected = currentTab == MainTab.DISCOVER,
                label = "Keşfet",
                icon = if (currentTab == MainTab.DISCOVER) Icons.Filled.Explore else Icons.Outlined.Explore,
                onClick = { onSelect(MainTab.DISCOVER) },
                testTag = "nav_discover",
            )
            // Raised 3D Neon Go-Live button
            Box(
                modifier = Modifier
                    .offset(y = (-8).dp)
                    .scale(pulse)
                    .size(58.dp)
                    .shadow(14.dp, CircleShape, ambientColor = NeonMagenta, spotColor = ElectricViolet)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(NeonMagenta, ElectricViolet, NeonCyan)))
                    .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    .clickable(onClick = { onSelect(MainTab.GO_LIVE) })
                    .testTag("nav_go_live"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = "Canlı Yayın Başlat",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                )
            }
            NavBarItem(
                selected = currentTab == MainTab.MESSAGES,
                label = "Mesajlar",
                icon = if (currentTab == MainTab.MESSAGES) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                badgeCount = unreadMessages,
                onClick = { onSelect(MainTab.MESSAGES) },
                testTag = "nav_messages",
            )
            NavBarItem(
                selected = currentTab == MainTab.PROFILE,
                label = "Profil",
                icon = if (currentTab == MainTab.PROFILE) Icons.Filled.Person else Icons.Outlined.PersonOutline,
                onClick = { onSelect(MainTab.PROFILE) },
                testTag = "nav_profile",
            )
        }
    }
}

@Composable
private fun NavBarItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    testTag: String,
) {
    val activeColor = MaterialTheme.colorScheme.secondary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .widthIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) activeColor else inactiveColor,
                modifier = Modifier.size(24.dp),
            )
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = (-4).dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(LiveCrimson),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (badgeCount > 9) "9+" else "$badgeCount",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) activeColor else inactiveColor,
            maxLines = 1,
        )
    }
}

/**
 * Real on-device CameraX preview for broadcasters (falls back gracefully when
 * camera permission is denied or hardware camera is unavailable).
 */
@Composable
fun CameraXLivePreview(
    frontCamera: Boolean,
    cameraEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    if (!cameraEnabled) {
        Box(
            modifier = modifier.background(Brush.verticalGradient(listOf(DeepNavy, VoidObsidian))),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.VideocamOff, contentDescription = "Kamera kapalı", tint = NeonCyan, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(8.dp))
                Text("Kamera Kapalı", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        }
        return
    }

    LaunchedEffect(frontCamera) {
        try {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val selector = if (frontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview)
                } catch (_: Exception) {
                    // Gracefully degrade on emulators/devices without camera
                }
            }, ContextCompat.getMainExecutor(context))
        } catch (_: Exception) {
            // Gracefully degrade
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}
