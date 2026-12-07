package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.EditRoad
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.GeoProjection
import com.example.domain.IngestionParsers
import com.example.domain.IntervalCoverage
import com.example.domain.RoadAxis
import com.example.domain.RoadProgressSummary
import com.example.domain.StationSheetRow
import com.example.domain.StationUtils
import com.example.ui.components.LayerProgressRow
import com.example.ui.theme.LocalAlRifVisualConfig

@Composable
fun RoadsAndStationsScreen(
    roads: List<RoadAxis>,
    progressMap: Map<String, RoadProgressSummary>,
    stationRows: List<StationSheetRow>,
    language: AppLanguage,
    canEditCad: Boolean = false,
    onCreateWirOnInterval: (String, Double, Double) -> Unit,
    onImportStationSheetCsv: (String) -> Unit,
    onUpsertRoad: (RoadAxis) -> Unit = {},
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.AR
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }
    var expandedRoadCode by remember { mutableStateOf<String?>(null) }
    var showStationSheetDialog by remember { mutableStateOf(false) }
    var cadEditTarget by remember { mutableStateOf<RoadAxis?>(null) }
    var showNewCadDialog by remember { mutableStateOf(false) }
    var stationCsvDraft by remember {
        mutableStateOf(
            "road,station,easting,northing,design_elev,measured_elev\nMR1,0+000,194210.5,3126100.2,48.120,48.132\nMR1,0+020,194230.5,3126100.4,48.140,48.169",
        )
    }

    val exportDxfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/dxf"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val dxf = IngestionParsers.exportRoadsToDxf(roads)
            context.contentResolver.openOutputStream(uri)?.use { it.write(dxf.toByteArray(Charsets.UTF_8)) }
        }
    }

    val filteredRoads = remember(roads, query, filterMode, progressMap) {
        val normQ = StationUtils.normalizeArabic(query)
        roads.filter { road ->
            val prog = progressMap[road.code]
            val matchesFilter = when (filterMode) {
                "MR" -> road.code.startsWith("MR") && !road.code.contains("LINK")
                "SR" -> road.code.startsWith("SR") && !road.code.contains("LINK")
                "LINK" -> road.code.contains("LINK")
                "REMAINING" -> (prog?.formRemaining?.isNotEmpty() == true)
                "OVER100" -> prog?.over100Flag == true
                else -> true
            }
            val matchesQuery = normQ.isBlank() ||
                StationUtils.normalizeArabic(road.code).contains(normQ) ||
                StationUtils.normalizeArabic(road.primaryCompany).contains(normQ)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isAr) "المحاور والمحطات (${filteredRoads.size})" else "Roads & Stations (${filteredRoads.size})",
                    style = MaterialTheme.typography.titleLarge,
                )
                OutlinedButton(
                    onClick = { showStationSheetDialog = !showStationSheetDialog },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("toggle_station_sheet_btn"),
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Text(if (isAr) " شيت المحطات" else " Station Sheet")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(if (isAr) "بحث بكود الطريق أو اسم الشركة..." else "Search road or company...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("roads_search_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val chips = listOf(
                    "ALL" to (if (isAr) "الكل" else "All"),
                    "MR" to "MR",
                    "SR" to "SR",
                    "LINK" to "Links",
                    "REMAINING" to (if (isAr) "متبقي" else "Remaining"),
                    "OVER100" to ">100%",
                )
                chips.forEach { (key, label) ->
                    FilterChip(
                        selected = filterMode == key,
                        onClick = { filterMode = key },
                        label = { Text(label) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { exportDxfLauncher.launch("al_rif_corridors.dxf") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("roads_export_dxf_btn"),
                ) {
                    Icon(Icons.Filled.FileDownload, contentDescription = null)
                    Text(if (isAr) " تصدير DXF" else " Export DXF")
                }
                if (canEditCad) {
                    OutlinedButton(
                        onClick = { showNewCadDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("roads_new_cad_btn"),
                    ) {
                        Icon(Icons.Filled.AddRoad, contentDescription = null)
                        Text(if (isAr) " + محور CAD" else " + CAD Axis")
                    }
                }
            }

            if (showStationSheetDialog) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = visualConfig.cardBorder(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isAr) "استيراد شيت المساحة (CSV) — فحص سماحية المنسوب ±20 مم (DEFAULT)" else "Station Sheet CSV Import",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        OutlinedTextField(
                            value = stationCsvDraft,
                            onValueChange = { stationCsvDraft = it },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { onImportStationSheetCsv(stationCsvDraft) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text(if (isAr) "تحليل وحفظ نقاط المساحة" else "Parse & Save Station Rows")
                        }
                        if (stationRows.isNotEmpty()) {
                            stationRows.take(5).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("${row.roadCode} ${StationUtils.formatStation(row.stationM)}")
                                    val deltaStr = row.deltaElevMm?.let { String.format("%+.1f mm", it) } ?: "-"
                                    Text(
                                        text = if (row.withinTolerance) "✓ $deltaStr" else "⚠ $deltaStr",
                                        color = if (row.withinTolerance) semantic.approvedFg else semantic.rejectedFg,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(filteredRoads, key = { it.code }) { road ->
                val prog = progressMap[road.code]
                val isExpanded = expandedRoadCode == road.code
                val recon = remember(road) { GeoProjection.reconcileLength(road) }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = visualConfig.cardBorder(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandedRoadCode = if (isExpanded) null else road.code }
                        .testTag("road_card_${road.code}"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${road.code} — ${road.primaryCompany.ifBlank { "مشترك" }}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${StationUtils.formatStationRange(road.startM, road.endM)} (${road.lengthM.toInt()} م)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (prog?.over100Flag == true) {
                                    Surface(
                                        color = semantic.partialBg,
                                        border = BorderStroke(1.dp, semantic.partialFg.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
                                            Icon(Icons.Filled.Warning, contentDescription = null, tint = semantic.partialFg)
                                            Text(">100%", color = semantic.partialFg, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = StationUtils.bidiIsolate("${prog?.formPct?.toInt() ?: 0}%"),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        // Visual Station Strip for Forma, G1, G2
                        if (prog != null) {
                            StationStripBar(
                                label = "فرمة",
                                startM = road.startM,
                                endM = road.endM,
                                covered = prog.formIntervals,
                                fillColor = semantic.layerForm,
                                trackColor = semantic.trackBg,
                            )
                            StationStripBar(
                                label = "أولى",
                                startM = road.startM,
                                endM = road.endM,
                                covered = prog.g1Intervals,
                                fillColor = semantic.layerG1,
                                trackColor = semantic.trackBg,
                            )
                            StationStripBar(
                                label = "ثانية",
                                startM = road.startM,
                                endM = road.endM,
                                covered = prog.g2Intervals,
                                fillColor = semantic.layerG2,
                                trackColor = semantic.trackBg,
                            )
                        }

                        if (isExpanded && prog != null) {
                            Spacer(Modifier.height(4.dp))
                            LayerProgressRow("فرمة", prog.formPct, "${prog.formCoveredM.toInt()} / ${road.lengthM.toInt()} م", semantic.layerForm)
                            LayerProgressRow("زلطية 1", prog.g1Pct, "${prog.g1CoveredM.toInt()} / ${road.lengthM.toInt()} م", semantic.layerG1)
                            LayerProgressRow("زلطية 2", prog.g2Pct, "${prog.g2CoveredM.toInt()} / ${road.lengthM.toInt()} م", semantic.layerG2)

                            Text(
                                text = "مطابقة الطول الهندسي (GIS vs Design): فرق ${String.format("%.1f", recon.deltaM)} م (${String.format("%.2f%%", recon.deltaPct)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (recon.withinTolerance) semantic.approvedFg else semantic.partialFg,
                            )

                            if (canEditCad) {
                                OutlinedButton(
                                    onClick = { cadEditTarget = road },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Filled.EditRoad, contentDescription = null)
                                    Text(if (isAr) " تعديل بيانات وإحداثيات المسار (CAD)" else " Edit CAD Corridor")
                                }
                            }

                            if (prog.formRemaining.isNotEmpty()) {
                                Text("القطاعات المتبقية (فرمة):", style = MaterialTheme.typography.labelLarge, color = semantic.rejectedFg)
                                prog.formRemaining.forEach { rem ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${StationUtils.formatStationRange(rem.fromM, rem.toM)} (${(rem.toM - rem.fromM).toInt()} م)",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        OutlinedButton(
                                            onClick = { onCreateWirOnInterval(road.code, rem.fromM, rem.toM) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Icon(Icons.Filled.AddTask, contentDescription = null)
                                            Text(" طلب WIR")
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

    if (showNewCadDialog || cadEditTarget != null) {
        CadRoadEditorDialog(
            initialRoad = cadEditTarget,
            isAr = isAr,
            onDismiss = {
                showNewCadDialog = false
                cadEditTarget = null
            },
            onSaveRoad = { edited ->
                onUpsertRoad(edited)
                showNewCadDialog = false
                cadEditTarget = null
            },
        )
    }
}

@Composable
private fun StationStripBar(
    label: String,
    startM: Double,
    endM: Double,
    covered: List<IntervalCoverage>,
    fillColor: Color,
    trackColor: Color,
) {
    val span = (endM - startM).coerceAtLeast(1.0).toFloat()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.16f),
        )
        Canvas(
            modifier = Modifier
                .weight(0.84f)
                .height(10.dp),
        ) {
            drawRect(color = trackColor, size = size)
            for (cov in covered) {
                val leftFrac = ((cov.fromM - startM).toFloat() / span).coerceIn(0f, 1f)
                val rightFrac = ((cov.toM - startM).toFloat() / span).coerceIn(0f, 1f)
                val w = (rightFrac - leftFrac) * size.width
                if (w > 0f) {
                    drawRect(
                        color = fillColor,
                        topLeft = Offset(leftFrac * size.width, 0f),
                        size = Size(w, size.height),
                    )
                }
            }
        }
    }
}
