package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Print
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
import com.example.data.local.LocalProposalEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.pdf.WirPdfPrinter
import com.example.data.prefs.AppPreferences
import com.example.data.remote.FsUserProfile
import com.example.domain.Affiliation
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.DeliverySection
import com.example.domain.DigitDisplayMode
import com.example.domain.IngestionParsers
import com.example.domain.ParsedLineItem
import com.example.domain.ParsedMessageBatch
import com.example.domain.RoadAxis
import com.example.domain.RoadProgressSummary
import com.example.domain.RolePermissions
import com.example.domain.TeamChatMessage
import com.example.domain.UserRole
import com.example.domain.UxMode
import com.example.ui.components.CreditFooterCard
import com.example.ui.theme.LocalAlRifVisualConfig

enum class MoreSection(val arTitle: String, val enTitle: String) {
    REPORTS("التقارير والطباعة", "Reports & Print"),
    TEAM_CHAT("غرفة الفريق", "Team Chat"),
    INGESTION("استيراد واتساب / KMZ", "Ingestion Hub"),
    PROPOSALS("ملاحظات ومقترحات", "Voice & Proposals"),
    SYNC_AUDIT("المزامنة والسجل", "Sync & Audit"),
    COPILOT("المساعد الذكي", "AI Copilot"),
    SETTINGS("الإعدادات والإدارة", "Settings & Admin"),
}

