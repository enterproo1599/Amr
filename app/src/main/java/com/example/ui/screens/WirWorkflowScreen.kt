package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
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
import com.example.domain.SoilTestRecord
import com.example.domain.StationUtils
import com.example.domain.WirOutcome
import com.example.domain.WirRecord
import com.example.domain.WirSegment
import com.example.domain.WirStatus
import com.example.domain.WirValidationResult
import com.example.ui.components.WirOutcomeBadge
import com.example.ui.theme.LocalAlRifVisualConfig
import java.io.File
import java.io.FileOutputStream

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
    canCreate: Boolean = true,
    canDecide: Boolean = true,
    onValidateDraft: (String, LayerCode, RoadSide, Double, Double, String, Boolean) -> WirValidationResult,
    onCreateWir: (String, String, LayerCode, RoadSide, Double, Double, Double, Double, String, Boolean, String, Int, Boolean, List<String>) -> Unit,
    onDecideWir: (WirRecord, List<WirSegment>, String, String) -> Unit,
    onWithdrawWir: (WirRecord) -> Unit,
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.AR
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors

    var showCreateForm by remember(prefillRoadCode, prefillFromM) {
        mutableStateOf(prefillRoadCode != null && canCreate)
    }
    var selectedWirForReview by remember { mutableStateOf<WirRecord?>(null) }
    var qrModalWir by remember { mutableStateOf<WirRecord?>(null) }
    var printTargetWir by remember { mutableStateOf<WirRecord?>(null) }
    var statusFilter by remember { mutableStateOf("ALL") }

    var roadCode by remember(prefillRoadCode) { mutableStateOf(prefillRoadCode ?: roads.firstOrNull()?.code ?: "MR1") }
    var roadExpanded by remember { mutableStateOf(false) }
    var company by remember { mutableStateOf("الخليج") }
    var layer by remember { mutableStateOf(LayerCode.FORM) }
    var side by remember { mutableStateOf(RoadSide.BOTH) }
    var fromStationStr by remember(prefillFromM) { mutableStateOf(StationUtils.formatStationPlain(prefillFromM ?: 0.0)) }
    var toStationStr by remember(prefillToM) { mutableStateOf(StationUtils.formatStationPlain(prefillToM ?: 200.0)) }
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
        val saved = uris.mapNotNull { persistUriToInternalPhoto(context, it) }
        if (saved.isNotEmpty()) attachedPhotos = (attachedPhotos + saved).take(6)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview(),
    ) { bmp ->
        if (bmp != null) {
            persistBitmapToInternalPhoto(context, bmp)?.let { uri ->
                attachedPhotos = (attachedPhotos + uri).take(6)
            }
        }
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
            if (canCreate && !showCreateForm && selectedWirForReview == null) {
                FloatingActionButton(
                    onClick = {
                        supersedesId = ""
                        attemptNo = 1
                        showCreateForm = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("wir_new_fab"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "New WIR", tint = MaterialTheme.colorScheme.onPrimary)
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
            if (showCreateForm && canCreate) {
                BackHandler { showCreateForm = false }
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

                    ExposedDropdownMenuBox(expanded = roadExpanded, onExpandedChange = { roadExpanded = it }) {
                        OutlinedTextField(
                            value = roadCode,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isAr) "المحور / الطريق" else "Road Axis") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roadExpanded) },
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth().testTag("wir_road_dropdown"),
                        )
                        ExposedDropdownMenu(expanded = roadExpanded, onDismissRequest = { roadExpanded = false }) {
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
                            FilterChip(selected = layer == lyr, onClick = { layer = lyr }, label = { Text(if (isAr) lyr.arName else lyr.enName) })
                        }
                    }

                    Text(if (isAr) "الجانب:" else "Side:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RoadSide.entries.forEach { s ->
                            FilterChip(selected = side == s, onClick = { side = s }, label = { Text(if (isAr) s.arName else s.enName) })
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
                        OutlinedTextField(value = depthStr, onValueChange = { depthStr = it }, label = { Text(if (isAr) "السمك (م) DEFAULT" else "Depth (m)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = widthStr, onValueChange = { widthStr = it }, label = { Text(if (isAr) "العرض (م) DEFAULT" else "Width (m)") }, modifier = Modifier.weight(1f))
                    }

                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(if (isAr) "وصف الأعمال" else "Inspection Description") }, modifier = Modifier.fillMaxWidth())

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { runCatching { cameraLauncher.launch() } },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wir_camera_btn"),
                        ) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "التقاط بالكاميرا" else "Take Photo")
                        }
                        OutlinedButton(
                            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("wir_photo_picker_btn"),
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "المعرض (${attachedPhotos.size})" else "Gallery (${attachedPhotos.size})")
                        }
                    }
                    if (attachedPhotos.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(attachedPhotos) { uri ->
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Site attachment",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(68.dp).clip(RoundedCornerShape(8.dp)),
                                )
                            }
                        }
                    }

                    if (!validation.isValid) {
                        Surface(
                            color = semantic.rejectedBg,
                            border = BorderStroke(1.dp, semantic.rejectedFg),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth().testTag("wir_validation_banner"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                validation.rangeError?.let { Text("• $it", color = semantic.rejectedFg) }
                                validation.resubmissionBoundsError?.let { Text("• $it", color = semantic.rejectedFg) }
                                validation.overlaps.forEach { ov ->
                                    Text("• تداخل مع الطلب ${ov.conflictingReqNo} في ${StationUtils.formatStationRange(ov.overlapFromM, ov.overlapToM)}", color = semantic.rejectedFg)
                                }
                                validation.prerequisiteGap?.let { gap ->
                                    Text("• الطبقة السابقة (${gap.requiredLayer.arName}) غير معتمدة بالكامل في: ${gap.missingIntervals.joinToString(" ، ") { StationUtils.formatStationRange(it.fromM, it.toM) }}", color = semantic.rejectedFg)
                                    TextButton(onClick = { enforcePrereq = false }) { Text("تجاوز استثنائي (بصلاحية المشرف)") }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onCreateWir(
                                roadCode, company, layer, side, fromM, toM,
                                depthStr.toDoubleOrNull() ?: 0.25, widthStr.toDoubleOrNull() ?: 10.0,
                                description, true, supersedesId, attemptNo, !enforcePrereq,
                                attachedPhotos.map { it.toString() },
                            )
                            attachedPhotos = emptyList()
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
                BackHandler { selectedWirForReview = null }
                WirReviewDetailView(
                    wir = selectedWirForReview!!,
                    relatedTests = soilTests.filter { it.wirId == selectedWirForReview!!.id || it.roadCode == selectedWirForReview!!.roadCode },
                    isAr = isAr,
                    canDecide = canDecide,
                    canResubmit = canCreate,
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
                    onPrintPdf = { printTargetWir = selectedWirForReview },
                    onShowQr = { qrModalWir = selectedWirForReview },
                )
            } else {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "طلبات فحص الأعمال (WIR)" else "Work Inspection Requests (WIR)", style = MaterialTheme.typography.titleLarge)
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
                            text = if (isAr) "لا توجد طلبات فحص في هذا التصنيف حالياً." else "No WIRs yet.",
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
                                border = visualConfig.cardBorder(),
                                modifier = Modifier.fillMaxWidth().clickable { selectedWirForReview = wir }.testTag("wir_card_${wir.id}"),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${wir.reqNo} • ${wir.roadCode}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        WirOutcomeBadge(wir.overallOutcome, wir.status, language)
                                    }
                                    Text(
                                        text = "${wir.companyId} | ${wir.layerCode.arName} (${wir.element.arName}) | ${StationUtils.formatStationRange(wir.fromStationM, wir.toStationM)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (wir.attemptNo > 1) {
                                        Text("إعادة تقديم (محاولة #${wir.attemptNo})", style = MaterialTheme.typography.labelSmall, color = semantic.partialFg)
                                    }
                                    if (wir.photoUris.isNotEmpty()) {
                                        Text(
                                            text = if (isAr) "📷 ${wir.photoUris.size} صورة مرفقة" else "📷 ${wir.photoUris.size} photo(s)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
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

    if (printTargetWir != null) {
        val target = printTargetWir!!
        DirectPrintOptionsDialog(
            isAr = isAr,
            onDismiss = { printTargetWir = null },
            onPrint = { opts ->
                printTargetWir = null
                WirPdfPrinter.printWirSheet(
                    context = context,
                    wir = target,
                    relatedTests = soilTests.filter { it.wirId == target.id || it.roadCode == target.roadCode },
                    options = opts,
                )
            },
        )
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
                    Text("الحالة: ${w.overallOutcome.arName}", color = semantic.approvedFg, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = { TextButton(onClick = { qrModalWir = null }) { Text("إغلاق") } },
        )
    }
}

private fun persistBitmapToInternalPhoto(context: Context, bmp: Bitmap): Uri? = runCatching {
    val dir = File(context.filesDir, "wir_photos").apply { mkdirs() }
    val out = File(dir, "cam_${System.currentTimeMillis()}.jpg")
    FileOutputStream(out).use { fos ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
    }
    Uri.fromFile(out)
}.getOrNull()

private fun persistUriToInternalPhoto(context: Context, uri: Uri): Uri? = runCatching {
    val dir = File(context.filesDir, "wir_photos").apply { mkdirs() }
    val out = File(dir, "gal_${System.currentTimeMillis()}_${uri.hashCode()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(out).use { output -> input.copyTo(output) }
    } ?: return@runCatching null
    Uri.fromFile(out)
}.getOrNull()
