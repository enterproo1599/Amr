package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.LabTestRecord
import com.example.domain.LayerCode
import com.example.domain.RoadAxis
import com.example.domain.SandConeCalculator
import com.example.domain.SandConeCalibration
import com.example.domain.SandConeInput
import com.example.domain.SoilTestRecord
import com.example.domain.StationUtils
import com.example.domain.WirRecord
import com.example.ui.theme.LocalAlRifVisualConfig

@Composable
fun LabAndCompactionScreen(
    roads: List<RoadAxis>,
    wirs: List<WirRecord>,
    soilTests: List<SoilTestRecord>,
    labTests: List<LabTestRecord>,
    calibrations: List<SandConeCalibration>,
    requiredCompactionDefault: Double,
    language: AppLanguage,
    onSaveSoilTest: (String, String, LayerCode, Double, String, SandConeInput, com.example.domain.SandConeResult, String) -> Unit,
    onSaveLabProctor: (String, String, LayerCode, Double, Double) -> Unit,
    onSaveCalibration: (SandConeCalibration) -> Unit,
) {
    val isAr = language == AppLanguage.AR
    var activeTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text(if (isAr) "اختبار الدمك الحقلـي" else "Sand Cone") },
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text(if (isAr) "المعمل (بروكتور)" else "Lab Proctor") },
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text(if (isAr) "معايرة الرمل" else "Calibration") },
            )
        }

        when (activeTab) {
            0 -> SandConeTab(
                roads = roads,
                wirs = wirs,
                soilTests = soilTests,
                labTests = labTests,
                calibration = calibrations.firstOrNull() ?: SandConeCalibration(),
                requiredCompactionDefault = requiredCompactionDefault,
                isAr = isAr,
                onSaveSoilTest = onSaveSoilTest,
            )
            1 -> LabProctorTab(
                labTests = labTests,
                isAr = isAr,
                onSaveLabProctor = onSaveLabProctor,
            )
            else -> CalibrationTab(
                calibration = calibrations.firstOrNull() ?: SandConeCalibration(),
                isAr = isAr,
                onSaveCalibration = onSaveCalibration,
            )
        }
    }
}

