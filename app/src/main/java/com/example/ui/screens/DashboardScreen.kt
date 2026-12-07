package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GroundTruthBundle
import com.example.data.local.SyncOutboxEntity
import com.example.data.pdf.WirPdfPrinter
import com.example.data.prefs.AppPreferences
import com.example.data.remote.FsUserProfile
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.CompletenessCheckItem
import com.example.domain.DeliverySection
import com.example.domain.ExecutiveCompanyRow
import com.example.domain.RoadAxis
import com.example.domain.StationUtils
import com.example.domain.UserRole
import com.example.domain.WirRecord
import com.example.domain.WirStatus
import com.example.ui.components.AlRifLogoMark
import com.example.ui.components.CreditFooterCard
import com.example.ui.components.LayerProgressRow
import com.example.ui.components.OnboardingChecklistWizardCard
import com.example.ui.components.PendingActivationBannerCard
import com.example.ui.components.ProgressRingGauge
import com.example.ui.components.ProjectCompletenessChecklistCard
import com.example.ui.components.WeeklyStackedDeliveryChart
import com.example.ui.components.buildWorkWeekBars
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.LocalAlRifVisualConfig

@Composable
fun DashboardScreen(
    groundTruth: GroundTruthBundle?,
    userProfile: FsUserProfile?,
    userRole: UserRole = UserRole.GUEST,
    isPendingActivation: Boolean = false,
    preferences: AppPreferences,
    roads: List<RoadAxis> = emptyList(),
    deliverySections: List<DeliverySection> = emptyList(),
    wirs: List<WirRecord>,
    outbox: List<SyncOutboxEntity>,
    checklistItems: List<CompletenessCheckItem> = emptyList(),
    onSelectProject: (String) -> Unit,
    onQuickAction: (String) -> Unit,
    onFlushOutbox: () -> Unit,
    onCompleteOnboarding: () -> Unit = {},
) {
    val context = LocalContext.current
    val isAr = preferences.language == AppLanguage.AR
    val activeProject = preferences.activeProjectId
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    val pendingWirs = wirs.count {
        it.status == WirStatus.SUBMITTED || it.status == WirStatus.SURVEY_REVIEW || it.status == WirStatus.CONSULTANT_REVIEW
    }
    val weeklyBars = remember(deliverySections, roads) { buildWorkWeekBars(deliverySections, roads) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (isPendingActivation) {
            item {
                PendingActivationBannerCard(
                    isAr = isAr,
                    displayName = userProfile?.displayName ?: "مهندس المشروع",
                )
            }
        }

        if (!preferences.onboardingCompleted && !isPendingActivation) {
            item {
                OnboardingChecklistWizardCard(
                    isAr = isAr,
                    onJumpStep = onQuickAction,
                    onDismiss = onCompleteOnboarding,
                )
            }
        }

        // Branded Engineering Header Card (replaces heavy JPEG bitmap with sharp Canvas emblem)
        item {
            val headerColors = if (visualConfig.isSunlight) {
                listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
            } else {
                listOf(Color(0xFF131D33), Color(0xFF0E172A))
            }
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                border = visualConfig.cardBorder(),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(headerColors))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AlRifLogoMark(customLogoUri = preferences.customLogoUri, size = 58.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) {
                                    "مرحباً، ${userProfile?.displayName ?: "مهندس المشروع"}"
                                } else {
                                    "Welcome, ${userProfile?.displayName ?: "Project Engineer"}"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (visualConfig.isSunlight) MaterialTheme.colorScheme.onSurface else Color(0xFFF8FAFC),
                            )
                            Text(
                                text = "${userProfile?.entityName ?: AppCredits.CONSULTANT_NAME_AR} • ${if (isAr) userRole.arName else userRole.enName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (visualConfig.isSunlight) MaterialTheme.colorScheme.primary else CreatorGold,
                            )
                        }
                    }

                    if (groundTruth != null) {
                        OutlinedButton(
                            onClick = {
                                val rows = when (activeProject) {
                                    "P2_7KM" -> groundTruth.complex7Km
                                    else -> groundTruth.comps154Km
                                }
                                val title = when (activeProject) {
                                    "P2_7KM" -> "المجمع الخدمي الصناعي (7 كم)"
                                    "BASINS" -> "موقف الأحواض ومشروع غرب المنيا"
                                    else -> "الموقف التنفيذي — مشروع الريف المصري (154.5 كم)"
                                }
                                val asOf = when (activeProject) {
                                    "P2_7KM" -> groundTruth.asOfComplex
                                    "BASINS" -> groundTruth.asOfBasins
                                    else -> groundTruth.asOf154Km
                                }
                                WirPdfPrinter.printExecutiveReport(context, title, asOf, rows)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dashboard_print_pdf_btn"),
                        ) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isAr) "طباعة / تصدير التقرير التنفيذي (PDF)" else "Print / Export Executive Report (PDF)")
                        }
                    }
                }
            }
        }

        if (outbox.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    border = visualConfig.cardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(
                                text = if (isAr) "يوجد ${outbox.size} عناصر في انتظار المزامنة" else "${outbox.size} item(s) waiting to sync",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        TextButton(
                            onClick = onFlushOutbox,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dashboard_sync_button"),
                        ) {
                            Text(if (isAr) "مزامنة الآن" else "Sync Now", color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }

        // Project Selector
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                FilterChip(
                    selected = activeProject == "P1_154KM",
                    onClick = { onSelectProject("P1_154KM") },
                    label = { Text(if (isAr) "شبكة 154.5 كم" else "154.5 km Network") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("project_chip_154"),
                )
                FilterChip(
                    selected = activeProject == "P2_7KM",
                    onClick = { onSelectProject("P2_7KM") },
                    label = { Text(if (isAr) "المجمع 7 كم" else "7 km Complex") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("project_chip_7km"),
                )
                FilterChip(
                    selected = activeProject == "BASINS",
                    onClick = { onSelectProject("BASINS") },
                    label = { Text(if (isAr) "الأحواض" else "Basins") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("project_chip_basins"),
                )
            }
        }

        // Overall KPI Ring Gauge + 3-layer tiles (HTML parity)
        item {
            if (groundTruth != null) {
                when (activeProject) {
                    "P2_7KM" -> ExecutiveSummaryCard(
                        title = if (isAr) "المجمع الخدمي الصناعي (7 كم)" else "Industrial Complex (7 km)",
                        asOf = groundTruth.asOfComplex,
                        totalRow = groundTruth.complex7Total,
                        pendingWirs = pendingWirs,
                        isAr = isAr,
                    )
                    "BASINS" -> {
                        val bt = groundTruth.basinsTotal
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = visualConfig.cardBorder(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (isAr) "الموقف التنفيذي — الأحواض" else "Basins Summary", style = MaterialTheme.typography.titleLarge)
                                    Text(StationUtils.bidiIsolate(groundTruth.asOfBasins), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                LayerProgressRow(if (isAr) "أحواض سعة 6000 م³" else "6000 m3 Basins", bt.pct6000, "${bt.count6000Done}/${bt.count6000Target} حوض", semantic.layerG2)
                                LayerProgressRow(if (isAr) "أحواض سعة 1000 م³" else "1000 m3 Basins", bt.pct1000, "${bt.count1000Done}/${bt.count1000Target} حوض", semantic.layerForm)
                            }
                        }
                    }
                    else -> ExecutiveSummaryCard(
                        title = if (isAr) "الموقف التنفيذي — مزرعتك في مصر (154.5 كم)" else "154.5 km Network Progress",
                        asOf = groundTruth.asOf154Km,
                        totalRow = groundTruth.comps154Total,
                        pendingWirs = pendingWirs,
                        isAr = isAr,
                    )
                }
            }
        }

        // Weekly Stacked Delivery Chart (Saturday-start) matching Minya_Roads_App.html
        if (weeklyBars.isNotEmpty() && activeProject != "BASINS") {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = visualConfig.cardBorder(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isAr) "معدل الاستلامات الأسبوعي (متر طولي)" else "Weekly Delivery Rate (Linear m)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        WeeklyStackedDeliveryChart(
                            bars = weeklyBars,
                            isArabic = isAr,
                            formatNumber = { StationUtils.bidiIsolate(it) },
                        )
                    }
                }
            }
        }

        if (checklistItems.isNotEmpty()) {
            item {
                ProjectCompletenessChecklistCard(
                    items = checklistItems,
                    isAr = isAr,
                    onQuickAction = onQuickAction,
                )
            }
        }

        // Quick Actions
        item {
            Text(
                text = if (isAr) "إجراءات سريعة في الموقع" else "Field Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth < 600.dp
                val actions = listOf(
                    Triple("wir", if (isAr) "طلب فحص WIR" else "New WIR", Icons.Filled.AddTask),
                    Triple("map", if (isAr) "خريطة GIS" else "GIS Map", Icons.Filled.Map),
                    Triple("lab", if (isAr) "اختبار دمك" else "Sand Cone", Icons.Filled.Science),
                    Triple("more", if (isAr) "المركز والتقارير" else "Hub & Chat", Icons.AutoMirrored.Filled.Chat),
                )
                if (twoColumns) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            QuickActionTile(actions[0], Modifier.weight(1f)) { onQuickAction("wir") }
                            QuickActionTile(actions[1], Modifier.weight(1f)) { onQuickAction("map") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            QuickActionTile(actions[2], Modifier.weight(1f)) { onQuickAction("lab") }
                            QuickActionTile(actions[3], Modifier.weight(1f)) { onQuickAction("more") }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        actions.forEach { action ->
                            QuickActionTile(action, Modifier.weight(1f)) { onQuickAction(action.first) }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (isAr) "موقف الشركات المنفذة" else "Contractors Breakdown",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        if (groundTruth != null) {
            val rows = when (activeProject) {
                "P2_7KM" -> groundTruth.complex7Km
                "BASINS" -> emptyList()
                else -> groundTruth.comps154Km
            }
            val visibleRows = if (userRole == UserRole.CONTRACTOR && !userProfile?.companyId.isNullOrBlank()) {
                rows.filter { StationUtils.normalizeArabic(it.company) == StationUtils.normalizeArabic(userProfile.companyId) }
                    .ifEmpty { rows }
            } else {
                rows
            }
            items(visibleRows, key = { it.company }) { row ->
                CompanyProgressCard(row = row)
            }
            if (activeProject == "BASINS") {
                items(groundTruth.basins, key = { it.company }) { bas ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = visualConfig.cardBorder(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(bas.company, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            LayerProgressRow("أحواض 6000 م³", bas.pct6000, "${bas.count6000Done}/${bas.count6000Target}", semantic.layerG2)
                            LayerProgressRow("أحواض 1000 م³", bas.pct1000, "${bas.count1000Done}/${bas.count1000Target}", semantic.layerForm)
                        }
                    }
                }
            }
        }

        item {
            CreditFooterCard(language = preferences.language)
        }
    }
}

@Composable
private fun ExecutiveSummaryCard(
    title: String,
    asOf: String,
    totalRow: ExecutiveCompanyRow,
    pendingWirs: Int,
    isAr: Boolean,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = visualConfig.cardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = if (visualConfig.isSunlight) 0.dp else 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProgressRingGauge(
                    progressPct = totalRow.overallWeightedPct,
                    centerLabel = StationUtils.bidiIsolate("${totalRow.overallWeightedPct}%"),
                    ringColor = MaterialTheme.colorScheme.primary,
                    trackColor = semantic.trackBg,
                    textColor = MaterialTheme.colorScheme.onSurface,
                    size = 86.dp,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (isAr) "تحديث رسمي حتى ${StationUtils.bidiIsolate(asOf)}" else "Official as of $asOf",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (isAr) "إجمالي: ${totalRow.totalLengthKm} كم • طلبات جارية: $pendingWirs" else "Total: ${totalRow.totalLengthKm} km • Active WIRs: $pendingWirs",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.partialFg,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // 3-Column KPI Grid (Form Orange / G1 Gold / G2 Green)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KpiMiniTile(
                    label = if (isAr) "الفرمة" else "Forma",
                    pct = totalRow.formPct,
                    meters = totalRow.formDoneM.toInt(),
                    accent = semantic.layerForm,
                    modifier = Modifier.weight(1f),
                )
                KpiMiniTile(
                    label = if (isAr) "زلطية 1" else "G1",
                    pct = totalRow.g1Pct,
                    meters = totalRow.g1DoneM.toInt(),
                    accent = semantic.layerG1,
                    modifier = Modifier.weight(1f),
                )
                KpiMiniTile(
                    label = if (isAr) "زلطية 2" else "G2",
                    pct = totalRow.g2Pct,
                    meters = totalRow.g2DoneM.toInt(),
                    accent = semantic.layerG2,
                    modifier = Modifier.weight(1f),
                )
            }

            LayerProgressRow(if (isAr) "أعمال الفرمة" else "Subgrade", totalRow.formPct, "${totalRow.formDoneM.toInt()} م.ط", semantic.layerForm)
            LayerProgressRow(if (isAr) "الطبقة الأولى (تربة زلطية)" else "Subbase 1", totalRow.g1Pct, "${totalRow.g1DoneM.toInt()} م.ط", semantic.layerG1)
            LayerProgressRow(if (isAr) "الطبقة الثانية (تربة زلطية)" else "Subbase 2", totalRow.g2Pct, "${totalRow.g2DoneM.toInt()} م.ط", semantic.layerG2)
        }
    }
}

