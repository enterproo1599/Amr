package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppPreferences
import com.example.data.remote.FsUserProfile
import com.example.domain.AccessCodeEntry
import com.example.domain.Affiliation
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.DigitDisplayMode
import com.example.domain.UserRole
import com.example.domain.UxMode
import com.example.ui.components.AlRifLogoMark
import com.example.ui.components.CreditFooterCard
import com.example.ui.components.StyleguideDialog
import com.example.ui.theme.LocalAlRifVisualConfig
import java.io.File
import java.io.FileOutputStream

@Composable
fun SettingsAndAdminTab(
    preferences: AppPreferences,
    userProfile: FsUserProfile?,
    userRole: UserRole,
    accessCodes: List<AccessCodeEntry> = emptyList(),
    isAr: Boolean,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetUxMode: (UxMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDigits: (DigitDisplayMode) -> Unit,
    onSetSplash: (Boolean, Float) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetUserPin: (String) -> Unit,
    onClearUserPin: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onSetAppTitleOverride: (String) -> Unit,
    onSetCustomLogoUri: (String) -> Unit = {},
    onSetTelegramGroupUrl: (String) -> Unit = {},
    onSetHiddenTabsCsv: (String) -> Unit = {},
    onSetAiEnabled: (Boolean) -> Unit,
    onSwitchAccessCode: (String) -> Unit = {},
    onAddOrUpdateAccessCode: (AccessCodeEntry) -> Unit = {},
    onToggleAccessCodeActive: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteAccessCode: (String) -> Unit = {},
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val visualConfig = LocalAlRifVisualConfig.current
    var showStyleguide by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showAddCodeDialog by remember { mutableStateOf(false) }
    var titleDraft by remember(preferences.appTitleOverride) { mutableStateOf(preferences.appTitleOverride) }
    var telegramDraft by remember(preferences.telegramGroupUrl) { mutableStateOf(preferences.telegramGroupUrl) }
    var switchCodeDraft by remember { mutableStateOf("") }

    val logoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { pickedUri: Uri? ->
        if (pickedUri == null) return@rememberLauncherForActivityResult
        runCatching {
            val outFile = File(context.filesDir, "custom_brand_logo.jpg")
            context.contentResolver.openInputStream(pickedUri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            onSetCustomLogoUri(Uri.fromFile(outFile).toString())
        }
    }

    LazyColumn(
        modifier = Modifier.testTag("settings_admin_lazy_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isAr) "كود الدخول الحالي وتبديل الصلاحية" else "Active Code & Switch Role",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = if (isAr) {
                            "الحساب النشط: ${userProfile?.displayName ?: "مهندس"} (${userRole.arName}) • الكود: ${userProfile?.email ?: "—"}"
                        } else {
                            "Active: ${userProfile?.displayName ?: "Engineer"} (${userRole.enName}) • Code: ${userProfile?.email ?: "—"}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = switchCodeDraft,
                        onValueChange = { switchCodeDraft = it },
                        label = { Text(if (isAr) "أدخل كود دخول جديد للتبديل" else "Enter another Access Code") },
                        placeholder = { Text("AMR-2026 / CONS-2026 / KH-2026") },
                        leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                        modifier = Modifier.fillMaxWidth().testTag("in_app_switch_code_input"),
                    )
                    Button(
                        onClick = {
                            if (switchCodeDraft.isNotBlank()) {
                                onSwitchAccessCode(switchCodeDraft)
                                switchCodeDraft = ""
                            }
                        },
                        enabled = switchCodeDraft.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("in_app_switch_code_btn"),
                    ) {
                        Text(if (isAr) "تفعيل الكود الآن" else "Switch with Code")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isAr) "المظهر واللغة وإمكانية الوصول" else "Appearance & Accessibility", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppThemeMode.entries.forEach { m ->
                            FilterChip(
                                selected = preferences.themeMode == m,
                                onClick = { onSetTheme(m) },
                                label = { Text(if (isAr) m.arName else m.enName) },
                                modifier = Modifier.testTag("settings_theme_${m.name}"),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = preferences.language == AppLanguage.AR, onClick = { onSetLanguage(AppLanguage.AR) }, label = { Text("العربية (RTL)") })
                        FilterChip(selected = preferences.language == AppLanguage.EN, onClick = { onSetLanguage(AppLanguage.EN) }, label = { Text("English") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DigitDisplayMode.entries.forEach { d ->
                            FilterChip(selected = preferences.digitMode == d, onClick = { onSetDigits(d) }, label = { Text(if (isAr) d.arName else d.enName) })
                        }
                    }
                    Text(if (isAr) "وضع التشغيل:" else "UX Mode:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        UxMode.entries.forEach { u ->
                            FilterChip(selected = preferences.uxMode == u, onClick = { onSetUxMode(u) }, label = { Text(if (isAr) u.arName else u.enName) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "تقليل الحركة (Reduce Motion)" else "Reduce Motion")
                        Switch(checked = preferences.reduceMotion, onCheckedChange = onSetReduceMotion)
                    }
                    Text("${if (isAr) "حجم الخط:" else "Font Scale:"} ${(preferences.fontScale * 100).toInt()}%")
                    Slider(
                        value = preferences.fontScale,
                        onValueChange = onSetFontScale,
                        valueRange = 1.0f..2.0f,
                        modifier = Modifier.testTag("settings_font_scale_slider"),
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "تفعيل شاشة الترحيب" else "Enable Animated Splash")
                        Switch(checked = preferences.splashEnabled, onCheckedChange = { onSetSplash(it, preferences.splashDurationSec) })
                    }
                    if (preferences.splashEnabled) {
                        Text("مدة الترحيب: ${String.format("%.1f", preferences.splashDurationSec)} ث")
                        Slider(value = preferences.splashDurationSec, onValueChange = { onSetSplash(true, it) }, valueRange = 0.5f..5.0f)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "تفعيل المساعد الذكي (اختياري)" else "Enable AI Copilot")
                        Switch(checked = preferences.aiCopilotEnabled, onCheckedChange = onSetAiEnabled)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showPinSetupDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_pin_lock_btn"),
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (preferences.isPinLockEnabled) (if (isAr) "تعديل/إلغاء PIN" else "Manage PIN") else (if (isAr) "قفل PIN" else "Set PIN"))
                        }
                        OutlinedButton(
                            onClick = { showStyleguide = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("settings_styleguide_btn"),
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "دليل الألوان" else "Styleguide")
                        }
                    }

                    OutlinedButton(
                        onClick = onReplayOnboarding,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("settings_replay_onboarding_btn"),
                    ) {
                        Icon(Icons.Filled.School, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "إعادة عرض دليل البدء السريع" else "Replay Quick-Start Guide")
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("الثوابت الهندسية (DEFAULT – verify against project specification)", fontWeight = FontWeight.Bold)
                    Text("• حد الدمك لطبقة الفرمة والأساس المساعد: ${preferences.constants.requiredCompactionSubgradePct}% (DEFAULT)")
                    Text("• سماحية المناسيب: ±${preferences.constants.elevationToleranceMm} مم (DEFAULT)")
                    Text("• سماحية مطابقة طول الـ GIS: ±${preferences.constants.chainageReconciliationTolerancePct}% (DEFAULT)")
                }
            }
        }

        if (userRole == UserRole.SUPER_ADMIN) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(if (isAr) "إدارة النظام وأكواد الدخول (${accessCodes.size})" else "Admin & Access Codes (${accessCodes.size})", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { showAddCodeDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_code_btn"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "كود جديد" else "New Code")
                            }
                        }

                        OutlinedTextField(
                            value = titleDraft,
                            onValueChange = { titleDraft = it },
                            label = { Text(if (isAr) "عنوان الشريط العلوي المخصص (≤ 30 حرف)" else "Custom Header Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { onSetAppTitleOverride(titleDraft) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text(if (isAr) "حفظ العنوان المخصص" else "Save Title")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AlRifLogoMark(customLogoUri = preferences.customLogoUri, size = 48.dp)
                            OutlinedButton(
                                onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_pick_logo_btn"),
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "تغيير الشعار" else "Change Logo")
                            }
                            if (preferences.customLogoUri.isNotBlank()) {
                                TextButton(onClick = { onSetCustomLogoUri("") }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text(if (isAr) "افتراضي" else "Reset")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = telegramDraft,
                            onValueChange = { telegramDraft = it },
                            label = { Text(if (isAr) "رابط مجموعة تليجرام (اختياري)" else "Telegram Group URL") },
                            placeholder = { Text("https://t.me/...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = { onSetTelegramGroupUrl(telegramDraft) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_telegram_save_btn"),
                        ) {
                            Text(if (isAr) "حفظ رابط مجموعة تليجرام" else "Save Telegram URL")
                        }

                        Text(
                            text = if (isAr) "إظهار/إخفاء تبويبات الشريط السفلي:" else "Show / Hide Navigation Tabs:",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        val toggleableTabs = listOf(
                            "map" to (if (isAr) "الخريطة (GIS)" else "Map"),
                            "roads" to (if (isAr) "المحاور والمحطات" else "Roads"),
                            "wir" to (if (isAr) "طلبات الفحص (WIR)" else "WIR"),
                            "lab" to (if (isAr) "الاختبارات والمعمل" else "Lab"),
                        )
                        val hiddenSet = preferences.hiddenTabsSet
                        toggleableTabs.forEach { (routeKey, label) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                                Switch(
                                    checked = !hiddenSet.contains(routeKey),
                                    onCheckedChange = { visible ->
                                        val nextHidden = hiddenSet.toMutableSet()
                                        if (visible) nextHidden.remove(routeKey) else nextHidden.add(routeKey)
                                        onSetHiddenTabsCsv(nextHidden.joinToString(","))
                                    },
                                )
                            }
                        }

                        Text(
                            text = if (isAr) "أكواد الدخول الجاهزة والمخصصة:" else "Registered Access Codes:",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        accessCodes.forEach { entry ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.code} — ${entry.displayName}",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "${entry.role.arName} • ${entry.entityName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(entry.code))
                                                Toast.makeText(context, "تم نسخ الكود ${entry.code}", Toast.LENGTH_SHORT).show()
                                            },
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "نسخ الكود")
                                        }
                                        Switch(
                                            checked = entry.active,
                                            onCheckedChange = { onToggleAccessCodeActive(entry.code, it) },
                                        )
                                        if (!entry.builtIn || entry.role != UserRole.SUPER_ADMIN) {
                                            IconButton(onClick = { onDeleteAccessCode(entry.code) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "حذف الكود")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "تسجيل الخروج" else "Sign Out")
            }
        }

        item {
            CreditFooterCard(language = preferences.language)
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showStyleguide) {
        StyleguideDialog(language = preferences.language, onDismiss = { showStyleguide = false })
    }

    if (showAddCodeDialog) {
        AddAccessCodeDialog(
            isAr = isAr,
            onDismiss = { showAddCodeDialog = false },
            onSave = { newEntry ->
                onAddOrUpdateAccessCode(newEntry)
                showAddCodeDialog = false
            },
        )
    }

    if (showPinSetupDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text(if (isAr) "إعداد رمز القفل الشخصي (PIN)" else "Configure User PIN Lock") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "أدخل رمزاً من 4 أرقام من اختيارك لتأمين التطبيق بعد الدخول." else "Enter a 4-digit PIN of your choice.")
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("PIN (4 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetUserPin(newPin)
                        showPinSetupDialog = false
                    },
                    enabled = newPin.length == 4,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(if (isAr) "تفعيل" else "Enable") }
            },
            dismissButton = {
                Row {
                    if (preferences.isPinLockEnabled) {
                        TextButton(onClick = { onClearUserPin(); showPinSetupDialog = false }) {
                            Text(if (isAr) "إلغاء القفل" else "Disable PIN")
                        }
                    }
                    TextButton(onClick = { showPinSetupDialog = false }) {
                        Text(if (isAr) "إغلاق" else "Cancel")
                    }
                }
            },
        )
    }
}