@Composable
fun MoreHubScreen(
    groundTruth: GroundTruthBundle?,
    roads: List<RoadAxis>,
    progressMap: Map<String, RoadProgressSummary>,
    deliverySections: List<DeliverySection>,
    proposals: List<LocalProposalEntity>,
    teamMessages: List<TeamChatMessage> = emptyList(),
    preferences: AppPreferences,
    userProfile: FsUserProfile?,
    userRole: UserRole,
    accessCodes: List<com.example.domain.AccessCodeEntry> = emptyList(),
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
    onImportKmlOrKmz: (String, ByteArray) -> Unit,
    onSubmitVoiceProposal: (String) -> Unit,
    onDecideProposalAdmin: (LocalProposalEntity, Boolean) -> Unit,
    onSendTeamMessage: (String, String) -> Unit = { _, _ -> },
    onFlushOutbox: () -> Unit,
    onAskAi: (String) -> Unit,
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
    onAddOrUpdateAccessCode: (com.example.domain.AccessCodeEntry) -> Unit = {},
    onToggleAccessCodeActive: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteAccessCode: (String) -> Unit = {},
    onSignOut: () -> Unit,
) {
    val isAr = preferences.language == AppLanguage.AR
    var activeSection by remember { mutableStateOf(MoreSection.REPORTS) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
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
            MoreSection.TEAM_CHAT -> MoreTeamChatTab(
                messages = teamMessages,
                roads = roads,
                telegramGroupUrl = preferences.telegramGroupUrl,
                isAr = isAr,
                onSendMessage = onSendTeamMessage,
            )
            MoreSection.INGESTION -> IngestionTab(
                sharedInboxText = sharedInboxText,
                parsedBatch = parsedBatch,
                deliverySections = deliverySections,
                canImport = RolePermissions.canImportDeliveriesOrGis(userRole),
                isAr = isAr,
                onUpdateText = onUpdateInboxText,
                onParse = onParseWhatsApp,
                onCommit = onCommitParsed,
                onImportCsv = onImportCsvDeliveries,
                onImportDxf = onImportDxf,
                onImportKmlOrKmz = onImportKmlOrKmz,
            )
            MoreSection.PROPOSALS -> VoiceProposalsTab(
                proposals = proposals,
                isAdmin = RolePermissions.canManageUsersAndSettings(userRole),
                isAr = isAr,
                onSubmitProposal = onSubmitVoiceProposal,
                onDecideProposal = onDecideProposalAdmin,
            )
            MoreSection.SYNC_AUDIT -> SyncAndAuditTab(outbox, auditLogs, isAr, onFlushOutbox)
            MoreSection.COPILOT -> AiCopilotTab(aiAnswer, aiLoading, isAr, onAskAi)
            MoreSection.SETTINGS -> SettingsAndAdminTab(
                preferences = preferences,
                userProfile = userProfile,
                userRole = userRole,
                accessCodes = accessCodes,
                isAr = isAr,
                onSetTheme = onSetTheme,
                onSetUxMode = onSetUxMode,
                onSetLanguage = onSetLanguage,
                onSetDigits = onSetDigits,
                onSetSplash = onSetSplash,
                onSetReduceMotion = onSetReduceMotion,
                onSetFontScale = onSetFontScale,
                onSetUserPin = onSetUserPin,
                onClearUserPin = onClearUserPin,
                onReplayOnboarding = onReplayOnboarding,
                onSetAppTitleOverride = onSetAppTitleOverride,
                onSetCustomLogoUri = onSetCustomLogoUri,
                onSetTelegramGroupUrl = onSetTelegramGroupUrl,
                onSetHiddenTabsCsv = onSetHiddenTabsCsv,
                onSetAiEnabled = onSetAiEnabled,
                onSwitchAccessCode = onSwitchAccessCode,
                onAddOrUpdateAccessCode = onAddOrUpdateAccessCode,
                onToggleAccessCodeActive = onToggleAccessCodeActive,
                onDeleteAccessCode = onDeleteAccessCode,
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
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    var showPrintDialog by remember { mutableStateOf(false) }

    val exportKmzLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.google-earth.kmz"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val kmzBytes = IngestionParsers.exportRoadsToKmzBytes(roads, progressMap)
            context.contentResolver.openOutputStream(uri)?.use { it.write(kmzBytes) }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { showPrintDialog = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("print_executive_pdf_btn"),
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "طباعة / PDF" else "Print / PDF")
                }
                OutlinedButton(
                    onClick = { exportKmzLauncher.launch("al_rif_minya_network.kmz") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_all_kmz_btn"),
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "تصدير KMZ" else "Export KMZ")
                }
            }
        }
        item {
            OutlinedButton(
                onClick = {
                    val kml = IngestionParsers.exportRoadsToKml(roads, progressMap)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, kml) }
                    context.startActivity(Intent.createChooser(sendIntent, "تصدير KML لكل المحاور"))
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_all_kml_btn"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "مشاركة خريطة الشبكة (KML)" else "Share Full Network KML")
            }
        }

        if (groundTruth != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("1. الموقف التنفيذي — مشروع مزرعتك في مصر (154.5 كم) | ${groundTruth.asOf154Km}", fontWeight = FontWeight.Bold)
                        groundTruth.comps154Km.forEach { r ->
                            Text("${r.company} (${r.totalLengthKm} كم): فرمة ${r.formPct}% | أولى ${r.g1Pct}% | ثانية ${r.g2Pct}% | إجمالي ${r.overallWeightedPct}%")
                        }
                        HorizontalDivider()
                        val t = groundTruth.comps154Total
                        Text("الإجمالي (${t.totalLengthKm} كم): فرمة ${t.formPct}% | أولى ${t.g1Pct}% | ثانية ${t.g2Pct}% | موزون ${t.overallWeightedPct}%", fontWeight = FontWeight.Bold, color = semantic.approvedFg)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("2. المجمع الخدمي الصناعي (7 كم) | ${groundTruth.asOfComplex}", fontWeight = FontWeight.Bold)
                        groundTruth.complex7Km.forEach { r ->
                            Text("${r.company} (${r.totalLengthKm} كم): فرمة ${r.formPct}% | أولى ${r.g1Pct}% | ثانية ${r.g2Pct}% | إجمالي ${r.overallWeightedPct}%")
                        }
                        HorizontalDivider()
                        val t = groundTruth.complex7Total
                        Text("الإجمالي (${t.totalLengthKm} كم): فرمة ${t.formPct}% | أولى ${t.g1Pct}% | إجمالي ${t.overallWeightedPct}%", fontWeight = FontWeight.Bold, color = semantic.approvedFg)
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("3. الموقف التنفيذي — الأحواض | ${groundTruth.asOfBasins}", fontWeight = FontWeight.Bold)
                        groundTruth.basins.forEach { b ->
                            Text("${b.company}: 6000م³ (${b.count6000Done}/${b.count6000Target} = ${b.pct6000}%) | 1000م³ (${b.count1000Done}/${b.count1000Target} = ${b.pct1000}%)")
                        }
                        HorizontalDivider()
                        val bt = groundTruth.basinsTotal
                        Text("الإجمالي: 6000م³ (${bt.count6000Done}/${bt.count6000Target} = ${bt.pct6000}%) | 1000م³ (${bt.count1000Done}/${bt.count1000Target} = ${bt.pct1000}%)", fontWeight = FontWeight.Bold, color = semantic.approvedFg)
                    }
                }
            }
        }
        item { CreditFooterCard(if (isAr) AppLanguage.AR else AppLanguage.EN) }
    }

    if (showPrintDialog && groundTruth != null) {
        DirectPrintOptionsDialog(
            isAr = isAr,
            onDismiss = { showPrintDialog = false },
            onPrint = { opts ->
                showPrintDialog = false
                val summaryLines = buildList {
                    add("1) مشروع مزرعتك في مصر (154.5 كم) حتى ${groundTruth.asOf154Km}:")
                    groundTruth.comps154Km.forEach { r ->
                        add("• ${r.company}: فرمة ${r.formPct}% | أولى ${r.g1Pct}% | ثانية ${r.g2Pct}% | موزون ${r.overallWeightedPct}%")
                    }
                    add("2) المجمع الخدمي (7 كم) حتى ${groundTruth.asOfComplex}: إجمالي ${groundTruth.complex7Total.overallWeightedPct}%")
                    add("3) الأحواض حتى ${groundTruth.asOfBasins}: 6000م³=${groundTruth.basinsTotal.pct6000}% | 1000م³=${groundTruth.basinsTotal.pct1000}%")
                }
                WirPdfPrinter.printExecutiveSummarySheet(
                    context = context,
                    title = "الموقف التنفيذي — مشروع شبكة مدقات غرب غرب المنيا",
                    asOf = groundTruth.asOf154Km,
                    lines = summaryLines,
                    options = opts,
                )
            },
        )
    }
}

