package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.StationUtils
import com.example.ui.AuthUiState
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.FormOrange
import com.example.ui.theme.LocalAlRifVisualConfig
import com.example.ui.theme.SubbaseG2Green

@Composable
fun AuthGateScreen(
    authState: AuthUiState,
    language: AppLanguage,
    themeMode: AppThemeMode = AppThemeMode.NIGHT,
    appTitleOverride: String = "",
    customLogoUri: String = "",
    onSignInClick: () -> Unit,
    onGuestEntryClick: () -> Unit = {},
    onToggleLanguage: (AppLanguage) -> Unit = {},
    onCycleTheme: (AppThemeMode) -> Unit = {},
) {
    val isAr = language == AppLanguage.AR
    val visualConfig = LocalAlRifVisualConfig.current
    var showForgotDialog by remember { mutableStateOf(false) }
    var showRequestAccountDialog by remember { mutableStateOf(false) }

    val displayAppTitle = appTitleOverride.ifBlank {
        if (isAr) "الريف المصرى" else "Al-Rif Al-Masry"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        val isWideTablet = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = true,
                        onClick = {
                            onToggleLanguage(if (isAr) AppLanguage.EN else AppLanguage.AR)
                        },
                        leadingIcon = { Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isAr) "EN" else "ع") },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("login_lang_toggle"),
                    )
                    FilterChip(
                        selected = true,
                        onClick = {
                            val next = when (themeMode) {
                                AppThemeMode.DAY -> AppThemeMode.NIGHT
                                AppThemeMode.NIGHT -> AppThemeMode.SUNLIGHT
                                AppThemeMode.SUNLIGHT -> AppThemeMode.DAY
                            }
                            onCycleTheme(next)
                        },
                        leadingIcon = { Icon(Icons.Filled.Brightness6, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isAr) themeMode.arName else themeMode.enName) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("login_theme_toggle"),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (isWideTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LoginBrandShowcaseCard(
                        displayAppTitle = displayAppTitle,
                        customLogoUri = customLogoUri,
                        isAr = isAr,
                        modifier = Modifier.weight(1f),
                    )
                    LoginFormCard(
                        authState = authState,
                        isAr = isAr,
                        onSignInClick = onSignInClick,
                        onGuestEntryClick = onGuestEntryClick,
                        onForgotClick = { showForgotDialog = true },
                        onRequestAccountClick = { showRequestAccountDialog = true },
                        modifier = Modifier.widthIn(max = 420.dp).weight(1f),
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LoginBrandShowcaseCard(
                        displayAppTitle = displayAppTitle,
                        customLogoUri = customLogoUri,
                        isAr = isAr,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    LoginFormCard(
                        authState = authState,
                        isAr = isAr,
                        onSignInClick = onSignInClick,
                        onGuestEntryClick = onGuestEntryClick,
                        onForgotClick = { showForgotDialog = true },
                        onRequestAccountClick = { showRequestAccountDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp)) {
                CreditFooterCard(language = language)
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(if (isAr) "استعادة الوصول لحساب جوجل" else "Account & Access Recovery") },
            text = {
                Text(
                    if (isAr) {
                        "يعتمد الدخول الرسمي على أي حساب Gmail / Google مفعّل على هاتفك. في حال تغيير البريد أو تعليق الصلاحية، تواصل مع مدير النظام (${AppCredits.CREATOR_AR}: ${StationUtils.bidiIsolate(AppCredits.CREATOR_PHONE)})."
                    } else {
                        "Official sign-in uses any verified Google/Gmail account on your device. If you changed accounts or need reactivation, contact Super Admin (${AppCredits.CREATOR_EN}: ${AppCredits.CREATOR_PHONE})."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text(if (isAr) "حسناً" else "OK") }
            },
        )
    }

    if (showRequestAccountDialog) {
        AlertDialog(
            onDismissRequest = { showRequestAccountDialog = false },
            title = { Text(if (isAr) "تفعيل حساب مهندس / شركة جديد" else "Register Engineer / Contractor Account") },
            text = {
                Text(
                    if (isAr) {
                        "اضغط «تسجيل الدخول بحساب جوجل» واختر بريدك العادي في Gmail؛ سيتم تسجيلك فوراً وتتمكن من عرض المشروع بينما يفعّل مدير النظام (${AppCredits.CREATOR_AR}) دورك وشركتك. يمكنك أيضاً الدخول فوراً بوضع الضيف."
                    } else {
                        "Tap 'Sign in with Google' with any Gmail account. You will enter immediately while Admin (${AppCredits.CREATOR_EN}) assigns your engineering role and company. You can also browse right away in Guest mode."
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRequestAccountDialog = false
                        onSignInClick()
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(if (isAr) "متابعة بحساب جوجل" else "Continue with Google")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRequestAccountDialog = false }) { Text(if (isAr) "إلغاء" else "Cancel") }
            },
        )
    }
}

@Composable
private fun LoginBrandShowcaseCard(
    displayAppTitle: String,
    customLogoUri: String,
    isAr: Boolean,
    modifier: Modifier = Modifier,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    val gradientColors = if (visualConfig.isSunlight) {
        listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
    } else {
        listOf(Color(0xFF131D33), Color(0xFF0E172A))
    }
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = visualConfig.cardBorder(),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AlRifLogoMark(customLogoUri = customLogoUri, size = 68.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = displayAppTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (visualConfig.isSunlight) MaterialTheme.colorScheme.onSurface else Color(0xFFF8FAFC),
                        )
                        Text(
                            text = if (isAr) AppCredits.CONSULTANT_NAME_AR else AppCredits.CONSULTANT_NAME_EN,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (visualConfig.isSunlight) MaterialTheme.colorScheme.primary else CreatorGold,
                        )
                    }
                }
                Text(
                    text = if (isAr) {
                        "منظومة متابعة تنفيذ مدقات غرب غرب المنيا، طلبات فحص الأعمال (WIR)، اختبارات الدمك الحقلية، والخرائط الهندسية."
                    } else {
                        "Field QC platform for West-West Minya road corridors, WIR approvals, compaction testing, and GIS progress."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (visualConfig.isSunlight) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFFCBD5E1),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(text = if (isAr) "فرمة" else "Forma", color = FormOrange)
                    StatusPill(text = if (isAr) "زلطية 1" else "G1", color = CreatorGold)
                    StatusPill(text = if (isAr) "زلطية 2" else "G2", color = SubbaseG2Green)
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    val visualConfig = LocalAlRifVisualConfig.current
    Surface(
        color = if (visualConfig.isSunlight) MaterialTheme.colorScheme.surface else Color(0xFF19253F),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (visualConfig.isSunlight) MaterialTheme.colorScheme.onSurface else color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun LoginFormCard(
    authState: AuthUiState,
    isAr: Boolean,
    onSignInClick: () -> Unit,
    onGuestEntryClick: () -> Unit,
    onForgotClick: () -> Unit,
    onRequestAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = visualConfig.cardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = if (visualConfig.isSunlight) 0.dp else 3.dp),
        modifier = modifier.testTag("login_form_card"),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Engineering, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (isAr) "الدخول للمنظومة" else "Platform Sign In",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Text(
                text = if (isAr) {
                    "سجّل الدخول مباشرة باستخدام أي حساب Gmail أو جوجل مفعّل على جهازك، أو تصفح كضيف فوراً بدون إنترنت."
                } else {
                    "Sign in directly with any Gmail / Google account on your device, or browse offline immediately as Guest."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (authState is AuthUiState.Error) {
                Surface(
                    color = semantic.rejectedBg,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, semantic.rejectedFg),
                    modifier = Modifier.fillMaxWidth().testTag("login_error_banner"),
                ) {
                    Text(
                        text = if (isAr) authState.messageAr else authState.messageEn,
                        color = semantic.rejectedFg,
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
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("google_signin_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(if (isAr) "جاري التحقق..." else "Signing in...")
                } else {
                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAr) "تسجيل الدخول بحساب جوجل (Gmail)" else "Sign in with Google (Gmail)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            OutlinedButton(
                onClick = onGuestEntryClick,
                border = BorderStroke(if (visualConfig.isSunlight) 2.dp else 1.5.dp, MaterialTheme.colorScheme.secondary),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("guest_entry_button"),
            ) {
                Icon(Icons.Filled.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isAr) "دخول كضيف (عرض فقط)" else "Enter as Guest (Read-Only)",
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onForgotClick,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("login_forgot_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "مشكلة في الدخول؟" else "Help signing in?")
                }
                TextButton(
                    onClick = onRequestAccountClick,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("login_request_account_btn"),
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "تفعيل حساب جديد" else "Activate account")
                }
            }
        }
    }
}
