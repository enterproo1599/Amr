package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.LocalAlRifVisualConfig
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightPrimary
import kotlinx.coroutines.delay

/**
 * Clean, minimal, high-craft Splash Screen:
 * Shows ONLY:
 * 1) Brand Mark ("الريف المصرى")
 * 2) Office credit ("مكتب د/ حسن مهدي")
 * 3) Creator signature ("إنشاء م/ عمرو حسين عيسى") in Aref Ruqaa calligraphy (gold)
 */
@Composable
fun SplashOverlayScreen(
    durationSec: Float,
    language: AppLanguage,
    onFinished: () -> Unit,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    val scale = remember { Animatable(if (visualConfig.reduceMotion) 1f else 0.9f) }
    val alpha = remember { Animatable(if (visualConfig.reduceMotion) 1f else 0f) }

    LaunchedEffect(durationSec, visualConfig.reduceMotion) {
        if (!visualConfig.reduceMotion) {
            scale.animateTo(1f, animationSpec = tween(480, easing = FastOutSlowInEasing))
            alpha.animateTo(1f, animationSpec = tween(420))
        }
        val waitMs = if (visualConfig.reduceMotion) 400L else ((durationSec.coerceIn(0.6f, 3.0f) * 1000f) - 480f).toLong().coerceAtLeast(300L)
        delay(waitMs)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBackground)
            .clickable(onClick = onFinished)
            .padding(24.dp)
            .testTag("splash_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(108.dp)
                    .scale(scale.value)
                    .clip(RoundedCornerShape(26.dp))
                    .border(2.dp, NightPrimary, RoundedCornerShape(26.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_icon_foreground_1796559958985),
                    contentDescription = AppCredits.CLIENT_NAME_AR,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = if (language == AppLanguage.AR) "الريف المصرى" else "Al-Rif Al-Masry",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "مكتب د/ حسن مهدي",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFD7E2F2),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(alpha.value),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "إنشاء ${AppCredits.CREATOR_AR}",
                fontFamily = ArefRuqaaFontFamily,
                fontSize = 24.sp,
                lineHeight = 36.sp,
                color = NightPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(alpha.value).testTag("splash_creator_calligraphy"),
            )
            Spacer(Modifier.height(26.dp))
            TextButton(
                onClick = onFinished,
                modifier = Modifier.heightIn(min = 48.dp).testTag("splash_skip_button"),
            ) {
                Text(if (language == AppLanguage.AR) "تخطي ←" else "Skip →", color = NightPrimary)
            }
        }
    }
}