@Composable
private fun AddAccessCodeDialog(
    isAr: Boolean,
    onDismiss: () -> Unit,
    onSave: (AccessCodeEntry) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.CONTRACTOR) }
    var selectedCompany by remember { mutableStateOf("الخليج") }
    val companies = listOf("الخليج", "الأندلس", "الفرماوي", "فادماك", "الفتح", "سيفن ستار", "العلا", "جمعة بدر")
    val roles = listOf(
        UserRole.CONTRACTOR,
        UserRole.CONSULTANT_ENGINEER,
        UserRole.SURVEY_CONSULTANT,
        UserRole.OWNER_ENGINEER,
        UserRole.SUPER_ADMIN,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إنشاء كود دخول جديد" else "Create New Access Code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(if (isAr) "الكود (مثال: ENG-101)" else "Access Code") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(if (isAr) "اسم المهندس أو الصفة" else "Engineer / Role Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(if (isAr) "الصلاحية:" else "Role:", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    roles.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(if (isAr) role.arName else role.enName) },
                        )
                    }
                }
                if (selectedRole == UserRole.CONTRACTOR) {
                    Text(if (isAr) "الشركة:" else "Company:", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        companies.forEach { comp ->
                            FilterChip(
                                selected = selectedCompany == comp,
                                onClick = { selectedCompany = comp },
                                label = { Text(comp) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val aff = when (selectedRole) {
                        UserRole.CONTRACTOR -> Affiliation.CONTRACTOR_COMPANY
                        UserRole.OWNER_ENGINEER -> Affiliation.OWNER_ENTITY
                        else -> Affiliation.CONSULTANT_OFFICE
                    }
                    val entity = when (selectedRole) {
                        UserRole.CONTRACTOR -> "شركة $selectedCompany"
                        UserRole.OWNER_ENGINEER -> "شركة تنمية الريف المصري الجديد"
                        else -> "مكتب أ.د/ حسن مهدي للاستشارات"
                    }
                    val compId = when (selectedRole) {
                        UserRole.CONTRACTOR -> selectedCompany
                        UserRole.OWNER_ENGINEER -> "OWNER"
                        else -> "CONSULTANT"
                    }
                    onSave(
                        AccessCodeEntry(
                            code = code,
                            displayName = displayName.ifBlank { selectedRole.arName },
                            role = selectedRole,
                            affiliation = aff,
                            entityName = entity,
                            companyId = compId,
                            active = true,
                            builtIn = false,
                        ),
                    )
                },
                enabled = code.trim().length >= 3,
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(if (isAr) "حفظ الكود" else "Save Code") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        },
    )
}
