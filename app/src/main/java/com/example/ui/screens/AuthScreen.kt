package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.EchoBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.Neon3DButton
import com.example.ui.theme.*

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(500L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope,
        )
    }

    val pulse = rememberInfiniteTransition(label = "logo_pulse").animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    ).value

    EchoBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            val previewHero = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_echolive) else null
            AsyncImage(
                model = R.drawable.img_hero_echolive,
                contentDescription = "ECHOLİVE sahne arka planı",
                placeholder = previewHero,
                error = previewHero,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x3305060D),
                                Color(0xAA05060D),
                                VoidObsidian,
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(24.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .scale(pulse)
                            .size(104.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .border(
                                2.dp,
                                Brush.linearGradient(listOf(NeonCyan, ElectricViolet, NeonMagenta)),
                                RoundedCornerShape(28.dp)
                            )
                    ) {
                        val previewIcon = if (LocalInspectionMode.current) painterResource(R.drawable.echolive_icon_fg) else null
                        AsyncImage(
                            model = R.drawable.echolive_icon_fg,
                            contentDescription = "ECHOLİVE simgesi",
                            placeholder = previewIcon,
                            error = previewIcon,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "ECHOLİVE",
                        style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                        color = Color.White,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Gerçek Zamanlı Canlı Yayın, PK Arena & Sosyal Evren",
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkMuted,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(Modifier.height(28.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    GlassCard(borderColor = VipGold.copy(alpha = 0.45f), elevated = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(VipGold.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = VipGold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "İlk Kayıt Olan Kullanıcı = KURUCU",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VipGold,
                                )
                                Text(
                                    "Demo yok. İlk Google hesabı değişmez Kurucu olur ve Admin Jeton Panelinden herkese jeton atabilir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AuthFeatureChip(Icons.Filled.Videocam, "1+8 Canlı", Modifier.weight(1f))
                        AuthFeatureChip(Icons.Filled.Forum, "Anlık DM", Modifier.weight(1f))
                        AuthFeatureChip(Icons.Filled.EmojiEvents, "PK Arena", Modifier.weight(1f))
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LiveCrimson.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    Neon3DButton(
                        text = "Google ile Giriş Yap",
                        icon = Icons.Filled.Login,
                        loading = isLoading,
                        gradient = listOf(ElectricViolet, NeonMagenta, NeonCyan),
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                },
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "google_sign_in_button",
                    )

                    Text(
                        text = "Tüm profiller, sohbetler, arkadaşlıklar, rozetler ve jeton hareketleri gerçek Cloud Firestore ile korunur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSubtle,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = GlassCard,
        border = BorderStroke(1.dp, GlassBorder),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
        }
    }
}
