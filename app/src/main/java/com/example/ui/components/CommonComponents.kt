package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.StationUtils
import com.example.domain.WirOutcome
import com.example.domain.WirStatus
import com.example.ui.AuthUiState
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusApprovedBg
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusPartialBg
import com.example.ui.theme.StatusPending
import com.example.ui.theme.StatusPendingBg
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusRejectedBg
import kotlinx.coroutines.delay

@Composable
fun SplashOverlayScreen(
    durationSec: Float,
    language: AppLanguage,
    onFinished: () -> Unit,
) {
    val scale = remember { Animatable(0.84f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(durationSec) {
        scale.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        alpha.animateTo(1f, animationSpec = tween(450))
        val remainingMs = ((durationSec.coerceIn(0.5f, 5.0f) * 1000f) - 550f).toLong().coerceAtLeast(250L)
        delay(remainingMs)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0B1220),
                        Color(0xFF0F2920),
                        Color(0xFF0B1220),
                    ),
                ),
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .scale(scale.value)
                    .clip(RoundedCornerShape(28.dp))
                    .border(2.dp, Color(0xFFD4A037), RoundedCornerShape(28.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_icon_foreground_1796559958985),
                    contentDescription = AppCredits.CLIENT_NAME_AR,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = if (language == AppLanguage.AR) "الريف المصرى" else "Al-Rif Al-Masry",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (language == AppLanguage.AR) {
                    "منظومة متابعة التنفيذ وفحص الجودة الميدانية (WIR & GIS)"
                } else {
                    "Field QC, Inspection (WIR) & GIS Progress Platform"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCBD5E1),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF142236)),
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(alpha.value),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = AppCredits.CLIENT_NAME_AR,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF4ADEA8),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = AppCredits.CONSULTANT_NAME_AR,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "إنشاء: ${AppCredits.CREATOR_AR} (${AppCredits.CREATOR_PHONE})",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFBBF24),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            TextButton(
                onClick = onFinished,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("splash_skip_button"),
            ) {
                Text(
                    text = if (language == AppLanguage.AR) "تخطي ←" else "Skip →",
                    color = Color(0xFFFBBF24),
                )
            }
        }
    }
}

@Composable
fun AuthGateScreen(
    authState: AuthUiState,
    language: AppLanguage,
    onSignInClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner_1796559958547),
                        contentDescription = AppCredits.CLIENT_NAME_AR,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                    )
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Engineering,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (language == AppLanguage.AR) "الريف المصرى — الجودة الميدانية" else "Al-Rif Al-Masry Field QC",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (language == AppLanguage.AR) {
                                "منصة إدارة المحاور الطرقية، طلبات فحص الأعمال (WIR)، اختبارات الدمك، وخرائط التقدم لمشروع غرب غرب المنيا."
                            } else {
                                "West-West Minya road axes, WIR inspection workflows, sand-cone compaction testing, and live GIS progress."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))

                        if (authState is AuthUiState.Error) {
                            Surface(
                                color = StatusRejectedBg,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 12.dp),
                            ) {
                                Text(
                                    text = if (language == AppLanguage.AR) authState.messageAr else authState.messageEn,
                                    color = StatusRejected,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        val isLoading = authState is AuthUiState.Checking || authState is AuthUiState.SigningIn
                        Button(
                            onClick = onSignInClick,
                            enabled = !isLoading,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("google_signin_button"),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(if (language == AppLanguage.AR) "جاري التحقق..." else "Signing in...")
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (language == AppLanguage.AR) {
                                        "تسجيل الدخول بحساب جوجل"
                                    } else {
                                        "Sign in with Google"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (language == AppLanguage.AR) {
                                    "تعمل المنظومة بدون إنترنت وتتم المزامنة تلقائياً عند الاتصال"
                                } else {
                                    "Offline-first workspace with automatic cloud sync"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            CreditFooterCard(language = language)
        }
    }
}

@Composable
fun CreditFooterCard(language: AppLanguage) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("credit_footer_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (language == AppLanguage.AR) {
                    "${AppCredits.CLIENT_NAME_AR}  •  ${AppCredits.CONSULTANT_NAME_AR}"
                } else {
                    "${AppCredits.CLIENT_NAME_EN}  •  ${AppCredits.CONSULTANT_NAME_EN}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (language == AppLanguage.AR) {
                    "إنشاء: ${AppCredits.CREATOR_AR} (${StationUtils.bidiIsolate(AppCredits.CREATOR_PHONE)})"
                } else {
                    "Created by: ${AppCredits.CREATOR_EN} (${AppCredits.CREATOR_PHONE})"
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun WirOutcomeBadge(outcome: WirOutcome, status: WirStatus, language: AppLanguage) {
    val (bg, fg, label) = when {
        status == WirStatus.WITHDRAWN -> Triple(Color(0xFFE2E8F0), Color(0xFF475569), if (language == AppLanguage.AR) "مسحوب" else "Withdrawn")
        outcome == WirOutcome.APPROVED -> Triple(StatusApprovedBg, StatusApproved, if (language == AppLanguage.AR) outcome.arName else outcome.enName)
        outcome == WirOutcome.PARTIALLY_APPROVED -> Triple(StatusPartialBg, StatusPartial, if (language == AppLanguage.AR) outcome.arName else outcome.enName)
        outcome == WirOutcome.NOT_APPROVED -> Triple(StatusRejectedBg, StatusRejected, if (language == AppLanguage.AR) outcome.arName else outcome.enName)
        else -> Triple(StatusPendingBg, StatusPending, if (language == AppLanguage.AR) status.arName else status.enName)
    }
    Surface(
        color = bg,
        shape = CircleShape,
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun LayerProgressRow(
    label: String,
    percent: Double,
    detail: String,
    barColor: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "$detail  (${StationUtils.bidiIsolate(String.format("%.1f%%", percent))})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (percent.toFloat() / 100f).coerceIn(0f, 1f) },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape),
        )
    }
}
