package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.pdf.DirectPrintOptions
import com.example.data.pdf.PrintPaperSize
import com.example.domain.AppLanguage
import com.example.domain.SegmentGrade
import com.example.domain.SoilTestRecord
import com.example.domain.StationUtils
import com.example.domain.WirEngine
import com.example.domain.WirOutcome
import com.example.domain.WirRecord
import com.example.domain.WirSegment
import com.example.domain.WirStatus
import com.example.ui.components.WirOutcomeBadge
import com.example.ui.theme.LocalAlRifVisualConfig

@Composable
fun WirReviewDetailView(
    wir: WirRecord,
    relatedTests: List<SoilTestRecord>,
    isAr: Boolean,
    canDecide: Boolean,
    canResubmit: Boolean,
    onBack: () -> Unit,
    onSaveDecision: (List<WirSegment>, String, String) -> Unit,
    onResubmitSegment: (WirSegment) -> Unit,
    onWithdraw: () -> Unit,
    onPrintPdf: () -> Unit,
    onShowQr: () -> Unit,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    var previewPhotoUri by remember { mutableStateOf<String?>(null) }
    val editableSegments = remember(wir.id) {
        mutableStateListOf<WirSegment>().apply {
            if (wir.segments.isNotEmpty()) addAll(wir.segments)
            else add(WirSegment(wir.fromStationM, wir.toStationM, SegmentGrade.A))
        }
    }
    var splitStationInput by remember {
        mutableStateOf(StationUtils.formatStationPlain((wir.fromStationM + wir.toStationM) / 2.0))
    }
    var surveyComments by remember { mutableStateOf(wir.surveyComments) }
    var consultantComments by remember { mutableStateOf(wir.consultantComments) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (isAr) "→ رجوع" else "← Back")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onShowQr, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.QrCode2, contentDescription = "QR")
                    Text(" QR")
                }
                OutlinedButton(onClick = onPrintPdf, modifier = Modifier.heightIn(min = 48.dp).testTag("wir_print_pdf_btn")) {
                    Icon(Icons.Filled.Print, contentDescription = "PDF")
                    Text(" PDF")
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = visualConfig.cardBorder(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(wir.reqNo, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    WirOutcomeBadge(wir.overallOutcome, wir.status, if (isAr) AppLanguage.AR else AppLanguage.EN)
                }
                Text("${wir.roadCode} | ${wir.companyId} | ${wir.layerCode.arName} (${wir.element.arName})")
                Text("المحطات: ${StationUtils.formatStationRange(wir.fromStationM, wir.toStationM)}")
                if (wir.inspectionDescription.isNotBlank()) {
                    Text(wir.inspectionDescription, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (wir.photoUris.isNotEmpty()) {
                    Text(
                        text = if (isAr) "صور الموقع المرفقة (${wir.photoUris.size}):" else "Attached Photos (${wir.photoUris.size}):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(wir.photoUris) { photoUri ->
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "WIR photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { previewPhotoUri = photoUri },
                            )
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = visualConfig.cardBorder(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "تقييم وتقسيم القطاعات (A / B / C / D)" else "Segment Split & Grading",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (canDecide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = splitStationInput,
                            onValueChange = { splitStationInput = it },
                            label = { Text(if (isAr) "محطة الفصل" else "Split at") },
                            modifier = Modifier.weight(1f).testTag("wir_split_station_input"),
                        )
                        Button(
                            onClick = {
                                val sp = StationUtils.parseStation(splitStationInput)
                                if (sp != null) {
                                    val next = WirEngine.splitSegmentAt(editableSegments.toList(), sp, SegmentGrade.C)
                                    editableSegments.clear()
                                    editableSegments.addAll(next)
                                }
                            },
                            modifier = Modifier.heightIn(min = 52.dp).testTag("wir_split_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = null)
                            Text(if (isAr) " تقسيم" else " Split")
                        }
                    }
                }

                editableSegments.forEachIndexed { idx, seg ->
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "قطاع #${idx + 1}: ${StationUtils.formatStationRange(seg.fromM, seg.toM)} (${(seg.toM - seg.fromM).toInt()} م)",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SegmentGrade.entries.forEach { g ->
                                    FilterChip(
                                        selected = seg.grade == g,
                                        enabled = canDecide,
                                        onClick = { if (canDecide) editableSegments[idx] = seg.copy(grade = g) },
                                        label = { Text(g.code) },
                                    )
                                }
                            }
                            if (canResubmit && !seg.grade.countsAsApproved && wir.status == WirStatus.DECIDED) {
                                OutlinedButton(onClick = { onResubmitSegment(seg) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Icon(Icons.Filled.Replay, contentDescription = null)
                                    Text(if (isAr) " إعادة تقديم هذا القطاع" else " Resubmit Segment")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = surveyComments,
                    onValueChange = { if (canDecide) surveyComments = it },
                    readOnly = !canDecide,
                    label = { Text(if (isAr) "ملاحظات المساحة" else "Survey Comments") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = consultantComments,
                    onValueChange = { if (canDecide) consultantComments = it },
                    readOnly = !canDecide,
                    label = { Text(if (isAr) "ملاحظات الاستشاري" else "Consultant Comments") },
                    modifier = Modifier.fillMaxWidth(),
                )

                val previewOutcome = WirEngine.deriveOverallOutcome(editableSegments)
                Text(
                    text = "النتيجة المجمعة: ${previewOutcome.arName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (previewOutcome == WirOutcome.APPROVED) semantic.approvedFg else semantic.partialFg,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (canDecide) {
                        Button(
                            onClick = { onSaveDecision(editableSegments.toList(), surveyComments, consultantComments) },
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("wir_decide_button"),
                        ) {
                            Text(if (isAr) "اعتماد القرار" else "Save Decision")
                        }
                    }
                    if (canResubmit && wir.status != WirStatus.DECIDED && wir.status != WirStatus.WITHDRAWN) {
                        OutlinedButton(onClick = onWithdraw, modifier = Modifier.heightIn(min = 50.dp)) {
                            Text(if (isAr) "سحب" else "Withdraw")
                        }
                    }
                }
            }
        }

        if (relatedTests.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = visualConfig.cardBorder()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (isAr) "اختبارات الدمك المرتبطة (${relatedTests.size})" else "Related Soil Tests", style = MaterialTheme.typography.titleMedium)
                    relatedTests.take(5).forEach { t ->
                        Text(
                            text = "${t.testNo} | ${StationUtils.formatStation(t.stationM)} | ${t.compactionPct}% (${if (t.passed) "ناجح" else "راسب"})",
                            color = if (t.passed) semantic.approvedFg else semantic.rejectedFg,
                        )
                    }
                }
            }
        }
    }

    if (previewPhotoUri != null) {
        AlertDialog(
            onDismissRequest = { previewPhotoUri = null },
            title = { Text(if (isAr) "معاينة صورة الموقع" else "Site Photo Preview") },
            text = {
                AsyncImage(
                    model = previewPhotoUri,
                    contentDescription = "Full site photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoUri = null }) { Text(if (isAr) "إغلاق" else "Close") }
            },
        )
    }
}

@Composable
fun QrMatrixPreview(seed: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(Color.White).padding(8.dp)) {
        val grid = 9
        val cell = size.width / grid
        val bytes = seed.toByteArray()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val isFinder = (r < 3 && c < 3) || (r < 3 && c >= grid - 3) || (r >= grid - 3 && c < 3)
                val bit = if (isFinder) {
                    (r == 0 || r == 2 || r == grid - 1 || r == grid - 3 || c == 0 || c == 2 || c == grid - 1 || c == grid - 3) || (r == 1 && c == 1)
                } else {
                    val b = bytes[(r * grid + c) % bytes.size].toInt()
                    ((b shr ((r + c) % 5)) and 1) == 1
                }
                if (bit) {
                    drawRect(color = Color.Black, topLeft = Offset(c * cell, r * cell), size = Size(cell, cell))
                }
            }
        }
    }
}

