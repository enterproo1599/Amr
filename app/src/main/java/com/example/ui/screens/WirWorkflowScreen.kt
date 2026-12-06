package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.pdf.WirPdfPrinter
import com.example.domain.AppLanguage
import com.example.domain.LayerCode
import com.example.domain.RoadAxis
import com.example.domain.RoadSide
import com.example.domain.SegmentGrade
import com.example.domain.SoilTestRecord
import com.example.domain.StationUtils
import com.example.domain.WirEngine
import com.example.domain.WirOutcome
import com.example.domain.WirRecord
import com.example.domain.WirSegment
import com.example.domain.WirStatus
import com.example.domain.WirValidationResult
import com.example.ui.components.WirOutcomeBadge
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusRejected

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WirWorkflowScreen(
    roads: List<RoadAxis>,
    wirs: List<WirRecord>,
    soilTests: List<SoilTestRecord>,
    prefillRoadCode: String?,
    prefillFromM: Double?,
    prefillToM: Double?,
    language: AppLanguage,
    onValidateDraft: (String, LayerCode, RoadSide, Double, Double, String, Boolean) -> WirValidationResult,
    onCreateWir: (String, String, LayerCode, RoadSide, Double, Double, Double, Double, String, Boolean, String, Int, Boolean) -> Unit,
    onDecideWir: (WirRecord, List<WirSegment>, String, String) -> Unit,
    onWithdrawWir: (WirRecord) -> Unit,
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.AR

    var showCreateForm by remember(prefillRoadCode, prefillFromM) {
        mutableStateOf(prefillRoadCode != null)
    }
    var selectedWirForReview by remember { mutableStateOf<WirRecord?>(null) }
    var qrModalWir by remember { mutableStateOf<WirRecord?>(null) }
    var statusFilter by remember { mutableStateOf("ALL") }

    // Create form states (<60s Easy Mode)
    var roadCode by remember(prefillRoadCode) {
        mutableStateOf(prefillRoadCode ?: roads.firstOrNull()?.code ?: "MR1")
    }
    var roadExpanded by remember { mutableStateOf(false) }
    var company by remember { mutableStateOf("الخليج") }
    var layer by remember { mutableStateOf(LayerCode.FORM) }
    var side by remember { mutableStateOf(RoadSide.BOTH) }
    var fromStationStr by remember(prefillFromM) {
        mutableStateOf(StationUtils.formatStationPlain(prefillFromM ?: 0.0))
    }
    var toStationStr by remember(prefillToM) {
        mutableStateOf(StationUtils.formatStationPlain(prefillToM ?: 200.0))
    }
    var depthStr by remember { mutableStateOf("0.25") }
    var widthStr by remember { mutableStateOf("10.0") }
    var description by remember { mutableStateOf("فحص واختبار دمك الطبقة قبل الاستلام") }
    var supersedesId by remember { mutableStateOf("") }
    var attemptNo by remember { mutableStateOf(1) }
    var enforcePrereq by remember { mutableStateOf(true) }
    var attachedPhotos by remember { mutableStateOf<List<Uri>>(emptyList()) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(4),
    ) { uris ->
        attachedPhotos = uris
    }

    val filteredWirs = remember(wirs, statusFilter) {
        when (statusFilter) {
            "PENDING" -> wirs.filter { it.status == WirStatus.SUBMITTED || it.status == WirStatus.SURVEY_REVIEW || it.status == WirStatus.CONSULTANT_REVIEW }
            "APPROVED" -> wirs.filter { it.overallOutcome == WirOutcome.APPROVED }
            "PARTIAL" -> wirs.filter { it.overallOutcome == WirOutcome.PARTIALLY_APPROVED }
            "REJECTED" -> wirs.filter { it.overallOutcome == WirOutcome.NOT_APPROVED }
            else -> wirs
        }
    }

    Scaffold(
        floatingActionButton = {
            if (!showCreateForm && selectedWirForReview == null) {
                FloatingActionButton(
                    onClick = {
                        supersedesId = ""
                        attemptNo = 1
                        showCreateForm = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("wir_new_fab"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "New WIR", tint = Color.White)
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            if (showCreateForm) {
                val fromM = StationUtils.parseStation(fromStationStr) ?: 0.0
                val toM = StationUtils.parseStation(toStationStr) ?: 0.0
                val validation = remember(roadCode, layer, side, fromM, toM, supersedesId, enforcePrereq, wirs) {
                    onValidateDraft(roadCode, layer, side, fromM, toM, supersedesId, enforcePrereq)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (supersedesId.isBlank()) {
                                if (isAr) "طلب فحص أعمال جديد (WIR)" else "New Inspection Request (WIR)"
                            } else {
                                if (isAr) "إعادة تقديم قطاع مرفوض (محاولة #$attemptNo)" else "Resubmission (Attempt #$attemptNo)"
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        TextButton(onClick = { showCreateForm = false }) {
                            Text(if (isAr) "إلغاء" else "Cancel")
                        }
                    }

                    // Road selector
                    ExposedDropdownMenuBox(
                        expanded = roadExpanded,
                        onExpandedChange = { roadExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = roadCode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isAr) "المحور / الطريق" else "Road Axis") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roadExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag("wir_road_dropdown"),
                        )
                        ExposedDropdownMenu(
                            expanded = roadExpanded,
                            onDismissRequest = { roadExpanded = false },
                        ) {
                            roads.forEach { r ->
                                DropdownMenuItem(
                                    text = { Text("${r.code} (${r.primaryCompany})") },
                                    onClick = {
                                        roadCode = r.code
                                        if (r.primaryCompany.isNotBlank()) company = r.primaryCompany
                                        roadExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = company,
                        onValueChange = { company = it },
                        label = { Text(if (isAr) "شركة المقاولات" else "Contractor Company") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(if (isAr) "الطبقة الهندسية:" else "Layer:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(LayerCode.FORM, LayerCode.G1, LayerCode.G2).forEach { lyr ->
                            FilterChip(
                                selected = layer == lyr,
                                onClick = { layer = lyr },
                                label = { Text(if (isAr) lyr.arName else lyr.enName) },
                            )
                        }
                    }

                    Text(if (isAr) "الجانب:" else "Side:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoadSide.entries.forEach { s ->
                            FilterChip(
                                selected = side == s,
                                onClick = { side = s },
                                label = { Text(if (isAr) s.arName else s.enName) },
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = fromStationStr,
                            onValueChange = { fromStationStr = it },
                            label = { Text(if (isAr) "من محطة (مثلاً 0+040)" else "From Station") },
                            modifier = Modifier.weight(1f).testTag("wir_from_station_input"),
                        )
                        OutlinedTextField(
                            value = toStationStr,
                            onValueChange = { toStationStr = it },
                            label = { Text(if (isAr) "إلى محطة (مثلاً 0+240)" else "To Station") },
                            modifier = Modifier.weight(1f).testTag("wir_to_station_input"),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = depthStr,
                            onValueChange = { depthStr = it },
                            label = { Text(if (isAr) "السمك (م) DEFAULT" else "Depth (m)") },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = widthStr,
                            onValueChange = { widthStr = it },
                            label = { Text(if (isAr) "العرض (م) DEFAULT" else "Width (m)") },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(if (isAr) "وصف الأعمال" else "Inspection Description") },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Photo Picker (Zero-Permission Android Photo Picker)
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("wir_photo_picker_btn"),
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "إرفاق صور من الموقع (${attachedPhotos.size})" else "Attach Site Photos (${attachedPhotos.size})")
                    }
                    if (attachedPhotos.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            attachedPhotos.forEach { uri ->
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Site attachment",
                                    modifier = Modifier.size(64.dp),
                                )
                            }
                        }
                    }

                    // Live Validation Warnings (Overlap / N-1 Layer Prerequisite / Range)
                    if (!validation.isValid) {
                        Surface(
                            color = Color(0xFFFEE2E2),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth().testTag("wir_validation_banner"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                validation.rangeError?.let { Text("• $it", color = StatusRejected) }
                                validation.resubmissionBoundsError?.let { Text("• $it", color = StatusRejected) }
                                validation.overlaps.forEach { ov ->
                                    Text(
                                        "• تداخل مع الطلب ${ov.conflictingReqNo} في ${StationUtils.formatStationRange(ov.overlapFromM, ov.overlapToM)}",
                                        color = StatusRejected,
                                    )
                                }
                                validation.prerequisiteGap?.let { gap ->
                                    Text(
                                        "• الطبقة السابقة (${gap.requiredLayer.arName}) غير معتمدة بالكامل في: ${gap.missingIntervals.joinToString(" ، ") { StationUtils.formatStationRange(it.fromM, it.toM) }}",
                                        color = StatusRejected,
                                    )
                                    TextButton(onClick = { enforcePrereq = false }) {
                                        Text("تجاوز استثنائي (بصلاحية المشرف)")
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onCreateWir(
                                roadCode,
                                company,
                                layer,
                                side,
                                fromM,
                                toM,
                                depthStr.toDoubleOrNull() ?: 0.25,
                                widthStr.toDoubleOrNull() ?: 10.0,
                                description,
                                true,
                                supersedesId,
                                attemptNo,
                                !enforcePrereq,
                            )
                            showCreateForm = false
                        },
                        enabled = validation.isValid && toM > fromM,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("wir_submit_button"),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "حفظ وإرسال للمراجعة" else "Save & Submit WIR")
                    }
                }
            } else if (selectedWirForReview != null) {
                WirReviewDetailView(
                    wir = selectedWirForReview!!,
                    relatedTests = soilTests.filter { it.wirId == selectedWirForReview!!.id || it.roadCode == selectedWirForReview!!.roadCode },
                    isAr = isAr,
                    onBack = { selectedWirForReview = null },
                    onSaveDecision = { segs, sc, cc ->
                        onDecideWir(selectedWirForReview!!, segs, sc, cc)
                        selectedWirForReview = null
                    },
                    onResubmitSegment = { seg ->
                        val parent = selectedWirForReview!!
                        roadCode = parent.roadCode
                        company = parent.companyId
                        layer = parent.layerCode
                        side = parent.element
                        fromStationStr = StationUtils.formatStationPlain(seg.fromM)
                        toStationStr = StationUtils.formatStationPlain(seg.toM)
                        supersedesId = parent.id
                        attemptNo = parent.attemptNo + 1
                        selectedWirForReview = null
                        showCreateForm = true
                    },
                    onWithdraw = {
                        onWithdrawWir(selectedWirForReview!!)
                        selectedWirForReview = null
                    },
                    onPrintPdf = {
                        val wir = selectedWirForReview!!
                        WirPdfPrinter.printWirSheet(
                            context,
                            wir,
                            soilTests.filter { it.wirId == wir.id || it.roadCode == wir.roadCode },
                        )
                    },
                    onShowQr = { qrModalWir = selectedWirForReview },
                )
            } else {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAr) "طلبات فحص الأعمال (WIR)" else "Work Inspection Requests (WIR)",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "ALL" to (if (isAr) "الكل (${wirs.size})" else "All"),
                            "PENDING" to (if (isAr) "جاري" else "Pending"),
                            "APPROVED" to (if (isAr) "معتمد" else "Approved"),
                            "PARTIAL" to (if (isAr) "جزئي" else "Partial"),
                            "REJECTED" to (if (isAr) "مرفوض" else "Rejected"),
                        ).forEach { (k, lbl) ->
                            FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(lbl) })
                        }
                    }
                }

                if (filteredWirs.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (isAr) "لا توجد طلبات فحص في هذا التصنيف حالياً. اضغط (+) لإنشاء طلب في أقل من دقيقة." else "No WIRs yet. Tap (+) to create one.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(filteredWirs, key = { it.id }) { wir ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedWirForReview = wir }
                                    .testTag("wir_card_${wir.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("${wir.reqNo} • ${wir.roadCode}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        WirOutcomeBadge(wir.overallOutcome, wir.status, language)
                                    }
                                    Text(
                                        text = "${wir.companyId} | ${wir.layerCode.arName} (${wir.element.arName}) | ${StationUtils.formatStationRange(wir.fromStationM, wir.toStationM)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (wir.attemptNo > 1) {
                                        Text(
                                            text = "إعادة تقديم (محاولة #${wir.attemptNo})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusPartial,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (qrModalWir != null) {
        val w = qrModalWir!!
        val hash = remember(w) { WirPdfPrinter.computeVerificationHash(w) }
        AlertDialog(
            onDismissRequest = { qrModalWir = null },
            title = { Text("التحقق الرقمي من طلب الفحص") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    QrMatrixPreview(seed = hash, modifier = Modifier.size(140.dp))
                    Text("Req No: ${w.reqNo}", fontWeight = FontWeight.Bold)
                    Text("SHA-256: $hash", style = MaterialTheme.typography.labelSmall)
                    Text("${w.roadCode} | ${StationUtils.formatStationRange(w.fromStationM, w.toStationM)}")
                    Text("الحالة: ${w.overallOutcome.arName}", color = StatusApproved, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                TextButton(onClick = { qrModalWir = null }) { Text("إغلاق") }
            },
        )
    }
}

@Composable
private fun WirReviewDetailView(
    wir: WirRecord,
    relatedTests: List<SoilTestRecord>,
    isAr: Boolean,
    onBack: () -> Unit,
    onSaveDecision: (List<WirSegment>, String, String) -> Unit,
    onResubmitSegment: (WirSegment) -> Unit,
    onWithdraw: () -> Unit,
    onPrintPdf: () -> Unit,
    onShowQr: () -> Unit,
) {
    val editableSegments = remember(wir.id) {
        mutableStateListOf<WirSegment>().apply {
            if (wir.segments.isNotEmpty()) {
                addAll(wir.segments)
            } else {
                add(WirSegment(wir.fromStationM, wir.toStationM, SegmentGrade.A))
            }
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
            TextButton(onClick = onBack) { Text(if (isAr) "→ رجوع" else "← Back") }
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

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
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
            }
        }

        // Split Segment Tool (A / B / C / D)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isAr) "تقييم وتقسيم القطاعات (A / B / C / D)" else "Segment Split & Grading", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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

                editableSegments.forEachIndexed { idx, seg ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "قطاع #${idx + 1}: ${StationUtils.formatStationRange(seg.fromM, seg.toM)} (${(seg.toM - seg.fromM).toInt()} م)",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SegmentGrade.entries.forEach { g ->
                                    FilterChip(
                                        selected = seg.grade == g,
                                        onClick = { editableSegments[idx] = seg.copy(grade = g) },
                                        label = { Text(g.code) },
                                    )
                                }
                            }
                            if (!seg.grade.countsAsApproved && wir.status == WirStatus.DECIDED) {
                                OutlinedButton(
                                    onClick = { onResubmitSegment(seg) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Filled.Replay, contentDescription = null)
                                    Text(if (isAr) " إعادة تقديم هذا القطاع" else " Resubmit Segment")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = surveyComments,
                    onValueChange = { surveyComments = it },
                    label = { Text(if (isAr) "ملاحظات المساحة" else "Survey Comments") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = consultantComments,
                    onValueChange = { consultantComments = it },
                    label = { Text(if (isAr) "ملاحظات الاستشاري" else "Consultant Comments") },
                    modifier = Modifier.fillMaxWidth(),
                )

                val previewOutcome = WirEngine.deriveOverallOutcome(editableSegments)
                Text(
                    text = "النتيجة المجمعة: ${previewOutcome.arName}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (previewOutcome == WirOutcome.APPROVED) StatusApproved else StatusPartial,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSaveDecision(editableSegments.toList(), surveyComments, consultantComments) },
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("wir_decide_button"),
                    ) {
                        Text(if (isAr) "اعتماد القرار" else "Save Decision")
                    }
                    if (wir.status != WirStatus.DECIDED && wir.status != WirStatus.WITHDRAWN) {
                        OutlinedButton(
                            onClick = onWithdraw,
                            modifier = Modifier.heightIn(min = 50.dp),
                        ) {
                            Text(if (isAr) "سحب" else "Withdraw")
                        }
                    }
                }
            }
        }

        if (relatedTests.isNotEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (isAr) "اختبارات الدمك المرتبطة (${relatedTests.size})" else "Related Soil Tests", style = MaterialTheme.typography.titleMedium)
                    relatedTests.take(5).forEach { t ->
                        Text(
                            text = "${t.testNo} | ${StationUtils.formatStation(t.stationM)} | ${t.compactionPct}% (${if (t.passed) "ناجح" else "راسب"})",
                            color = if (t.passed) StatusApproved else StatusRejected,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QrMatrixPreview(seed: String, modifier: Modifier = Modifier) {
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
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell),
                    )
                }
            }
        }
    }
}
