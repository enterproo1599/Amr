package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GroundTruthBundle
import com.example.data.local.LocalAuditLogEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.prefs.AppPreferences
import com.example.data.remote.FsUserProfile
import com.example.domain.Affiliation
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.DigitDisplayMode
import com.example.domain.IngestionParsers
import com.example.domain.ParsedLineItem
import com.example.domain.ParsedMessageBatch
import com.example.domain.RoadAxis
import com.example.domain.RoadProgressSummary
import com.example.domain.StationUtils
import com.example.domain.UserRole
import com.example.domain.UxMode
import com.example.ui.components.CreditFooterCard
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusRejected

enum class MoreSection(val arTitle: String, val enTitle: String) {
    REPORTS("التقارير الرسمية", "Executive Reports"),
    INGESTION("استيراد واتساب / DXF", "Ingestion Hub"),
    SYNC_AUDIT("المزامنة والسجل", "Sync & Audit"),
    COPILOT("المساعد الذكي", "AI Copilot"),
    SETTINGS("الإعدادات والإدارة", "Settings & Admin"),
}

@Composable
fun MoreHubScreen(
    groundTruth: GroundTruthBundle?,
    roads: List<RoadAxis>,
    progressMap: Map<String, RoadProgressSummary>,
    preferences: AppPreferences,
    userProfile: FsUserProfile?,
    allUsers: List<FsUserProfile>,
    outbox: List<SyncOutboxEntity>,
    auditLogs: List<LocalAuditLogEntity>,
    sharedInboxText: String,
    parsedBatch: ParsedMessageBatch?,
    aiAnswer: String,
    aiLoading: Boolean,
    onUpdateInboxText: (String) -> Unit,
    onParseWhatsApp: (String) -> Unit,
    onCommitParsed: (List<ParsedLineItem>) -> Unit,
    onImportCsvDeliveries: (String) -> Unit,
    onImportDxf: (String) -> Unit,
    onFlushOutbox: () -> Unit,
    onAskAi: (String) -> Unit,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetUxMode: (UxMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDigits: (DigitDisplayMode) -> Unit,
    onSetSplash: (Boolean, Float) -> Unit,
    onSetAiEnabled: (Boolean) -> Unit,
    onAdminUpdateUser: (String, UserRole, Affiliation, String, String, Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    val isAr = preferences.language == AppLanguage.AR
    var activeSection by remember { mutableStateOf(MoreSection.REPORTS) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Horizontal Chip Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MoreSection.entries.filter {
                it != MoreSection.COPILOT || preferences.aiCopilotEnabled
            }.forEach { sec ->
                FilterChip(
                    selected = activeSection == sec,
                    onClick = { activeSection = sec },
                    label = { Text(if (isAr) sec.arTitle else sec.enTitle) },
                    modifier = Modifier.testTag("more_tab_${sec.name}"),
                )
            }
        }

        when (activeSection) {
            MoreSection.REPORTS -> ReportsTab(groundTruth, roads, progressMap, isAr)
            MoreSection.INGESTION -> IngestionTab(
                sharedInboxText = sharedInboxText,
                parsedBatch = parsedBatch,
                isAr = isAr,
                onUpdateText = onUpdateInboxText,
                onParse = onParseWhatsApp,
                onCommit = onCommitParsed,
                onImportCsv = onImportCsvDeliveries,
                onImportDxf = onImportDxf,
            )
            MoreSection.SYNC_AUDIT -> SyncAndAuditTab(outbox, auditLogs, isAr, onFlushOutbox)
            MoreSection.COPILOT -> AiCopilotTab(aiAnswer, aiLoading, isAr, onAskAi)
            MoreSection.SETTINGS -> SettingsAndAdminTab(
                preferences = preferences,
                userProfile = userProfile,
                allUsers = allUsers,
                isAr = isAr,
                onSetTheme = onSetTheme,
                onSetUxMode = onSetUxMode,
                onSetLanguage = onSetLanguage,
                onSetDigits = onSetDigits,
                onSetSplash = onSetSplash,
                onSetAiEnabled = onSetAiEnabled,
                onAdminUpdateUser = onAdminUpdateUser,
                onSignOut = onSignOut,
            )
        }
    }
}

@Composable
private fun ReportsTab(
    groundTruth: GroundTruthBundle?,
    roads: List<RoadAxis>,
    progressMap: Map<String, RoadProgressSummary>,
    isAr: Boolean,
) {
    val context = LocalContext.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedButton(
                onClick = {
                    val kml = IngestionParsers.exportRoadsToKml(roads, progressMap)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, kml)
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "تصدير KML لكل المحاور"))
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_all_kml_btn"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "تصدير ومشاركة خريطة الشبكة (KML)" else "Export Full Network KML")
            }
        }

        if (groundTruth != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("1. الموقف التنفيذي — مشروع مزرعتك في مصر (154.5 كم) | ${groundTruth.asOf154Km}", fontWeight = FontWeight.Bold)
                        groundTruth.comps154Km.forEach { r ->
                            Text("${r.company} (${r.totalLengthKm} كم): فرمة ${r.formPct}% | أولى ${r.g1Pct}% | ثانية ${r.g2Pct}% | إجمالي ${r.overallWeightedPct}%")
                        }
                        HorizontalDivider()
                        val t = groundTruth.comps154Total
                        Text("الإجمالي (${t.totalLengthKm} كم): فرمة ${t.formPct}% | أولى ${t.g1Pct}% | ثانية ${t.g2Pct}% | موزون ${t.overallWeightedPct}%", fontWeight = FontWeight.Bold, color = StatusApproved)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("2. المجمع الخدمي الصناعي (7 كم) | ${groundTruth.asOfComplex}", fontWeight = FontWeight.Bold)
                        groundTruth.complex7Km.forEach { r ->
                            Text("${r.company} (${r.totalLengthKm} كم): فرمة ${r.formPct}% | أولى ${r.g1Pct}% | ثانية ${r.g2Pct}% | إجمالي ${r.overallWeightedPct}%")
                        }
                        HorizontalDivider()
                        val t = groundTruth.complex7Total
                        Text("الإجمالي (${t.totalLengthKm} كم): فرمة ${t.formPct}% | أولى ${t.g1Pct}% | إجمالي ${t.overallWeightedPct}%", fontWeight = FontWeight.Bold, color = StatusApproved)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("3. الموقف التنفيذي — الأحواض | ${groundTruth.asOfBasins}", fontWeight = FontWeight.Bold)
                        groundTruth.basins.forEach { b ->
                            Text("${b.company}: 6000م³ (${b.count6000Done}/${b.count6000Target} = ${b.pct6000}%) | 1000م³ (${b.count1000Done}/${b.count1000Target} = ${b.pct1000}%)")
                        }
                        HorizontalDivider()
                        val bt = groundTruth.basinsTotal
                        Text("الإجمالي: 6000م³ (${bt.count6000Done}/${bt.count6000Target} = ${bt.pct6000}%) | 1000م³ (${bt.count1000Done}/${bt.count1000Target} = ${bt.pct1000}%)", fontWeight = FontWeight.Bold, color = StatusApproved)
                    }
                }
            }
        }
        item { CreditFooterCard(if (isAr) AppLanguage.AR else AppLanguage.EN) }
    }
}

