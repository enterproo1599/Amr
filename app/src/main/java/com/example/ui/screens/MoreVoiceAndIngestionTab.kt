package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.local.LocalProposalEntity
import com.example.domain.DeliverySection
import com.example.domain.IngestionParsers
import com.example.domain.ParsedLineItem
import com.example.domain.ParsedMessageBatch
import com.example.domain.StationUtils
import com.example.ui.theme.LocalAlRifVisualConfig

@Composable
fun IngestionTab(
    sharedInboxText: String,
    parsedBatch: ParsedMessageBatch?,
    deliverySections: List<DeliverySection>,
    canImport: Boolean,
    isAr: Boolean,
    onUpdateText: (String) -> Unit,
    onParse: (String) -> Unit,
    onCommit: (List<ParsedLineItem>) -> Unit,
    onImportCsv: (String) -> Unit,
    onImportDxf: (String) -> Unit,
    onImportKmlOrKmz: (String, ByteArray) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors

    val sampleText = remember {
        "شركة الخليج\nSR2 من 0+040 الى 0+160 يمين الطبقة الاولى دمك\nطريق MR3 كم 1+200 : 1+480 فرمة"
    }
    val textVal = sharedInboxText.ifBlank { sampleText }
    var dxfDraft by remember { mutableStateOf("") }
    var fileStatusNote by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val name = uri.lastPathSegment ?: "file"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
            when {
                name.endsWith(".kmz", ignoreCase = true) || name.endsWith(".kml", ignoreCase = true) -> {
                    onImportKmlOrKmz(name, bytes)
                    fileStatusNote = "تم رفع $name بنجاح"
                }
                name.endsWith(".dxf", ignoreCase = true) -> {
                    onImportDxf(bytes.toString(Charsets.UTF_8))
                    fileStatusNote = "تم تحليل DXF ($name)"
                }
                else -> {
                    onImportCsv(bytes.toString(Charsets.UTF_8))
                    fileStatusNote = "تم استيراد CSV ($name)"
                }
            }
        }.onFailure {
            fileStatusNote = "تعذر قراءة الملف المحدد"
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "محلل رسائل الواتساب (تحديث بدون تكرار)" else "WhatsApp Delivery Parser (Idempotent)", fontWeight = FontWeight.Bold)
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

                    if (deliverySections.isNotEmpty()) {
                        val waSummary = remember(deliverySections) {
                            IngestionParsers.formatDeliveriesForWhatsApp(deliverySections.take(12))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(waSummary))
                                    fileStatusNote = if (isAr) "✓ تم نسخ ملخص التسليمات للواتساب" else "Copied WhatsApp summary"
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "نسخ للواتساب" else "Copy WA")
                            }
                            OutlinedButton(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, waSummary)
                                    }
                                    context.startActivity(Intent.createChooser(send, "مشاركة عبر واتساب"))
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "مشاركة" else "Share")
                            }
                        }
                    }
                }
            }
        }

        if (parsedBatch != null) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("نتائج التحليل: ${parsedBatch.parsed.size} سطر جاهز • ${parsedBatch.needsReview.size} يحتاج مراجعة", fontWeight = FontWeight.Bold)
                        parsedBatch.parsed.forEach { item ->
                            Text("✓ ${item.company} | ${item.roadCode} | ${item.layerCode.arName} (${item.side.arName}) | ${StationUtils.formatStationRange(item.fromM, item.toM)}", color = semantic.approvedFg)
                        }
                        parsedBatch.needsReview.forEach { nr ->
                            Text("⚠ ${nr.rawLine} (${nr.reasonAr})", color = semantic.rejectedFg)
                        }
                        if (canImport && parsedBatch.parsed.isNotEmpty()) {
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
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "استيراد ملفات KMZ / KML / DXF / CSV" else "KMZ / KML / DXF / CSV Import", fontWeight = FontWeight.Bold)
                    if (canImport) {
                        Button(
                            onClick = { filePicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("saf_file_import_btn"),
                        ) {
                            Icon(Icons.Filled.FileUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "اختيار ملف من الجهاز (KMZ / DXF / CSV)" else "Choose File from Device")
                        }
                    }
                    if (fileStatusNote != null) {
                        Text(fileStatusNote!!, color = semantic.approvedFg, style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedTextField(
                        value = dxfDraft,
                        onValueChange = { dxfDraft = it },
                        placeholder = { Text("أو الصق سطور CSV أو محتوى DXF (LWPOLYLINE)...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (canImport) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onImportCsv(dxfDraft) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("CSV") }
                            OutlinedButton(onClick = { onImportDxf(dxfDraft) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("DXF (GstarCAD)") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceProposalsTab(
    proposals: List<LocalProposalEntity>,
    isAdmin: Boolean,
    isAr: Boolean,
    onSubmitProposal: (String) -> Unit,
    onDecideProposal: (LocalProposalEntity, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    var transcriptDraft by remember { mutableStateOf("") }
    var micNotice by remember { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val heard = matches?.firstOrNull().orEmpty()
            if (heard.isNotBlank()) transcriptDraft = heard
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "الملاحظات الصوتية ومقترحات التعديل" else "Voice Notes & Change Proposals", fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isAr) "تُحفظ الملاحظة أولاً ثم تُرسل لقائمة موافقة مدير النظام عند المساس بالبيانات الأساسية." else "Dictate or type a site note; structural changes queue for Admin approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = transcriptDraft,
                        onValueChange = { transcriptDraft = it },
                        label = { Text(if (isAr) "نص الملاحظة الصوتية أو التعديل" else "Dictated or Typed Note") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("voice_proposal_input"),
                    )
                    if (micNotice != null) {
                        Text(micNotice!!, color = semantic.partialFg, style = MaterialTheme.typography.labelSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isAr) "ar-EG" else "en-US")
                                }
                                runCatching { speechLauncher.launch(intent) }
                                    .onFailure {
                                        micNotice = if (isAr) "التعرف الصوتي غير متوفر على هذا الجهاز — اكتب الملاحظة يدوياً" else "Speech recognizer unavailable — type note directly"
                                    }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voice_dictate_btn"),
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "إملاء صوتي" else "Dictate")
                        }
                        Button(
                            onClick = {
                                onSubmitProposal(transcriptDraft)
                                transcriptDraft = ""
                            },
                            enabled = transcriptDraft.isNotBlank(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("voice_submit_btn"),
                        ) {
                            Text(if (isAr) "إرسال المقترح" else "Submit Proposal")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (isAr) "سجل المقترحات وقائمة اعتماد مدير النظام (${proposals.size})" else "Proposals Queue (${proposals.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        items(proposals, key = { it.id }) { prop ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${prop.authorName} • ${prop.targetRoadCode}", fontWeight = FontWeight.Bold)
                        val (pillBg, pillFg) = when (prop.status) {
                            "APPROVED" -> semantic.approvedBg to semantic.approvedFg
                            "REJECTED" -> semantic.rejectedBg to semantic.rejectedFg
                            else -> semantic.partialBg to semantic.partialFg
                        }
                        Surface(
                            color = pillBg,
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Text(prop.status, color = pillFg, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Text(prop.structuredSummary, style = MaterialTheme.typography.bodyMedium)
                    if (isAdmin && prop.status == "PENDING_ADMIN") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onDecideProposal(prop, true) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("proposal_approve_${prop.id}"),
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null)
                                Text(if (isAr) " اعتماد" else " Approve")
                            }
                            OutlinedButton(
                                onClick = { onDecideProposal(prop, false) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("proposal_reject_${prop.id}"),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null)
                                Text(if (isAr) " رفض" else " Reject")
                            }
                        }
                    }
                }
            }
        }
    }
}
