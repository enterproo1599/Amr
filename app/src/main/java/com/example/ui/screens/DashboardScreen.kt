package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GroundTruthBundle
import com.example.data.local.SyncOutboxEntity
import com.example.data.prefs.AppPreferences
import com.example.data.remote.FsUserProfile
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.ExecutiveCompanyRow
import com.example.domain.StationUtils
import com.example.domain.WirRecord
import com.example.domain.WirStatus
import com.example.ui.components.CreditFooterCard
import com.example.ui.components.LayerProgressRow
import com.example.ui.theme.DesertGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SlateNavy
import com.example.ui.theme.StatusApproved
import com.example.ui.theme.StatusPartial

@Composable
fun DashboardScreen(
    groundTruth: GroundTruthBundle?,
    userProfile: FsUserProfile?,
    preferences: AppPreferences,
    wirs: List<WirRecord>,
    outbox: List<SyncOutboxEntity>,
    onSelectProject: (String) -> Unit,
    onQuickAction: (String) -> Unit,
    onFlushOutbox: () -> Unit,
) {
    val isAr = preferences.language == AppLanguage.AR
    val activeProject = preferences.activeProjectId
    val pendingWirs = wirs.count { it.status == WirStatus.SUBMITTED || it.status == WirStatus.SURVEY_REVIEW || it.status == WirStatus.CONSULTANT_REVIEW }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Hero Banner Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner_1796559958547),
                        contentDescription = AppCredits.CLIENT_NAME_AR,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0x660B1220), Color(0xDD0B1220)),
                                ),
                            )
                            .padding(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.BottomStart),
                        ) {
                            Text(
                                text = if (isAr) {
                                    "مرحباً، ${userProfile?.displayName ?: "مهندس المشروع"}"
                                } else {
                                    "Welcome, ${userProfile?.displayName ?: "Project Engineer"}"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "${userProfile?.entityName ?: AppCredits.CONSULTANT_NAME_AR} • ${if (userProfile?.active == true) "نشط" else "حساب قيد التفعيل"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFFBBF24),
                            )
                        }
                    }
                }
            }
        }

        // Outbox sync alert if pending items exist
        if (outbox.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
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
                            Icon(Icons.Filled.CloudSync, contentDescription = null)
                            Text(
                                text = if (isAr) {
                                    "يوجد ${outbox.size} عناصر في انتظار المزامنة السحابية"
                                } else {
                                    "${outbox.size} offline item(s) waiting to sync"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        TextButton(
                            onClick = onFlushOutbox,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("dashboard_sync_button"),
                        ) {
                            Text(if (isAr) "مزامنة الآن" else "Sync Now")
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
                    modifier = Modifier.testTag("project_chip_154"),
                )
                FilterChip(
                    selected = activeProject == "P2_7KM",
                    onClick = { onSelectProject("P2_7KM") },
                    label = { Text(if (isAr) "المجمع الخدمي 7 كم" else "7 km Complex") },
                    modifier = Modifier.testTag("project_chip_7km"),
                )
                FilterChip(
                    selected = activeProject == "BASINS",
                    onClick = { onSelectProject("BASINS") },
                    label = { Text(if (isAr) "الأحواض" else "Basins") },
                    modifier = Modifier.testTag("project_chip_basins"),
                )
            }
        }

        // Overall KPI Card
        item {
            if (groundTruth != null) {
                when (activeProject) {
                    "P2_7KM" -> {
                        val t = groundTruth.complex7Total
                        ExecutiveSummaryCard(
                            title = if (isAr) "الموقف التنفيذي — المجمع الخدمي (7 كم)" else "Industrial Complex (7 km)",
                            asOf = groundTruth.asOfComplex,
                            totalRow = t,
                            pendingWirs = pendingWirs,
                            isAr = isAr,
                        )
                    }
                    "BASINS" -> {
                        val bt = groundTruth.basinsTotal
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = if (isAr) "الموقف التنفيذي — الأحواض" else "Basins Executive Summary",
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    Text(
                                        text = StationUtils.bidiIsolate(groundTruth.asOfBasins),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                LayerProgressRow(
                                    label = if (isAr) "أحواض سعة 6000 م³" else "6000 m3 Basins",
                                    percent = bt.pct6000,
                                    detail = "${bt.count6000Done}/${bt.count6000Target} حوض",
                                    barColor = EmeraldPrimary,
                                )
                                LayerProgressRow(
                                    label = if (isAr) "أحواض سعة 1000 م³" else "1000 m3 Basins",
                                    percent = bt.pct1000,
                                    detail = "${bt.count1000Done}/${bt.count1000Target} حوض",
                                    barColor = DesertGold,
                                )
                            }
                        }
                    }
                    else -> {
                        ExecutiveSummaryCard(
                            title = if (isAr) "الموقف التنفيذي — مشروع مزرعتك في مصر (154.5 كم)" else "154.5 km Network Progress",
                            asOf = groundTruth.asOf154Km,
                            totalRow = groundTruth.comps154Total,
                            pendingWirs = pendingWirs,
                            isAr = isAr,
                        )
                    }
                }
            }
        }

        // Quick Actions (Responsive Grid)
        item {
            Text(
                text = if (isAr) "إجراءات سريعة في الموقع" else "Field Quick Actions",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth < 600.dp
                val actions = listOf(
                    Triple("wir", if (isAr) "طلب فحص WIR" else "New WIR", Icons.Filled.AddTask),
                    Triple("map", if (isAr) "خريطة GIS" else "GIS Map", Icons.Filled.Map),
                    Triple("lab", if (isAr) "اختبار دمك" else "Sand Cone", Icons.Filled.Science),
                    Triple("more", if (isAr) "رسائل الواتساب" else "WhatsApp Parse", Icons.AutoMirrored.Filled.Chat),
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

        // Company Breakdown Cards
        item {
            Text(
                text = if (isAr) "موقف الشركات المنفذة" else "Contractors Breakdown",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (groundTruth != null) {
            val rows = when (activeProject) {
                "P2_7KM" -> groundTruth.complex7Km
                "BASINS" -> emptyList()
                else -> groundTruth.comps154Km
            }
            items(rows, key = { it.company }) { row ->
                CompanyProgressCard(row = row, isAr = isAr)
            }
            if (activeProject == "BASINS") {
                items(groundTruth.basins, key = { it.company }) { bas ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(bas.company, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            LayerProgressRow(
                                label = "أحواض 6000 م³",
                                percent = bas.pct6000,
                                detail = "${bas.count6000Done}/${bas.count6000Target}",
                                barColor = EmeraldPrimary,
                            )
                            LayerProgressRow(
                                label = "أحواض 1000 م³",
                                percent = bas.pct1000,
                                detail = "${bas.count1000Done}/${bas.count1000Target}",
                                barColor = DesertGold,
                            )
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
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isAr) "تحديث رسمي حتى ${StationUtils.bidiIsolate(asOf)}" else "Official as of $asOf",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = StationUtils.bidiIsolate("${totalRow.overallWeightedPct}%"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            LayerProgressRow(
                label = if (isAr) "أعمال الفرمة" else "Subgrade (Forma)",
                percent = totalRow.formPct,
                detail = "${totalRow.formDoneM.toInt()} م.ط",
                barColor = StatusApproved,
            )
            LayerProgressRow(
                label = if (isAr) "الطبقة الأولى (تربة زلطية)" else "Subbase Layer 1",
                percent = totalRow.g1Pct,
                detail = "${totalRow.g1DoneM.toInt()} م.ط",
                barColor = EmeraldPrimary,
            )
            LayerProgressRow(
                label = if (isAr) "الطبقة الثانية (تربة زلطية)" else "Subbase Layer 2",
                percent = totalRow.g2Pct,
                detail = "${totalRow.g2DoneM.toInt()} م.ط",
                barColor = DesertGold,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isAr) "إجمالي الأطوال: ${totalRow.totalLengthKm} كم" else "Total Length: ${totalRow.totalLengthKm} km",
                    style = MaterialTheme.typography.labelLarge,
                    color = SlateNavy,
                )
                Text(
                    text = if (isAr) "طلبات WIR جارية: $pendingWirs" else "Active WIRs: $pendingWirs",
                    style = MaterialTheme.typography.labelLarge,
                    color = StatusPartial,
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    item: Triple<String, String, ImageVector>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("quick_action_${item.first}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(
                    imageVector = item.third,
                    contentDescription = item.second,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(8.dp),
                )
            }
            Text(
                text = item.second,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CompanyProgressCard(row: ExecutiveCompanyRow, isAr: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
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
                Text(
                    text = "${row.company} (${StationUtils.bidiIsolate("${row.totalLengthKm} كم")})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    color = if (row.overallWeightedPct >= 80.0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = StationUtils.bidiIsolate("${row.overallWeightedPct}%"),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            LayerProgressRow("فرمة", row.formPct, "${row.formDoneM.toInt()} م.ط", StatusApproved)
            LayerProgressRow("زلطية 1", row.g1Pct, "${row.g1DoneM.toInt()} م.ط", EmeraldPrimary)
            LayerProgressRow("زلطية 2", row.g2Pct, "${row.g2DoneM.toInt()} م.ط", DesertGold)
        }
    }
}