@Composable
private fun IngestionTab(
    sharedInboxText: String,
    parsedBatch: ParsedMessageBatch?,
    isAr: Boolean,
    onUpdateText: (String) -> Unit,
    onParse: (String) -> Unit,
    onCommit: (List<ParsedLineItem>) -> Unit,
    onImportCsv: (String) -> Unit,
    onImportDxf: (String) -> Unit,
) {
    val sampleText = remember {
        "شركة الخليج\nSR2 من 0+040 الى 0+160 يمين الطبقة الاولى دمك\nطريق MR3 كم 1+200 : 1+480 فرمة"
    }
    val textVal = sharedInboxText.ifBlank { sampleText }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "محلل رسائل الواتساب (جروب تسلمات)" else "WhatsApp Delivery Parser", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = textVal,
                        onValueChange = onUpdateText,
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("whatsapp_input_field"),
                    )
                    Button(
                        onClick = { onParse(textVal) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("whatsapp_parse_button"),
                    ) {
                        Text(if (isAr) "تحليل الرسالة (معاينة قبل الحفظ)" else "Dry-Run Parse")
                    }
                }
            }
        }

        if (parsedBatch != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("نتائج التحليل: ${parsedBatch.parsed.size} سطر جاهز • ${parsedBatch.needsReview.size} يحتاج مراجعة", fontWeight = FontWeight.Bold)
                        parsedBatch.parsed.forEach { item ->
                            Text(
                                "✓ ${item.company} | ${item.roadCode} | ${item.layerCode.arName} (${item.side.arName}) | ${StationUtils.formatStationRange(item.fromM, item.toM)}",
                                color = StatusApproved,
                            )
                        }
                        parsedBatch.needsReview.forEach { nr ->
                            Text("⚠ ${nr.rawLine} (${nr.reasonAr})", color = StatusRejected)
                        }
                        if (parsedBatch.parsed.isNotEmpty()) {
                            Button(
                                onClick = { onCommit(parsedBatch.parsed) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("whatsapp_commit_button"),
                            ) {
                                Text(if (isAr) "اعتماد وتحديث الخريطة (${parsedBatch.parsed.size})" else "Commit Deliveries")
                            }
                        }
                    }
                }
            }
        }

        item {
            var dxfDraft by remember { mutableStateOf("") }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "استيراد ملفات CSV أو DXF (لصق المحتوى)" else "CSV / DXF Import", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = dxfDraft,
                        onValueChange = { dxfDraft = it },
                        placeholder = { Text("الصق سطور CSV أو محتوى DXF (LWPOLYLINE)...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onImportCsv(dxfDraft) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("استيراد CSV")
                        }
                        OutlinedButton(onClick = { onImportDxf(dxfDraft) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text("استيراد DXF")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncAndAuditTab(
    outbox: List<SyncOutboxEntity>,
    auditLogs: List<LocalAuditLogEntity>,
    isAr: Boolean,
    onFlushOutbox: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "حالة المزامنة وقائمة الانتظار (${outbox.size})" else "Sync Outbox (${outbox.size})", fontWeight = FontWeight.Bold)
                    Button(onClick = onFlushOutbox, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "مزامنة العناصر المعلقة الآن" else "Sync Now")
                    }
                    outbox.forEach { item ->
                        Text("${item.entityType} (${item.status}) — محاولات: ${item.retryCount} | ${item.lastError}", color = StatusPartial)
                    }
                }
            }
        }
        item {
            Text(if (isAr) "سجل المراجعة والتدقيق (Audit Log)" else "Audit Trail", style = MaterialTheme.typography.titleMedium)
        }
        items(auditLogs, key = { it.id }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("${log.entity} • ${log.action} (${log.actorRole})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    Text(log.summary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun AiCopilotTab(
    aiAnswer: String,
    aiLoading: Boolean,
    isAr: Boolean,
    onAskAi: (String) -> Unit,
) {
    var question by remember { mutableStateOf("لخص لي موقف تنفيذ الطرق المتبقية للشركات حالياً") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(if (isAr) "المساعد الهندسي الذكي" else "Field Engineering Copilot", fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
                Button(
                    onClick = { onAskAi(question) },
                    enabled = !aiLoading && question.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    if (aiLoading) {
                        CircularProgressIndicator(modifier = Modifier.height(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "استعلام المساعد" else "Ask Copilot")
                    }
                }
            }
        }
        if (aiAnswer.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Text(aiAnswer, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun SettingsAndAdminTab(
    preferences: AppPreferences,
    userProfile: FsUserProfile?,
    allUsers: List<FsUserProfile>,
    isAr: Boolean,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetUxMode: (UxMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDigits: (DigitDisplayMode) -> Unit,
    onSetSplash: (Boolean, Float) -> Unit,
    onSetAiEnabled: (Boolean) -> Unit,
    onAdminUpdateUser: (String, UserRole, Affiliation, String, String, Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isAr) "المظهر واللغة" else "Appearance & Language", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppThemeMode.entries.forEach { m ->
                            FilterChip(selected = preferences.themeMode == m, onClick = { onSetTheme(m) }, label = { Text(if (isAr) m.arName else m.enName) })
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (isAr) "تفعيل شاشة الترحيب" else "Enable Animated Splash")
                        Switch(checked = preferences.splashEnabled, onCheckedChange = { onSetSplash(it, preferences.splashDurationSec) })
                    }
                    if (preferences.splashEnabled) {
                        Text("مدة الترحيب: ${String.format("%.1f", preferences.splashDurationSec)} ث")
                        Slider(
                            value = preferences.splashDurationSec,
                            onValueChange = { onSetSplash(true, it) },
                            valueRange = 0.5f..5.0f,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (isAr) "تفعيل المساعد الذكي (اختياري)" else "Enable AI Copilot (Optional)")
                        Switch(checked = preferences.aiCopilotEnabled, onCheckedChange = onSetAiEnabled)
                    }
                }
            }
        }

        // Engineering Constants (DEFAULT labeled)
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("الثوابت الهندسية (DEFAULT – verify against project specification)", fontWeight = FontWeight.Bold)
                    Text("• حد الدمك لطبقة الفرمة والأساس المساعد: ${preferences.constants.requiredCompactionSubgradePct}% (DEFAULT)")
                    Text("• سماحية المناسيب: ±${preferences.constants.elevationToleranceMm} مم (DEFAULT)")
                    Text("• سماحية مطابقة طول الـ GIS: ±${preferences.constants.chainageReconciliationTolerancePct}% (DEFAULT)")
                }
            }
        }

        // Admin RBAC User Activation Panel (visible to Super Admin)
        if (userProfile?.role == UserRole.SUPER_ADMIN.code || allUsers.isNotEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("إدارة تفعيل المستخدمين والصلاحيات (${allUsers.size})", fontWeight = FontWeight.Bold)
                        }
                        allUsers.forEach { u ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${u.displayName} (${u.email ?: u.userId})", fontWeight = FontWeight.Bold)
                                        Text("${u.role} • ${u.entityName}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Switch(
                                        checked = u.active,
                                        onCheckedChange = { nextActive ->
                                            val nextRole = if (nextActive && u.role == UserRole.GUEST.code) UserRole.CONTRACTOR else UserRole.fromCode(u.role)
                                            onAdminUpdateUser(
                                                u.userId,
                                                nextRole,
                                                Affiliation.fromCode(u.affiliation),
                                                u.entityName,
                                                u.companyId.ifBlank { "الخليج" },
                                                nextActive,
                                            )
                                        },
                                    )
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

        // Unremovable About / Credit Footer
        item {
            CreditFooterCard(language = preferences.language)
            Spacer(Modifier.height(12.dp))
        }
    }
}
