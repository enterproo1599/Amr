package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.StationUtils
import com.example.ui.AuthUiState
import com.example.ui.theme.LocalAlRifVisualConfig
import com.example.ui.theme.NightPrimary
import com.example.ui.theme.StatusRejected
import com.example.ui.theme.StatusRejectedBg

@Composable
fun AuthGateScreen(
    authState: AuthUiState,
    language: AppLanguage,
    themeMode: AppThemeMode = AppThemeMode.DAY,
    appTitleOverride: String = "",
    onSignInClick: () -> Unit,
    onGuestEntryClick: () -> Unit = {},
    onToggleLanguage: (AppLanguage) -> Unit = {},
    onCycleTheme: (AppThemeMode) -> Unit = {},
) {
    val isAr = language == AppLanguage.AR
    val visualConfig = LocalAlRifVisualConfig.current
    var emailOrId by remember { mutableStateOf("") }
    var refPasscode by remember { mutableStateOf("") }
    var showRefPasscode by remember { mutableStateOf(false) }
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
            // Top Corner Quick Theme & Language Toggles (before login)
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

            Spacer(Modifier.height(12.dp))

            if (isWideTablet) {
                // Tablet / Landscape (>= 600dp): 2-column RTL split (Identity Showcase on Right, Login Card on Left)
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LoginBrandShowcaseCard(
                        displayAppTitle = displayAppTitle,
                        isAr = isAr,
                        modifier = Modifier.weight(1f),
                    )
                    LoginFormCard(
                        authState = authState,
                        isAr = isAr,
                        emailOrId = emailOrId,
                        onEmailChange = { emailOrId = it },
                        refPasscode = refPasscode,
                        onRefPasscodeChange = { refPasscode = it },
                        showRefPasscode = showRefPasscode,
                        onTogglePasscodeVisibility = { showRefPasscode = !showRefPasscode },
                        onSignInClick = onSignInClick,
                        onGuestEntryClick = onGuestEntryClick,
                        onForgotClick = { showForgotDialog = true },
                        onRequestAccountClick = { showRequestAccountDialog = true },
                        modifier = Modifier.widthIn(max = 420.dp).weight(1f),
                    )
                }
            } else {
                // Phone Portrait: Clean 1-column centered layout
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (!visualConfig.isSunlight) {
                        Card(
                            shape = MaterialTheme.shapes.extraLarge,
                            border = visualConfig.cardBorder(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth().height(136.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_hero_banner_1796559958547),
                                    contentDescription = AppCredits.CLIENT_NAME_AR,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0x440B1220), Color(0xCC0B1220)),
                                            ),
                                        )
                                        .padding(16.dp),
                                ) {
                                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                        Text(
                                            text = displayAppTitle,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                        )
                                        Text(
                                            text = if (isAr) AppCredits.CONSULTANT_NAME_AR else AppCredits.CONSULTANT_NAME_EN,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NightPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    LoginFormCard(
                        authState = authState,
                        isAr = isAr,
                        emailOrId = emailOrId,
                        onEmailChange = { emailOrId = it },
                        refPasscode = refPasscode,
                        onRefPasscodeChange = { refPasscode = it },
                        showRefPasscode = showRefPasscode,
                        onTogglePasscodeVisibility = { showRefPasscode = !showRefPasscode },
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
            title = { Text(if (isAr) "نسيت كلمة المرور / استعادة الوصول" else "Account & Access Recovery") },
            text = {
                Text(
                    if (isAr) {
                        "يعتمد الدخول الرسمي على حساب جوجل المرتبط بهاتفك عبر خدمات الهوية الآمنة. في حال تغيير البريد أو تعليق الحساب، تواصل مع مدير النظام (${AppCredits.CREATOR_AR}: ${StationUtils.bidiIsolate(AppCredits.CREATOR_PHONE)})."
                    } else {
                        "Official sign-in uses your verified Google Identity account. If you changed accounts or need reactivation, contact Super Admin (${AppCredits.CREATOR_EN}: ${AppCredits.CREATOR_PHONE})."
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
            title = { Text(if (isAr) "طلب حساب مهندس / شركة جديد" else "Request Engineer / Contractor Account") },
            text = {
                Text(
                    if (isAr) {
                        "اضغط «تسجيل الدخول بحساب جوجل» لاختيار حسابك؛ سيتم تسجيل ملفك تلقائياً بحالة «قيد التفعيل» حتى يفعّل مدير النظام (${AppCredits.CREATOR_AR}) صلاحيتك وشركتك. يمكنك الآن أيضاً التصفح فوراً بوضع الضيف."
                    } else {
                        "Tap 'Sign in with Google' with your account. Your profile starts Pending until Admin (${AppCredits.CREATOR_EN}) assigns your role and company. You can also browse immediately in Guest mode."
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
    isAr: Boolean,
    modifier: Modifier = Modifier,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = visualConfig.cardBorder(),
        modifier = modifier,
    ) {
        Column {
            if (!visualConfig.isSunlight) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_banner_1796559958547),
                    contentDescription = AppCredits.CLIENT_NAME_AR,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                )
            }
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(displayAppTitle, style = MaterialTheme.typography.displaySmall)
                Text(
                    text = if (isAr) AppCredits.CONSULTANT_NAME_AR else AppCredits.CONSULTANT_NAME_EN,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (isAr) {
                        "منظومة متابعة التنفيذ، طلبات فحص الأعمال (WIR)، اختبارات الدمك الحقلية، والخرائط الهندسية لمحاور مشروع غرب غرب المنيا."
                    } else {
                        "Field QC platform for West-West Minya road axes, WIR approvals, sand-cone testing, and GIS progress."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LoginFormCard(
    authState: AuthUiState,
    isAr: Boolean,
    emailOrId: String,
    onEmailChange: (String) -> Unit,
    refPasscode: String,
    onRefPasscodeChange: (String) -> Unit,
    showRefPasscode: Boolean,
    onTogglePasscodeVisibility: () -> Unit,
    onSignInClick: () -> Unit,
    onGuestEntryClick: () -> Unit,
    onForgotClick: () -> Unit,
    onRequestAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visualConfig = LocalAlRifVisualConfig.current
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
                    text = if (isAr) "تسجيل الدخول للمنظومة" else "Platform Sign In",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (authState is AuthUiState.Error) {
                Surface(
                    color = StatusRejectedBg,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, StatusRejected),
                    modifier = Modifier.fillMaxWidth().testTag("login_error_banner"),
                ) {
                    Text(
                        text = if (isAr) authState.messageAr else authState.messageEn,
                        color = StatusRejected,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = emailOrId,
                    onValueChange = onEmailChange,
                    label = { Text(if (isAr) "البريد الهندسي أو رقم التعريف (اختياري)" else "Work Email / ID (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
                )
                OutlinedTextField(
                    value = refPasscode,
                    onValueChange = onRefPasscodeChange,
                    label = { Text(if (isAr) "رمز مرجعي (أو الدخول المباشر بجوجل)" else "Reference Code (Google Sign-In below)") },
                    singleLine = true,
                    visualTransformation = if (showRefPasscode) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = onTogglePasscodeVisibility, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = if (showRefPasscode) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (isAr) "إظهار/إخفاء" else "Toggle visibility",
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
                )
            }

            val isLoading = authState is AuthUiState.Checking || authState is AuthUiState.SigningIn
            Button(
                onClick = onSignInClick,
                enabled = !isLoading,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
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
                        text = if (isAr) "تسجيل الدخول بحساب جوجل" else "Sign in with Google",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            // Instant <1s Offline Guest Access CTA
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
                    Text(if (isAr) "نسيت كلمة المرور؟" else "Forgot access?")
                }
                TextButton(
                    onClick = onRequestAccountClick,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("login_request_account_btn"),
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "طلب حساب جديد" else "Request account")
                }
            }
        }
    }
}
