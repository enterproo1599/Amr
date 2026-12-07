package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.FormOrange
import com.example.ui.theme.LocalAlRifVisualConfig
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightPrimary
import com.example.ui.theme.SubbaseG2Green
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Animated Multi-Stage Branded Intro (~2.8s default, configurable in Settings):
 * 1) Radial aura + Al-Rif Al-Masry custom vector/uploaded medallion emblem
 * 2) Animated 3-layer road stripe reveal (Form Orange, G1 Gold, G2 Green)
 * 3) "الريف المصرى" + "مكتب د/ حسن مهدي"
 * 4) "إنشاء م/ عمرو حسين عيسى" in golden Aref Ruqaa calligraphy
 */
@Composable
fun SplashOverlayScreen(
    durationSec: Float,
    language: AppLanguage,
    customLogoUri: String = "",
    appTitleOverride: String = "",
    onFinished: () -> Unit,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    val logoScale = remember { Animatable(if (visualConfig.reduceMotion) 1f else 0.55f) }
    val glowAlpha = remember { Animatable(if (visualConfig.reduceMotion) 0.9f else 0f) }
    val stripeProgress = remember { Animatable(if (visualConfig.reduceMotion) 1f else 0f) }
    val titleAlpha = remember { Animatable(if (visualConfig.reduceMotion) 1f else 0f) }
    val officeSlideY = remember { Animatable(if (visualConfig.reduceMotion) 0f else 28f) }
    val creatorAlpha = remember { Animatable(if (visualConfig.reduceMotion) 1f else 0f) }

    LaunchedEffect(durationSec, visualConfig.reduceMotion) {
        if (visualConfig.reduceMotion) {
            delay(450L)
            onFinished()
            return@LaunchedEffect
        }
        val totalMs = (durationSec.coerceIn(0.8f, 6.0f) * 1000f).toLong()
        launch {
            logoScale.animateTo(
                1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow),
            )
        }
        launch {
            glowAlpha.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        }
        delay(220L)
        launch {
            titleAlpha.animateTo(1f, animationSpec = tween(520))
            officeSlideY.animateTo(0f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            stripeProgress.animateTo(1f, animationSpec = tween(850, easing = FastOutSlowInEasing))
        }
        delay(420L)
        launch {
            creatorAlpha.animateTo(1f, animationSpec = tween(600))
        }
        val remaining = (totalMs - 640L).coerceAtLeast(500L)
        delay(remaining)
        onFinished()
    }

    val titleText = appTitleOverride.ifBlank {
        if (language == AppLanguage.AR) "الريف المصرى" else "Al-Rif Al-Masry"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060B16),
                        NightBackground,
                        Color(0xFF0E1A33),
                    ),
                ),
            )
            .clickable(onClick = onFinished)
            .padding(24.dp)
            .testTag("splash_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // Animated ambient radial highlight behind emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.45f * (0.75f + 0.25f * glowAlpha.value)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NightPrimary.copy(alpha = 0.24f * glowAlpha.value),
                        SubbaseG2Green.copy(alpha = 0.10f * glowAlpha.value),
                        Color.Transparent,
                    ),
                    center = Offset(size.width / 2f, size.height * 0.38f),
                    radius = r,
                ),
                radius = r,
                center = Offset(size.width / 2f, size.height * 0.38f),
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        ) {
            Box(modifier = Modifier.scale(logoScale.value)) {
                AlRifLogoMark(customLogoUri = customLogoUri, size = 120.dp)
            }

            Spacer(Modifier.height(22.dp))

            Text(
                text = titleText,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF8FAFC),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(titleAlpha.value),
            )

            Spacer(Modifier.height(10.dp))

            // 3-layer animated highway progress bar (Form, Subbase 1, Subbase 2)
            Canvas(
                modifier = Modifier
                    .width(210.dp)
                    .height(6.dp),
            ) {
                val p = stripeProgress.value.coerceIn(0f, 1f)
                val w = size.width * p
                val third = w / 3f
                if (w > 2f) {
                    drawLine(FormOrange, Offset(0f, 3f), Offset(third, 3f), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(CreatorGold, Offset(third, 3f), Offset(third * 2f, 3f), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(SubbaseG2Green, Offset(third * 2f, 3f), Offset(w, 3f), strokeWidth = 5f, cap = StrokeCap.Round)
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "مكتب د/ حسن مهدي",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFCBD5E1),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .offset { IntOffset(0, officeSlideY.value.roundToInt()) },
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "إنشاء ${AppCredits.CREATOR_AR}",
                fontFamily = ArefRuqaaFontFamily,
                fontSize = 26.sp,
                lineHeight = 38.sp,
                color = CreatorGold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .alpha(creatorAlpha.value)
                    .testTag("splash_creator_calligraphy"),
            )

            Spacer(Modifier.height(28.dp))

            TextButton(
                onClick = onFinished,
                modifier = Modifier.heightIn(min = 48.dp).testTag("splash_skip_button"),
            ) {
                Text(
                    text = if (language == AppLanguage.AR) "تخطي ←" else "Skip →",
                    color = NightPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
