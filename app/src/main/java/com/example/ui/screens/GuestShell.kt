package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SampleGuestData
import com.example.data.prefs.AppPreferences
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.StationUtils
import com.example.ui.components.AlRifLogoMark
import com.example.ui.components.CreditFooterCard
import com.example.ui.components.LayerProgressRow
import com.example.ui.components.ProgressRingGauge
import com.example.ui.theme.LocalAlRifVisualConfig

/**
 * Ephemeral Read-Only Guest Shell.
 * - Works 100% offline with zero Firestore/Room/AI calls.
 * - Never displays contractor names, financials, WIRs, photos, lab/sand-cone results, or write buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestShell(
    preferences: AppPreferences,
    onRequestSignIn: () -> Unit,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onSetFontScale: (Float) -> Unit,
) {
    val isAr = preferences.language == AppLanguage.AR
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedProjectId by rememberSaveable { mutableStateOf("P1_154KM") }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AlRifLogoMark(customLogoUri = preferences.customLogoUri, size = 34.dp)
                            Text(
                                text = preferences.appTitleOverride.ifBlank {
                                    if (isAr) "الريف المصرى" else "Al-Rif Al-Masry"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth().testTag("guest_mode_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isAr) "وضع العرض فقط (ضيف)" else "Read-Only Mode (Guest)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        TextButton(
                            onClick = onRequestSignIn,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("guest_sign_in_banner_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "تسجيل الدخول" else "Sign In", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Filled.Dashboard, contentDescription = null) },
                    label = { Text(if (isAr) "الموقف العام" else "Overview") },
                    modifier = Modifier.testTag("guest_tab_overview"),
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Filled.Map, contentDescription = null) },
                    label = { Text(if (isAr) "الخريطة" else "Map") },
                    modifier = Modifier.testTag("guest_tab_map"),
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Filled.Info, contentDescription = null) },
                    label = { Text(if (isAr) "حول والإعدادات" else "Settings") },
                    modifier = Modifier.testTag("guest_tab_about"),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            when (selectedTab) {
                0 -> GuestOverviewTab(
                    isAr = isAr,
                    selectedProjectId = selectedProjectId,
                    onSelectProject = { selectedProjectId = it },
                    onRequestSignIn = onRequestSignIn,
                )
                1 -> GuestMapTab(isAr = isAr)
                else -> GuestAboutAndPrefsTab(
                    preferences = preferences,
                    isAr = isAr,
                    onSetTheme = onSetTheme,
                    onSetLanguage = onSetLanguage,
                    onSetReduceMotion = onSetReduceMotion,
                    onSetFontScale = onSetFontScale,
                    onRequestSignIn = onRequestSignIn,
                )
            }
        }
    }
}

@Composable
private fun GuestOverviewTab(
    isAr: Boolean,
    selectedProjectId: String,
    onSelectProject: (String) -> Unit,
    onRequestSignIn: () -> Unit,
) {
    val activeMetric = SampleGuestData.summaryMetrics.firstOrNull { it.projectId == selectedProjectId }
        ?: SampleGuestData.summaryMetrics.first()
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors

    LazyColumn(
        modifier = Modifier.testTag("guest_overview_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SampleGuestData.summaryMetrics.forEach { metric ->
                    FilterChip(
                        selected = selectedProjectId == metric.projectId,
                        onClick = { onSelectProject(metric.projectId) },
                        label = {
                            Text(
                                when (metric.projectId) {
                                    "P1_154KM" -> if (isAr) "الشبكة الرئيسية" else "Main Network"
                                    "P2_7KM" -> if (isAr) "المجمع الخدمي" else "Service Complex"
                                    else -> if (isAr) "الأحواض" else "Basins"
                                },
                            )
                        },
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = visualConfig.cardBorder(),
                modifier = Modifier.fillMaxWidth().testTag("guest_sample_summary_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProgressRingGauge(
                            progressPct = activeMetric.overallPct,
                            centerLabel = StationUtils.bidiIsolate("${activeMetric.overallPct}%"),
                            ringColor = MaterialTheme.colorScheme.primary,
                            trackColor = semantic.trackBg,
                            textColor = MaterialTheme.colorScheme.onSurface,
                            size = 78.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isAr) activeMetric.titleAr else activeMetric.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (isAr) activeMetric.scopeAr else activeMetric.scopeEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    LayerProgressRow(
                        label = if (isAr) "أعمال الفرمة" else "Subgrade",
                        percent = activeMetric.formPct,
                        detail = if (isAr) "مؤشر مجمّع" else "Aggregated",
                        barColor = semantic.layerForm,
                    )
                    LayerProgressRow(
                        label = if (isAr) "الطبقة الأولى" else "Subbase 1",
                        percent = activeMetric.g1Pct,
                        detail = if (isAr) "مؤشر مجمّع" else "Aggregated",
                        barColor = semantic.layerG1,
                    )
                    LayerProgressRow(
                        label = if (isAr) "الطبقة الثانية" else "Subbase 2",
                        percent = activeMetric.g2Pct,
                        detail = if (isAr) "مؤشر مجمّع" else "Aggregated",
                        barColor = semantic.layerG2,
                    )
                    Text(
                        text = activeMetric.sampleNoteAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = visualConfig.cardBorder(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAr) "البيانات التعاقدية والميدانية محمية" else "Detailed Records Protected",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isAr) {
                            "في وضع الضيف يتم إخفاء أسماء الشركات المنفذة، التفاصيل المالية، طلبات WIR، صور الموقع، ونتائج المعمل والدمك."
                        } else {
                            "Guest mode hides contractor names, financial figures, WIR sheets, site photos, and compaction/lab records."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onRequestSignIn,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(if (isAr) "تسجيل الدخول للمهندسين والاستشاريين" else "Sign In for Full Engineering Access")
                    }
                }
            }
        }

        item { CreditFooterCard(language = if (isAr) AppLanguage.AR else AppLanguage.EN) }
    }
}

@Composable
private fun GuestMapTab(isAr: Boolean) {
    val shapes = SampleGuestData.sampleMapShapes
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0F1C)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().height(260.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    val minLon = 29.88
                    val maxLon = 29.97
                    val minLat = 28.20
                    val maxLat = 28.28
                    fun pt(lon: Double, lat: Double): Offset = Offset(
                        x = ((lon - minLon) / (maxLon - minLon)).toFloat() * size.width,
                        y = size.height - ((lat - minLat) / (maxLat - minLat)).toFloat() * size.height,
                    )
                    for (shape in shapes) {
                        val color = when {
                            shape.completionPct >= 90.0 -> Color(0xFF22C55E)
                            shape.completionPct >= 40.0 -> Color(0xFFFF8000)
                            else -> Color(0xFF60A5FA)
                        }
                        val dash = if (shape.completionPct < 40.0) PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null
                        for (i in 0 until shape.points.lastIndex) {
                            drawLine(
                                color = color,
                                start = pt(shape.points[i].lon, shape.points[i].lat),
                                end = pt(shape.points[i + 1].lon, shape.points[i + 1].lat),
                                strokeWidth = 10f,
                                cap = StrokeCap.Round,
                                pathEffect = dash,
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = visualConfig.cardBorder(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAr) "دليل ألوان وأشكال الخريطة (عرض نموذجي)" else "Map Status Legend (Sample Preview)",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(if (isAr) "• خط أخضر متصل: قطاع مكتمل (نموذج)" else "• Solid Green: Completed corridor", color = semantic.approvedFg)
                    Text(if (isAr) "• خط برتقالي متصل: قطاع جاري التنفيذ" else "• Solid Orange: In progress", color = semantic.partialFg)
                    Text(if (isAr) "• خط أزرق متقطع: قطاع مخطط" else "• Dashed Blue: Planned", color = semantic.infoFg)
                }
            }
        }

        items(shapes, key = { it.code }) { shape ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = visualConfig.cardBorder(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(shape.code, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = if (isAr) shape.categoryAr else shape.categoryEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = StationUtils.bidiIsolate("${shape.completionPct.toInt()}%"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun GuestAboutAndPrefsTab(
    preferences: AppPreferences,
    isAr: Boolean,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetReduceMotion: (Boolean) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onRequestSignIn: () -> Unit,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = visualConfig.cardBorder(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isAr) "تفضيلات العرض والقراءة" else "Display & Accessibility",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onSetTheme(mode) },
                                label = { Text(if (isAr) mode.arName else mode.enName) },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = isAr, onClick = { onSetLanguage(AppLanguage.AR) }, label = { Text("العربية") })
                        FilterChip(selected = !isAr, onClick = { onSetLanguage(AppLanguage.EN) }, label = { Text("English") })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (isAr) "تقليل الحركة والانيميشن" else "Reduce Motion", color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = preferences.reduceMotion, onCheckedChange = onSetReduceMotion)
                    }
                    Text(
                        text = "${if (isAr) "حجم الخط:" else "Font Scale:"} ${(preferences.fontScale * 100).toInt()}%",
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Slider(
                        value = preferences.fontScale,
                        onValueChange = onSetFontScale,
                        valueRange = 1.0f..2.0f,
                    )
                }
            }
        }

        item {
            Button(
                onClick = onRequestSignIn,
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "الدخول بكود الصلاحية" else "Sign In with Access Code")
            }
        }

        item { CreditFooterCard(language = preferences.language) }
    }
}
