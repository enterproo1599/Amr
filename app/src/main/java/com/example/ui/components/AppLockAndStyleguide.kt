package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.SettingsRepository
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.ui.theme.ArefRuqaaFontFamily
import com.example.ui.theme.DayBackground
import com.example.ui.theme.DayOnSurface
import com.example.ui.theme.DayPrimary
import com.example.ui.theme.DaySecondary
import com.example.ui.theme.LocalAlRifVisualConfig
import com.example.ui.theme.NightBackground
import com.example.ui.theme.NightOnSurface
import com.example.ui.theme.NightPrimary
import com.example.ui.theme.NightSecondary
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.SunBackground
import com.example.ui.theme.SunOnSurface
import com.example.ui.theme.SunPrimary

/**
 * Post-login optional User-Defined PIN App Lock.
 * SECURITY: Zero hardcoded default PINs; validated strictly against salted SHA-256 hash.
 */
@Composable
fun PinLockOverlayScreen(
    expectedHash: String,
    salt: String,
    language: AppLanguage,
    onUnlocked: () -> Unit,
    onFallbackReauthenticate: () -> Unit,
) {
    val isAr = language == AppLanguage.AR
    var entered by remember { mutableStateOf("") }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun submitPin(candidate: String) {
        if (SettingsRepository.verifyPin(candidate, salt, expectedHash)) {
            errorMsg = null
            onUnlocked()
        } else {
            failedAttempts++
            entered = ""
            errorMsg = if (isAr) "الرمز غير صحيح (محاولة $failedAttempts)" else "Incorrect PIN (Attempt $failedAttempts)"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
            ) {
                Icon(
                    Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(16.dp).size(36.dp),
                )
            }
            Text(
                text = if (isAr) "أدخل رمز القفل الشخصي" else "Enter App PIN",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            // PIN Dots (LTR isolated)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(4) { idx ->
                    Surface(
                        shape = CircleShape,
                        color = if (idx < entered.length) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(18.dp),
                        content = {},
                    )
                }
            }
            if (errorMsg != null) {
                Text(errorMsg!!, color = StatusRejected, style = MaterialTheme.typography.labelLarge)
            }

            // Large Accessible Numeric Keypad (>= 56dp targets)
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "DEL"),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (row in rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (key in row) {
                            OutlinedButton(
                                onClick = {
                                    when (key) {
                                        "C" -> {
                                            entered = ""
                                            errorMsg = null
                                        }
                                        "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                        else -> {
                                            if (entered.length < 4) {
                                                val next = entered + key
                                                entered = next
                                                if (next.length == 4) submitPin(next)
                                            }
                                        }
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.size(72.dp).testTag("pin_key_$key"),
                            ) {
                                if (key == "DEL") {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace")
                                } else {
                                    Text(key, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            TextButton(
                onClick = onFallbackReauthenticate,
                modifier = Modifier.heightIn(min = 48.dp).testTag("pin_forgot_reauth_btn"),
            ) {
                Text(if (isAr) "نسيت الرمز؟ تسجيل الدخول بحساب جوجل" else "Forgot PIN? Re-authenticate with Google")
            }
        }
    }
}

@Composable
fun StyleguideDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
) {
    val isAr = language == AppLanguage.AR
    val visualConfig = LocalAlRifVisualConfig.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "دليل الهوية البصرية (Styleguide)" else "Desert Road at Dawn Styleguide")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (isAr) "1. الأوضاع اللونية الثلاثة:" else "1. Three Color Themes:",
                    fontWeight = FontWeight.Bold,
                )
                SwatchPreviewRow("ليلي (Night)", NightBackground, NightPrimary, NightSecondary, NightOnSurface)
                SwatchPreviewRow("نهاري (Warm Paper)", DayBackground, DayPrimary, DaySecondary, DayOnSurface)
                SwatchPreviewRow("شمس (High Contrast >=7:1)", SunBackground, SunPrimary, SunOnSurface, SunOnSurface)

                Text(
                    text = if (isAr) "2. الخطوط والتوقيع:" else "2. Typography & Calligraphy:",
                    fontWeight = FontWeight.Bold,
                )
                Text("• Cairo + IBM Plex Sans Arabic (tabular-nums)", style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "إنشاء ${AppCredits.CREATOR_AR}",
                    fontFamily = ArefRuqaaFontFamily,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.primary,
                )

                Text(
                    text = if (isAr) "3. حالات الاعتماد والحدود (${visualConfig.cardBorderWidth}):" else "3. Semantic States:",
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = StatusApproved, shape = MaterialTheme.shapes.small) {
                        Text("معتمد", color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    Surface(color = StatusPartial, shape = MaterialTheme.shapes.small) {
                        Text("جزئي", color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    Surface(color = StatusRejected, shape = MaterialTheme.shapes.small) {
                        Text("مرفوض", color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        },
    )
}

@Composable
private fun SwatchPreviewRow(
    title: String,
    bg: Color,
    primary: Color,
    secondary: Color,
    fg: Color,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.5.dp, fg),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(color = primary, shape = CircleShape, modifier = Modifier.size(18.dp), content = {})
                Surface(color = secondary, shape = CircleShape, modifier = Modifier.size(18.dp), content = {})
            }
        }
    }
}
