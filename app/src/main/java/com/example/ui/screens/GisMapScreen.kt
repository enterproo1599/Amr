package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.EditRoad
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.domain.AppLanguage
import com.example.domain.GeoProjection
import com.example.domain.IngestionParsers
import com.example.domain.LayerCode
import com.example.domain.RoadAxis
import com.example.domain.RoadProgressSummary
import com.example.domain.SnapResult
import com.example.domain.StationUtils
import com.example.ui.theme.LocalAlRifVisualConfig
import com.google.android.gms.location.LocationServices
import kotlin.math.hypot

enum class MapColorMode(val arName: String, val enName: String) {
    STATUS("حالة التنفيذ", "Progress Status"),
    LAYER("حسب الطبقة", "By Layer"),
    COMPANY("حسب الشركة", "By Company"),
}

@SuppressLint("MissingPermission")
@Composable
fun GisMapScreen(
    roads: List<RoadAxis>,
    progressMap: Map<String, RoadProgressSummary>,
    selectedRoadCode: String?,
    gpsSnap: SnapResult?,
    language: AppLanguage,
    canCreateWir: Boolean = true,
    canImportGis: Boolean = true,
    onSelectRoad: (String?) -> Unit,
    onGpsFix: (Double, Double) -> Unit,
    onImportKmlOrKmz: (String, ByteArray) -> Unit = { _, _ -> },
    onImportDxf: (String) -> Unit = {},
    onUpsertRoad: (RoadAxis) -> Unit = {},
    onOpenCreateWirForRoad: (String, Double, Double) -> Unit,
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.AR
    val visualConfig = LocalAlRifVisualConfig.current
    val isSunlight = visualConfig.isSunlight

    var colorMode by remember { mutableStateOf(MapColorMode.STATUS) }
    var activeLayer by remember { mutableStateOf(LayerCode.FORM) }
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var locationMessage by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showCadDialog by remember { mutableStateOf(false) }

    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    fun fetchLastLocation() {
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                onGpsFix(loc.latitude, loc.longitude)
            } else {
                locationMessage = if (isAr) "تعذر تحديد موقع GPS حالياً — تأكد من تفعيل الموقع" else "No GPS fix available"
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) fetchLastLocation()
        else locationMessage = if (isAr) "تم رفض إذن الموقع — يمكنك فحص المحاور يدوياً" else "Location permission denied"
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val fileName = uri.lastPathSegment ?: "import.kmz"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
            if (fileName.endsWith(".dxf", ignoreCase = true)) {
                onImportDxf(bytes.toString(Charsets.UTF_8))
            } else {
                onImportKmlOrKmz(fileName, bytes)
            }
        }
    }

    val exportKmzLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.google-earth.kmz"),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val kmzBytes = IngestionParsers.exportRoadsToKmzBytes(roads, progressMap)
            context.contentResolver.openOutputStream(uri)?.use { it.write(kmzBytes) }
            locationMessage = if (isAr) "تم تصدير ملف KMZ بنجاح" else "KMZ exported"
        }
    }

    val filteredRoads = remember(roads, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) roads
        else roads.filter { it.code.contains(q, ignoreCase = true) || it.primaryCompany.contains(q, ignoreCase = true) }
    }

    val bounds = remember(roads) {
        var minLon = 29.87; var maxLon = 29.98; var minLat = 28.19; var maxLat = 28.285
        val allPts = roads.flatMap { it.parts }.flatMap { it.points }
        if (allPts.isNotEmpty()) {
            minLon = allPts.minOf { it.lon }; maxLon = allPts.maxOf { it.lon }
            minLat = allPts.minOf { it.lat }; maxLat = allPts.maxOf { it.lat }
        }
        listOf(minLon, maxLon, minLat, maxLat)
    }

    val textMeasurer = rememberTextMeasurer()
    val selectedRoad = roads.firstOrNull { it.code == selectedRoadCode }
    val selectedProgress = selectedRoad?.let { progressMap[it.code] }

    val canvasBg = if (isSunlight) Color.White else Color(0xFF0E1726)
    val gridColor = if (isSunlight) Color(0xFFCBD5E1) else Color(0xFF1E293B)

    Box(modifier = Modifier.fillMaxSize().background(canvasBg)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gis_map_canvas")
                .pointerInput(roads) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(0.8f, 8.0f)
                        panOffset += pan
                    }
                }
                .pointerInput(filteredRoads, scale, panOffset) {
                    detectTapGestures { tap ->
                        val (minLon, maxLon, minLat, maxLat) = bounds
                        val pad = 48f
                        val baseScale = minOf(
                            (size.width - pad * 2) / (maxLon - minLon).coerceAtLeast(1e-5).toFloat(),
                            (size.height - pad * 2) / (maxLat - minLat).coerceAtLeast(1e-5).toFloat(),
                        )
                        fun toScreen(lon: Double, lat: Double): Offset {
                            val bx = pad + ((lon - minLon).toFloat() * baseScale)
                            val by = size.height - pad - ((lat - minLat).toFloat() * baseScale)
                            return Offset(
                                x = size.width / 2f + (bx - size.width / 2f) * scale + panOffset.x,
                                y = size.height / 2f + (by - size.height / 2f) * scale + panOffset.y,
                            )
                        }
                        var hitCode: String? = null
                        var bestDist = 42f
                        for (road in filteredRoads) {
                            for (part in road.parts) {
                                for (i in 0 until part.points.lastIndex) {
                                    val d = distPointToSegment(
                                        tap,
                                        toScreen(part.points[i].lon, part.points[i].lat),
                                        toScreen(part.points[i + 1].lon, part.points[i + 1].lat),
                                    )
                                    if (d < bestDist) {
                                        bestDist = d
                                        hitCode = road.code
                                    }
                                }
                            }
                        }
                        onSelectRoad(hitCode)
                    }
                },
        ) {
            val (minLon, maxLon, minLat, maxLat) = bounds
            val pad = 48f
            val baseScale = minOf(
                (size.width - pad * 2) / (maxLon - minLon).coerceAtLeast(1e-5).toFloat(),
                (size.height - pad * 2) / (maxLat - minLat).coerceAtLeast(1e-5).toFloat(),
            )
            fun toScreen(lon: Double, lat: Double): Offset {
                val bx = pad + ((lon - minLon).toFloat() * baseScale)
                val by = size.height - pad - ((lat - minLat).toFloat() * baseScale)
                return Offset(
                    x = size.width / 2f + (bx - size.width / 2f) * scale + panOffset.x,
                    y = size.height / 2f + (by - size.height / 2f) * scale + panOffset.y,
                )
            }

            var gx = 0f
            while (gx < size.width) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f); gx += 100f
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f); gy += 100f
            }

            for (road in filteredRoads) {
                val prog = progressMap[road.code]
                val isSelected = road.code == selectedRoadCode
                val pct = when (activeLayer) {
                    LayerCode.FORM -> prog?.formPct ?: 0.0
                    LayerCode.G1 -> prog?.g1Pct ?: 0.0
                    LayerCode.G2 -> prog?.g2Pct ?: 0.0
                    else -> prog?.formPct ?: 0.0
                }
                val baseColor = when (colorMode) {
                    MapColorMode.COMPANY -> companyColor(road.primaryCompany, isSunlight)
                    MapColorMode.LAYER, MapColorMode.STATUS -> when {
                        isSunlight && pct >= 99.0 -> Color(0xFF065F46)
                        isSunlight && pct >= 40.0 -> Color(0xFF92400E)
                        isSunlight && pct > 0.0 -> Color(0xFF003399)
                        isSunlight -> Color(0xFF334155)
                        pct >= 99.0 -> Color(0xFF22C55E)
                        pct >= 40.0 -> Color(0xFFF59E0B)
                        pct > 0.0 -> Color(0xFF38BDF8)
                        else -> Color(0xFF64748B)
                    }
                }

                for (part in road.parts) {
                    for (i in 0 until part.points.lastIndex) {
                        drawLine(
                            color = if (isSelected) (if (isSunlight) Color.Black else Color.White) else baseColor.copy(alpha = 0.45f),
                            start = toScreen(part.points[i].lon, part.points[i].lat),
                            end = toScreen(part.points[i + 1].lon, part.points[i + 1].lat),
                            strokeWidth = if (isSelected) 12f else 5f,
                            cap = StrokeCap.Round,
                            pathEffect = if (!isSelected) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
                        )
                    }
                }

                val intervals = when (activeLayer) {
                    LayerCode.G1 -> prog?.g1Intervals.orEmpty()
                    LayerCode.G2 -> prog?.g2Intervals.orEmpty()
                    else -> prog?.formIntervals.orEmpty()
                }
                for (cov in intervals) {
                    for (pts in GeoProjection.interpolateSegment(road, cov.fromM, cov.toM)) {
                        for (i in 0 until pts.lastIndex) {
                            drawLine(
                                color = if (isSelected) (if (isSunlight) Color(0xFF003399) else Color(0xFF4ADE80)) else baseColor,
                                start = toScreen(pts[i].lon, pts[i].lat),
                                end = toScreen(pts[i + 1].lon, pts[i + 1].lat),
                                strokeWidth = if (isSelected) 9f else 6f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }

                // Geometric status marker alongside label (accessibility: not color-only)
                val firstPt = road.parts.firstOrNull()?.points?.firstOrNull()
                val lastPt = road.parts.lastOrNull()?.points?.lastOrNull()
                if (firstPt != null && lastPt != null && (scale >= 1.15f || road.code.startsWith("MR") || isSelected)) {
                    val midScreen = toScreen((firstPt.lon + lastPt.lon) / 2.0, (firstPt.lat + lastPt.lat) / 2.0)
                    if (midScreen.x in 0f..size.width && midScreen.y in 0f..size.height) {
                        drawStatusShapeMarker(midScreen - Offset(10f, 0f), pct, baseColor)
                        drawRoadLabel(textMeasurer, road.code, midScreen, isSelected, isSunlight)
                    }
                }
            }

            if (gpsSnap != null) {
                val p = toScreen(gpsSnap.projectedPoint.lon, gpsSnap.projectedPoint.lat)
                drawCircle(color = Color(0xFFDC2626), radius = 14f, center = p)
                drawCircle(color = Color.White, radius = 6f, center = p)
            }
        }

        // Top Control Overlay (Search + Filters + KMZ Import/Export)
        Column(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (isSunlight) 0.98f else 0.92f),
                shape = MaterialTheme.shapes.medium,
                border = visualConfig.cardBorder(),
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(if (isAr) "بحث محور (MR1 / SR2) أو شركة" else "Search road / company", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(),
                            modifier = Modifier.weight(1f).testTag("map_search_input"),
                        )
                        if (canImportGis) {
                            IconButton(
                                onClick = { importFileLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.size(48.dp).testTag("map_import_kmz_btn"),
                            ) {
                                Icon(Icons.Filled.FileUpload, contentDescription = if (isAr) "استيراد KMZ/DXF" else "Import KMZ/DXF")
                            }
                            IconButton(
                                onClick = { showCadDialog = true },
                                modifier = Modifier.size(48.dp).testTag("map_cad_editor_btn"),
                            ) {
                                Icon(Icons.Filled.EditRoad, contentDescription = if (isAr) "تعديل مسار CAD" else "Edit CAD Road")
                            }
                        }
                        IconButton(
                            onClick = { exportKmzLauncher.launch("al_rif_minya_roads.kmz") },
                            modifier = Modifier.size(48.dp).testTag("map_export_kmz_btn"),
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = if (isAr) "تصدير KMZ" else "Export KMZ")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        MapColorMode.entries.forEach { mode ->
                            FilterChip(
                                selected = colorMode == mode,
                                onClick = { colorMode = mode },
                                label = { Text(if (isAr) mode.arName else mode.enName, fontSize = 11.sp) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(LayerCode.FORM, LayerCode.G1, LayerCode.G2).forEach { lyr ->
                            FilterChip(
                                selected = activeLayer == lyr,
                                onClick = { activeLayer = lyr },
                                label = { Text(if (isAr) lyr.arName else lyr.enName, fontSize = 11.sp) },
                            )
                        }
                    }
                }
            }
            if (locationMessage != null) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = locationMessage!!,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Right-side Zoom + GPS controls
        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallFloatingActionButton(
                onClick = { scale = (scale * 1.35f).coerceAtMost(8f) },
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(48.dp).testTag("map_zoom_in"),
            ) { Icon(Icons.Filled.Add, contentDescription = "Zoom In") }
            SmallFloatingActionButton(
                onClick = { scale = (scale / 1.35f).coerceAtLeast(0.8f) },
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(48.dp).testTag("map_zoom_out"),
            ) { Icon(Icons.Filled.Remove, contentDescription = "Zoom Out") }
            SmallFloatingActionButton(
                onClick = { scale = 1f; panOffset = Offset.Zero },
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(48.dp).testTag("map_reset_view"),
            ) { Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset View") }
            FloatingActionButton(
                onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                    if (fine == PackageManager.PERMISSION_GRANTED) fetchLastLocation()
                    else permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(52.dp).testTag("map_gps_button"),
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = "My GPS Station", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }

        if (selectedRoad != null && selectedProgress != null) {
            Card(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = visualConfig.cardBorder(),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().testTag("map_selected_road_sheet"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${selectedRoad.code} — ${selectedRoad.primaryCompany.ifBlank { "مشترك" }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("الطول التصميمي: ${selectedRoad.lengthM.toInt()} م | ${StationUtils.formatStationRange(selectedRoad.startM, selectedRoad.endM)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = {
                                val kml = IngestionParsers.exportRoadsToKml(listOf(selectedRoad), progressMap)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, kml) }
                                context.startActivity(Intent.createChooser(sendIntent, "مشاركة KML"))
                            },
                            modifier = Modifier.size(48.dp),
                        ) { Icon(Icons.Filled.Share, contentDescription = "Share KML") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatPill("فرمة", "${selectedProgress.formPct.toInt()}%")
                        StatPill("أولى", "${selectedProgress.g1Pct.toInt()}%")
                        StatPill("ثانية", "${selectedProgress.g2Pct.toInt()}%")
                    }
                    val rem = when (activeLayer) {
                        LayerCode.G1 -> selectedProgress.g1Remaining
                        LayerCode.G2 -> selectedProgress.g2Remaining
                        else -> selectedProgress.formRemaining
                    }
                    Text(
                        text = if (rem.isNotEmpty()) "متبقي (${activeLayer.arName}): ${rem.take(3).joinToString(" ، ") { StationUtils.formatStationRange(it.fromM, it.toM) }}" else "مكتمل بالكامل لطبقة ${activeLayer.arName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (rem.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                    if (canCreateWir) {
                        val nextInterval = rem.firstOrNull()
                        Button(
                            onClick = {
                                onOpenCreateWirForRoad(
                                    selectedRoad.code,
                                    nextInterval?.fromM ?: selectedRoad.startM,
                                    nextInterval?.toM ?: minOf(selectedRoad.endM, selectedRoad.startM + 200.0),
                                )
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("map_create_wir_button"),
                        ) {
                            Icon(Icons.Filled.AddTask, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "إنشاء WIR على هذا المحور" else "Create WIR")
                        }
                    }
                }
            }
        }
        if (showCadDialog) {
            CadRoadEditorDialog(
                initialRoad = selectedRoad,
                isAr = isAr,
                onDismiss = { showCadDialog = false },
                onSaveRoad = { edited ->
                    onUpsertRoad(edited)
                    onSelectRoad(edited.code)
                    showCadDialog = false
                },
            )
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
        Text("$label: ${StationUtils.bidiIsolate(value)}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

private fun companyColor(company: String, isSunlight: Boolean): Color = when {
    company.contains("الخليج") -> if (isSunlight) Color(0xFF003399) else Color(0xFF38BDF8)
    company.contains("الأندلس") -> if (isSunlight) Color(0xFF065F46) else Color(0xFF4ADE80)
    company.contains("الفرماوي") -> if (isSunlight) Color(0xFF92400E) else Color(0xFFFBBF24)
    company.contains("ناشيونال") -> if (isSunlight) Color(0xFF5B21B6) else Color(0xFFA78BFA)
    company.contains("فادماك") -> if (isSunlight) Color(0xFF991B1B) else Color(0xFFFB7185)
    else -> if (isSunlight) Color(0xFF1E293B) else Color(0xFF94A3B8)
}

private fun distPointToSegment(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x; val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 1e-4f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
}

private fun DrawScope.drawStatusShapeMarker(center: Offset, pct: Double, color: Color) {
    when {
        pct >= 99.0 -> drawCircle(color = color, radius = 5f, center = center)
        pct >= 40.0 -> {
            val d = Path().apply {
                moveTo(center.x, center.y - 6f); lineTo(center.x + 6f, center.y)
                lineTo(center.x, center.y + 6f); lineTo(center.x - 6f, center.y); close()
            }
            drawPath(d, color = color)
        }
        else -> {
            val t = Path().apply {
                moveTo(center.x, center.y - 6f); lineTo(center.x + 5f, center.y + 4f)
                lineTo(center.x - 5f, center.y + 4f); close()
            }
            drawPath(t, color = color)
        }
    }
}

private fun DrawScope.drawRoadLabel(measurer: TextMeasurer, text: String, pos: Offset, highlighted: Boolean, isSunlight: Boolean) {
    val layout = measurer.measure(
        text = text,
        style = TextStyle(
            color = if (highlighted) Color(0xFF0B1220) else if (isSunlight) Color.Black else Color.White,
            fontSize = if (highlighted) 11.sp else 9.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
    if (highlighted) {
        drawRoundRect(
            color = Color(0xFFFBBF24),
            topLeft = Offset(pos.x - 4f, pos.y - 2f),
            size = androidx.compose.ui.geometry.Size(layout.size.width + 8f, layout.size.height + 4f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
        )
    }
    drawText(layout, topLeft = pos)
}