@Composable
private fun KpiMiniTile(
    label: String,
    pct: Double,
    meters: Int,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = StationUtils.bidiIsolate("${String.format("%.0f", pct)}%"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = StationUtils.bidiIsolate("$meters م"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    item: Triple<String, String, ImageVector>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = visualConfig.cardBorder(),
        elevation = CardDefaults.cardElevation(defaultElevation = if (visualConfig.isSunlight) 0.dp else 1.dp),
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("quick_action_${item.first}"),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                Icon(
                    imageVector = item.third,
                    contentDescription = item.second,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(8.dp),
                )
            }
            Text(text = item.second, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun CompanyProgressCard(row: ExecutiveCompanyRow) {
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = visualConfig.cardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${row.company} (${StationUtils.bidiIsolate("${row.totalLengthKm} كم")})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    color = if (row.overallWeightedPct >= 80.0) semantic.approvedBg else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = StationUtils.bidiIsolate("${row.overallWeightedPct}%"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (row.overallWeightedPct >= 80.0) semantic.approvedFg else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            LayerProgressRow("فرمة", row.formPct, "${row.formDoneM.toInt()} م.ط", semantic.layerForm)
            LayerProgressRow("زلطية 1", row.g1Pct, "${row.g1DoneM.toInt()} م.ط", semantic.layerG1)
            LayerProgressRow("زلطية 2", row.g2Pct, "${row.g2DoneM.toInt()} م.ط", semantic.layerG2)
        }
    }
}
