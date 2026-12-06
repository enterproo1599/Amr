package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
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
import com.google.android.gms.location.LocationServices
import kotlin.math.abs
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
    onSelectRoad: (String?) -> Unit,
    onGpsFix: (Double, Double) -> Unit,
    onOpenCreateWirForRoad: (String, Double, Double) -> Unit,
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.AR
    var colorMode by remember { mutableStateOf(MapColorMode.STATUS) }
    var activeLayer by remember { mutableStateOf(LayerCode.FORM) }
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var locationMessage by remember { mutableStateOf<String?>(null) }

    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    fun fetchLastLocation() {
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) {
                onGpsFix(loc.latitude, loc.longitude)
            } else {
                // Minya corridor center fallback notice when GPS has no cached fix
                locationMessage = if (isAr) "تعذر تحديد موقع GPS حالياً — تأكد من تفعيل الموقع" else "No GPS fix available"
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchLastLocation()
        } else {
            locationMessage = if (isAr) "تم رفض إذن الموقع — يمكنك فحص المحاور يدوياً على الخريطة" else "Location permission denied"
        }
    }

    // Compute geographic bounds of all 46 Minya roads
    val bounds = remember(roads) {
        var minLon = 29.87
        var maxLon = 29.98
        var minLat = 28.19
        var maxLat = 28.285
        if (roads.isNotEmpty()) {
            val allPts = roads.flatMap { it.parts }.flatMap { it.points }
            if (allPts.isNotEmpty()) {
                minLon = allPts.minOf { it.lon }
                maxLon = allPts.maxOf { it.lon }
                minLat = allPts.minOf { it.lat }
                maxLat = allPts.maxOf { it.lat }
            }
        }
        listOf(minLon, maxLon, minLat, maxLat)
    }

    val textMeasurer = rememberTextMeasurer()
    val selectedRoad = roads.firstOrNull { it.code == selectedRoadCode }
    val selectedProgress = selectedRoad?.let { progressMap[it.code] }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1726)),
    ) {
        // Interactive GIS Vector Canvas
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
                .pointerInput(roads, scale, panOffset) {
                    detectTapGestures { tap ->
                        val minLon = bounds[0]
                        val maxLon = bounds[1]
                        val minLat = bounds[2]
                        val maxLat = bounds[3]
                        val pad = 48f
                        val drawW = size.width - pad * 2
                        val drawH = size.height - pad * 2
                        val lonSpan = (maxLon - minLon).coerceAtLeast(1e-5)
                        val latSpan = (maxLat - minLat).coerceAtLeast(1e-5)
                        val baseScale = minOf(drawW / lonSpan.toFloat(), drawH / latSpan.toFloat())
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f

                        fun toScreen(lon: Double, lat: Double): Offset {
                            val bx = pad + ((lon - minLon).toFloat() * baseScale)
                            val by = size.height - pad - ((lat - minLat).toFloat() * baseScale)
                            return Offset(
                                x = centerX + (bx - centerX) * scale + panOffset.x,
                                y = centerY + (by - centerY) * scale + panOffset.y,
                            )
                        }

                        var hitCode: String? = null
                        var bestDist = 36f
                        for (road in roads) {
                            for (part in road.parts) {
                                for (i in 0 until part.points.lastIndex) {
                                    val a = toScreen(part.points[i].lon, part.points[i].lat)
                                    val b = toScreen(part.points[i + 1].lon, part.points[i + 1].lat)
                                    val d = distPointToSegment(tap, a, b)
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
            val minLon = bounds[0]
            val maxLon = bounds[1]
            val minLat = bounds[2]
            val maxLat = bounds[3]
            val pad = 48f
            val drawW = size.width - pad * 2
            val drawH = size.height - pad * 2
            val lonSpan = (maxLon - minLon).coerceAtLeast(1e-5)
            val latSpan = (maxLat - minLat).coerceAtLeast(1e-5)
            val baseScale = minOf(drawW / lonSpan.toFloat(), drawH / latSpan.toFloat())
            val centerX = size.width / 2f
            val centerY = size.height / 2f

            fun toScreen(lon: Double, lat: Double): Offset {
                val bx = pad + ((lon - minLon).toFloat() * baseScale)
                val by = size.height - pad - ((lat - minLat).toFloat() * baseScale)
                return Offset(
                    x = centerX + (bx - centerX) * scale + panOffset.x,
                    y = centerY + (by - centerY) * scale + panOffset.y,
                )
            }

            // Subtle coordinate grid
            val gridColor = Color(0xFF1E293B)
            val step = 100f
            var gx = 0f
            while (gx < size.width) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                gx += step
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                gy += step
            }

            // Draw all 46 roads
            for (road in roads) {
                val prog = progressMap[road.code]
                val isSelected = road.code == selectedRoadCode
                val baseColor = when (colorMode) {
                    MapColorMode.COMPANY -> companyColor(road.primaryCompany)
                    MapColorMode.LAYER, MapColorMode.STATUS -> {
                        val pct = when (activeLayer) {
                            LayerCode.FORM -> prog?.formPct ?: 0.0
                            LayerCode.G1 -> prog?.g1Pct ?: 0.0
                            LayerCode.G2 -> prog?.g2Pct ?: 0.0
                            else -> prog?.formPct ?: 0.0
                        }
                        when {
                            pct >= 99.0 -> Color(0xFF22C55E)
                            pct >= 40.0 -> Color(0xFFF59E0B)
                            pct > 0.0 -> Color(0xFF38BDF8)
                            else -> Color(0xFF64748B)
                        }
                    }
                }

                // Draw design alignment dashed underlayer
                for (part in road.parts) {
                    for (i in 0 until part.points.lastIndex) {
                        val p1 = toScreen(part.points[i].lon, part.points[i].lat)
                        val p2 = toScreen(part.points[i + 1].lon, part.points[i + 1].lat)
                        drawLine(
                            color = if (isSelected) Color.White else baseColor.copy(alpha = 0.35f),
                            start = p1,
                            end = p2,
                            strokeWidth = if (isSelected) 12f else 5f,
                            cap = StrokeCap.Round,
                            pathEffect = if (!isSelected) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
                        )
                    }
                }

                // Draw actual covered intervals in solid vivid color
                val intervals = when (activeLayer) {
                    LayerCode.G1 -> prog?.g1Intervals.orEmpty()
                    LayerCode.G2 -> prog?.g2Intervals.orEmpty()
                    else -> prog?.formIntervals.orEmpty()
                }
                for (cov in intervals) {
                    val segLines = GeoProjection.interpolateSegment(road, cov.fromM, cov.toM)
                    for (pts in segLines) {
                        for (i in 0 until pts.lastIndex) {
                            val p1 = toScreen(pts[i].lon, pts[i].lat)
                            val p2 = toScreen(pts[i + 1].lon, pts[i + 1].lat)
                            drawLine(
                                color = if (isSelected) Color(0xFF4ADE80) else baseColor,
                                start = p1,
                                end = p2,
                                strokeWidth = if (isSelected) 9f else 6f,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }

                // Road label at midpoint
                val firstPt = road.parts.firstOrNull()?.points?.firstOrNull()
                val lastPt = road.parts.lastOrNull()?.points?.lastOrNull()
                if (firstPt != null && lastPt != null && (scale >= 1.25f || road.code.startsWith("MR") || isSelected)) {
                    val midScreen = toScreen((firstPt.lon + lastPt.lon) / 2.0, (firstPt.lat + lastPt.lat) / 2.0)
                    if (midScreen.x in 0f..size.width && midScreen.y in 0f..size.height) {
                        drawRoadLabel(textMeasurer, road.code, midScreen, isSelected)
                    }
                }
            }

            // Draw GPS snap pin if active
            if (gpsSnap != null) {
                val p = toScreen(gpsSnap.projectedPoint.lon, gpsSnap.projectedPoint.lat)
                drawCircle(color = Color(0xFFEF4444), radius = 14f, center = p)
                drawCircle(color = Color.White, radius = 6f, center = p)
            }
        }

        // Top Control Overlay (Color Mode + Active Layer)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                color = Color(0xCC0F172A),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        MapColorMode.entries.forEach { mode ->
                            FilterChip(
                                selected = colorMode == mode,
                                onClick = { colorMode = mode },
                                label = { Text(if (isAr) mode.arName else mode.enName, fontSize = 11.sp) },
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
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
                Surface(color = Color(0xEE7F1D1D), shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = locationMessage!!,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Right-side Zoom + GPS controls (min 48dp touch targets)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallFloatingActionButton(
                onClick = { scale = (scale * 1.35f).coerceAtMost(8f) },
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(48.dp).testTag("map_zoom_in"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Zoom In")
            }
            SmallFloatingActionButton(
                onClick = { scale = (scale / 1.35f).coerceAtLeast(0.8f) },
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(48.dp).testTag("map_zoom_out"),
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Zoom Out")
            }
            SmallFloatingActionButton(
                onClick = {
                    scale = 1f
                    panOffset = Offset.Zero
                },
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(48.dp).testTag("map_reset_view"),
            ) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset View")
            }
            FloatingActionButton(
                onClick = {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                    if (fine == PackageManager.PERMISSION_GRANTED) {
                        fetchLastLocation()
                    } else {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(52.dp).testTag("map_gps_button"),
            ) {
                Icon(Icons.Filled.MyLocation, contentDescription = "My GPS Station", tint = Color.White)
            }
        }

        // Bottom Road Detail Card when a road is tapped
        if (selectedRoad != null && selectedProgress != null) {
            Card(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .testTag("map_selected_road_sheet"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "${selectedRoad.code} — ${selectedRoad.primaryCompany.ifBlank { "مشترك" }}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "الطول التصميمي: ${selectedRoad.lengthM.toInt()} م | ${StationUtils.formatStationRange(selectedRoad.startM, selectedRoad.endM)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                val kml = IngestionParsers.exportRoadsToKml(listOf(selectedRoad), progressMap)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, kml)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "مشاركة KML"))
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share KML")
                        }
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
                    if (rem.isNotEmpty()) {
                        Text(
                            text = "متبقي (${activeLayer.arName}): ${rem.take(3).joinToString(" ، ") { StationUtils.formatStationRange(it.fromM, it.toM) }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Text(
                            text = "مكتمل بالكامل لطبقة ${activeLayer.arName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        val nextInterval = rem.firstOrNull()
                        Button(
                            onClick = {
                                onOpenCreateWirForRoad(
                                    selectedRoad.code,
                                    nextInterval?.fromM ?: selectedRoad.startM,
                                    nextInterval?.toM ?: minOf(selectedRoad.endM, selectedRoad.startM + 200.0),
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("map_create_wir_button"),
                        ) {
                            Icon(Icons.Filled.AddTask, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "إنشاء WIR على هذا المحور" else "Create WIR")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = CircleShape,
    ) {
        Text(
            text = "$label: ${StationUtils.bidiIsolate(value)}",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

private fun companyColor(company: String): Color = when {
    company.contains("الخليج") -> Color(0xFF38BDF8)
    company.contains("الأندلس") -> Color(0xFF4ADE80)
    company.contains("الفرماوي") -> Color(0xFFFBBF24)
    company.contains("ناشيونال") -> Color(0xFFA78BFA)
    company.contains("فادماك") -> Color(0xFFFB7185)
    else -> Color(0xFF94A3B8)
}

private fun distPointToSegment(p: Offset, a: Offset, b: Offset): Float {
    val dx = b.x - a.x
    val dy = b.y - a.y
    val lenSq = dx * dx + dy * dy
    if (lenSq <= 1e-4f) return hypot(p.x - a.x, p.y - a.y)
    val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
    val px = a.x + t * dx
    val py = a.y + t * dy
    return hypot(p.x - px, p.y - py)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRoadLabel(
    measurer: TextMeasurer,
    text: String,
    pos: Offset,
    highlighted: Boolean,
) {
    val layout = measurer.measure(
        text = text,
        style = TextStyle(
            color = if (highlighted) Color(0xFF0B1220) else Color.White,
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