@Composable
private fun SandConeTab(
    roads: List<RoadAxis>,
    wirs: List<WirRecord>,
    soilTests: List<SoilTestRecord>,
    labTests: List<LabTestRecord>,
    calibration: SandConeCalibration,
    requiredCompactionDefault: Double,
    isAr: Boolean,
    onSaveSoilTest: (String, String, LayerCode, Double, String, SandConeInput, com.example.domain.SandConeResult, String) -> Unit,
) {
    var roadCode by remember { mutableStateOf(roads.firstOrNull()?.code ?: "MR1") }
    var company by remember { mutableStateOf("الخليج") }
    var layer by remember { mutableStateOf(LayerCode.G1) }
    var stationStr by remember { mutableStateOf("0+120") }
    var operatorName by remember { mutableStateOf("فني معمل الموقع") }

    var mBefore by remember { mutableStateOf("6520") }
    var mAfter by remember { mutableStateOf("3180") }
    var mWetSoil by remember { mutableStateOf("4080") }
    var tinMass by remember { mutableStateOf("45.0") }
    var tinWet by remember { mutableStateOf("295.0") }
    var tinDry by remember { mutableStateOf("276.5") }

    val selectedLab = labTests.firstOrNull { it.layerCode == layer.code } ?: labTests.firstOrNull()
    var mddStr by remember(selectedLab) { mutableStateOf((selectedLab?.mdd ?: 2.14).toString()) }
    var omcStr by remember(selectedLab) { mutableStateOf((selectedLab?.omc ?: 7.8).toString()) }
    var reqPctStr by remember { mutableStateOf(requiredCompactionDefault.toString()) }

    var oversizeEnabled by remember { mutableStateOf(false) }
    var coarseRetained by remember { mutableStateOf("540") }
    var totalDryMass by remember { mutableStateOf("3780") }
    var coarseGm by remember { mutableStateOf("2.65") }

    val input = remember(
        mBefore, mAfter, mWetSoil, tinMass, tinWet, tinDry, mddStr, omcStr, reqPctStr,
        oversizeEnabled, coarseRetained, totalDryMass, coarseGm, calibration,
    ) {
        SandConeInput(
            massBeforeG = mBefore.toDoubleOrNull() ?: 6500.0,
            massAfterG = mAfter.toDoubleOrNull() ?: 3200.0,
            coneMassG = calibration.sandMassInConeG,
            sandDensityGcm3 = calibration.sandBulkDensityGcm3,
            wetSoilMassG = mWetSoil.toDoubleOrNull() ?: 4000.0,
            tinMassG = tinMass.toDoubleOrNull() ?: 45.0,
            tinPlusWetSoilG = tinWet.toDoubleOrNull() ?: 295.0,
            tinPlusDrySoilG = tinDry.toDoubleOrNull() ?: 276.5,
            proctorMddGcm3 = mddStr.toDoubleOrNull() ?: 2.14,
            proctorOmcPct = omcStr.toDoubleOrNull() ?: 7.8,
            requiredCompactionPct = reqPctStr.toDoubleOrNull() ?: 95.0,
            oversizeCorrected = oversizeEnabled,
            coarseRetainedMassG = coarseRetained.toDoubleOrNull() ?: 0.0,
            totalDrySampleMassG = totalDryMass.toDoubleOrNull() ?: 0.0,
            coarseSpecificGravity = coarseGm.toDoubleOrNull() ?: 2.65,
        )
    }
    val visualConfig = LocalAlRifVisualConfig.current
    val semantic = visualConfig.semanticColors
    val liveResult = remember(input) { SandConeCalculator.calculate(input) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = visualConfig.cardBorder(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "حاسبة اختبار مخروط الرمل (Sand Cone)" else "Sand-Cone Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = roadCode,
                            onValueChange = { roadCode = it },
                            label = { Text(if (isAr) "المحور" else "Road") },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = stationStr,
                            onValueChange = { stationStr = it },
                            label = { Text(if (isAr) "المحطة" else "Station") },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(LayerCode.FORM, LayerCode.G1, LayerCode.G2).forEach { l ->
                            FilterChip(selected = layer == l, onClick = { layer = l }, label = { Text(l.arName) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = mBefore, onValueChange = { mBefore = it }, label = { Text("وزن الجهاز قبل (جم)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = mAfter, onValueChange = { mAfter = it }, label = { Text("وزن الجهاز بعد (جم)") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = mWetSoil, onValueChange = { mWetSoil = it }, label = { Text("وزن التربة الرطبة المستخرجة (جم)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = tinMass, onValueChange = { tinMass = it }, label = { Text("وزن العلبة") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = tinWet, onValueChange = { tinWet = it }, label = { Text("علبة + رطب") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = tinDry, onValueChange = { tinDry = it }, label = { Text("علبة + جاف") }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = mddStr, onValueChange = { mddStr = it }, label = { Text("أقصى كثافة MDD") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = reqPctStr, onValueChange = { reqPctStr = it }, label = { Text("الحد المطلوب % DEFAULT") }, modifier = Modifier.weight(1f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (isAr) "تصحيح الحصى الخشن (ASTM D4718)" else "Oversize Correction (ASTM D4718)")
                        Switch(checked = oversizeEnabled, onCheckedChange = { oversizeEnabled = it })
                    }
                    if (oversizeEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = coarseRetained, onValueChange = { coarseRetained = it }, label = { Text("المحجوز الخشن (جم)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = totalDryMass, onValueChange = { totalDryMass = it }, label = { Text("إجمالي العينة الجافة") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = coarseGm, onValueChange = { coarseGm = it }, label = { Text("Gm") }, modifier = Modifier.weight(0.7f))
                        }
                    }

                    // Live Result Card with guaranteed high contrast in Day / Night / Sunlight
                    val resFg = if (liveResult.passed) semantic.approvedFg else semantic.rejectedFg
                    val resBg = if (liveResult.passed) semantic.approvedBg else semantic.rejectedBg
                    Surface(
                        color = resBg,
                        border = BorderStroke(1.dp, resFg.copy(alpha = 0.6f)),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().testTag("sand_cone_result_box"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "نسبة الدمك: ${StationUtils.bidiIsolate("${liveResult.compactionPct}%")}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = resFg,
                                )
                                Text(
                                    text = if (liveResult.passed) "✓ ناجح (PASS)" else "✗ راسب (FAIL)",
                                    fontWeight = FontWeight.Bold,
                                    color = resFg,
                                )
                            }
                            Text(
                                text = "حجم الحفرة: ${liveResult.holeVolumeCm3} سم³ | الكثافة الجافة: ${liveResult.dryDensityGcm3} جم/سم³ | الرطوبة: ${liveResult.moisturePct}% | MDD فعال: ${liveResult.effectiveMddGcm3}",
                                style = MaterialTheme.typography.labelSmall,
                                color = resFg,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val stM = StationUtils.parseStation(stationStr) ?: 0.0
                            val linkedWirId = wirs.firstOrNull { it.roadCode == roadCode }?.id.orEmpty()
                            onSaveSoilTest(roadCode, company, layer, stM, linkedWirId, input, liveResult, operatorName)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("sand_cone_save_btn"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "حفظ نتيجة الاختبار" else "Save Soil Test")
                    }
                }
            }
        }

        item {
            Text(
                text = if (isAr) "سجل اختبارات الدمك (${soilTests.size})" else "Saved Field Tests (${soilTests.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }

        items(soilTests, key = { it.id }) { test ->
            val tFg = if (test.passed) semantic.approvedFg else semantic.rejectedFg
            val tBg = if (test.passed) semantic.approvedBg else semantic.rejectedBg
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = visualConfig.cardBorder(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("${test.testNo} • ${test.roadCode} (${StationUtils.formatStation(test.stationM)})", fontWeight = FontWeight.Bold)
                        Text(
                            "كثافة جافة ${test.dryDensity} | رطوبة ${test.moisturePct}% | MDD ${test.mdd}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        color = tBg,
                        border = BorderStroke(1.dp, tFg.copy(alpha = 0.5f)),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = StationUtils.bidiIsolate("${test.compactionPct}%"),
                            color = tFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabProctorTab(
    labTests: List<LabTestRecord>,
    isAr: Boolean,
    onSaveLabProctor: (String, String, LayerCode, Double, Double) -> Unit,
) {
    var testNo by remember { mutableStateOf("PROCTOR-02") }
    var material by remember { mutableStateOf("تربة زلطية — حجر جيري") }
    var layer by remember { mutableStateOf(LayerCode.G1) }
    var mdd by remember { mutableStateOf("2.16") }
    var omc by remember { mutableStateOf("7.5") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (isAr) "إضافة اختبار بروكتور المعملي" else "Add Lab Proctor Curve", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = testNo, onValueChange = { testNo = it }, label = { Text("رقم العينة") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = material, onValueChange = { material = it }, label = { Text("وصف المادة / المحجر") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(LayerCode.FORM, LayerCode.G1, LayerCode.G2).forEach { l ->
                            FilterChip(selected = layer == l, onClick = { layer = l }, label = { Text(l.arName) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = mdd, onValueChange = { mdd = it }, label = { Text("أقصى كثافة جافة MDD") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = omc, onValueChange = { omc = it }, label = { Text("نسبة الرطوبة المثلى OMC%") }, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            onSaveLabProctor(testNo, material, layer, mdd.toDoubleOrNull() ?: 2.14, omc.toDoubleOrNull() ?: 7.8)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(if (isAr) "حفظ منحنى بروكتور" else "Save Proctor")
                    }
                }
            }
        }

        items(labTests, key = { it.id }) { lab ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("${lab.testNo} — ${lab.materialName}", fontWeight = FontWeight.Bold)
                    Text("الطبقة: ${LayerCode.fromCode(lab.layerCode).arName} | MDD: ${lab.mdd} جم/سم³ | OMC: ${lab.omc}%")
                }
            }
        }
    }
}

@Composable
private fun CalibrationTab(
    calibration: SandConeCalibration,
    isAr: Boolean,
    onSaveCalibration: (SandConeCalibration) -> Unit,
) {
    var calBefore by remember { mutableStateOf("7100") }
    var calAfter by remember { mutableStateOf("3536") }
    var coneMass by remember { mutableStateOf(calibration.sandMassInConeG.toString()) }
    var moldVol by remember { mutableStateOf(calibration.calibrationMoldVolCm3.toString()) }
    var computedRho by remember { mutableStateOf(calibration.sandBulkDensityGcm3) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (isAr) "معايرة رمل الاختبار القياسي" else "Sand Calibration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = calBefore, onValueChange = { calBefore = it }, label = { Text("وزن الجهاز ممتلئ بالرمل (جم)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = calAfter, onValueChange = { calAfter = it }, label = { Text("وزن الجهاز بعد ملء القالب (جم)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = coneMass, onValueChange = { coneMass = it }, label = { Text("وزن الرمل داخل المخروط Mc (جم)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = moldVol, onValueChange = { moldVol = it }, label = { Text("حجم قالب المعايرة (سم³)") }, modifier = Modifier.fillMaxWidth())

                Button(
                    onClick = {
                        val rho = runCatching {
                            SandConeCalculator.calibrateSandDensity(
                                calBefore.toDoubleOrNull() ?: 7100.0,
                                calAfter.toDoubleOrNull() ?: 3536.0,
                                coneMass.toDoubleOrNull() ?: 420.0,
                                moldVol.toDoubleOrNull() ?: 2124.0,
                            )
                        }.getOrDefault(1.48)
                        computedRho = rho
                        onSaveCalibration(
                            calibration.copy(
                                sandBulkDensityGcm3 = rho,
                                sandMassInConeG = coneMass.toDoubleOrNull() ?: 420.0,
                                calibrationMoldVolCm3 = moldVol.toDoubleOrNull() ?: 2124.0,
                            ),
                        )
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    Icon(Icons.Filled.Calculate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isAr) "حساب وحفظ المعايرة" else "Compute & Save Calibration")
                }

                Text(
                    text = "كثافة الرمل الحالية (ρs): ${String.format("%.3f", computedRho)} جم/سم³",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