@Composable
private fun SyncAndAuditTab(
    outbox: List<SyncOutboxEntity>,
    auditLogs: List<LocalAuditLogEntity>,
    isAr: Boolean,
    onFlushOutbox: () -> Unit,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "حالة المزامنة وقائمة الانتظار (${outbox.size})" else "Sync Outbox (${outbox.size})", fontWeight = FontWeight.Bold)
                    Button(onClick = onFlushOutbox, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Icon(Icons.Filled.CloudSync, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "مزامنة العناصر المعلقة الآن" else "Sync Now")
                    }
                    outbox.forEach { item ->
                        Text("${item.entityType} (${item.status}) — محاولات: ${item.retryCount} | ${item.lastError}", color = semantic.partialFg)
                    }
                }
            }
        }
        item {
            Text(if (isAr) "سجل المراجعة والتدقيق (Audit Log)" else "Audit Trail", style = MaterialTheme.typography.titleMedium)
        }
        items(auditLogs, key = { it.id }) { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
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
    val visualConfig = LocalAlRifVisualConfig.current
    var question by remember { mutableStateOf("لخص لي موقف تنفيذ الطرق المتبقية للشركات حالياً") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(if (isAr) "المساعد الهندسي الذكي" else "Field Engineering Copilot", fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(value = question, onValueChange = { question = it }, modifier = Modifier.fillMaxWidth(), minLines = 2)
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
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Text(aiAnswer, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