@Composable
fun DirectPrintOptionsDialog(
    isAr: Boolean,
    onDismiss: () -> Unit,
    onPrint: (DirectPrintOptions) -> Unit,
) {
    var paper by remember { mutableStateOf(PrintPaperSize.A4) }
    var landscape by remember { mutableStateOf(false) }
    var narrowMargins by remember { mutableStateOf(false) }
    var copies by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إعدادات الطباعة المباشرة / PDF" else "Direct Print / PDF Options") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isAr) "حجم الورق:" else "Paper Size:", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrintPaperSize.entries.forEach { size ->
                        FilterChip(
                            selected = paper == size,
                            onClick = { paper = size },
                            label = { Text(size.arName) },
                        )
                    }
                }
                Text(if (isAr) "الاتجاه:" else "Orientation:", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !landscape, onClick = { landscape = false }, label = { Text(if (isAr) "طولي" else "Portrait") })
                    FilterChip(selected = landscape, onClick = { landscape = true }, label = { Text(if (isAr) "عرضي" else "Landscape") })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "هوامش ضيقة" else "Narrow Margins")
                    Switch(checked = narrowMargins, onCheckedChange = { narrowMargins = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "عدد النسخ: $copies" else "Copies: $copies", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { if (copies > 1) copies-- }, modifier = Modifier.heightIn(min = 48.dp)) { Text("-") }
                        OutlinedButton(onClick = { if (copies < 5) copies++ }, modifier = Modifier.heightIn(min = 48.dp)) { Text("+") }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPrint(DirectPrintOptions(paper, landscape, copies, narrowMargins)) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_direct_print_btn"),
            ) {
                Text(if (isAr) "طباعة / حفظ PDF" else "Print / Save PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        },
    )
}
