package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.GeoProjection
import com.example.domain.LatLon
import com.example.domain.RoadAxis
import com.example.domain.RoadPart
import java.util.Locale

@Composable
fun CadRoadEditorDialog(
    initialRoad: RoadAxis?,
    isAr: Boolean,
    onDismiss: () -> Unit,
    onSaveRoad: (RoadAxis) -> Unit,
) {
    val firstPt = initialRoad?.parts?.firstOrNull()?.points?.firstOrNull()
    val lastPt = initialRoad?.parts?.lastOrNull()?.points?.lastOrNull()

    var code by remember(initialRoad) { mutableStateOf(initialRoad?.code ?: "SR_NEW1") }
    var company by remember(initialRoad) { mutableStateOf(initialRoad?.primaryCompany?.ifBlank { "الخليج" } ?: "الخليج") }
    var startMStr by remember(initialRoad) { mutableStateOf((initialRoad?.startM ?: 0.0).toInt().toString()) }
    var endMStr by remember(initialRoad) { mutableStateOf((initialRoad?.endM ?: 500.0).toInt().toString()) }
    var startLatStr by remember(initialRoad) { mutableStateOf((firstPt?.lat ?: 28.2200).toString()) }
    var startLonStr by remember(initialRoad) { mutableStateOf((firstPt?.lon ?: 29.9000).toString()) }
    var endLatStr by remember(initialRoad) { mutableStateOf((lastPt?.lat ?: 28.2240).toString()) }
    var endLonStr by remember(initialRoad) { mutableStateOf((lastPt?.lon ?: 29.9040).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "محرر مسارات CAD السريع" else "Quick CAD Corridor Editor") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text(if (isAr) "كود المحور (مثلاً SR12)" else "Road Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cad_code_input"),
                )
                OutlinedTextField(
                    value = company,
                    onValueChange = { company = it },
                    label = { Text(if (isAr) "الشركة المنفذة" else "Contractor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startMStr,
                        onValueChange = { startMStr = it },
                        label = { Text(if (isAr) "محطة البداية (م)" else "Start (m)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = endMStr,
                        onValueChange = { endMStr = it },
                        label = { Text(if (isAr) "محطة النهاية (م)" else "End (m)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startLatStr, onValueChange = { startLatStr = it }, label = { Text("Start Lat") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = startLonStr, onValueChange = { startLonStr = it }, label = { Text("Start Lon") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = endLatStr, onValueChange = { endLatStr = it }, label = { Text("End Lat") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endLonStr, onValueChange = { endLonStr = it }, label = { Text("End Lon") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanCode = code.trim().uppercase(Locale.US)
                    if (cleanCode.isBlank()) return@Button
                    val startLat = startLatStr.toDoubleOrNull() ?: 28.2200
                    val startLon = startLonStr.toDoubleOrNull() ?: 29.9000
                    val endLat = endLatStr.toDoubleOrNull() ?: 28.2240
                    val endLon = endLonStr.toDoubleOrNull() ?: 29.9040
                    val sM = startMStr.toDoubleOrNull() ?: 0.0
                    val geoLen = GeoProjection.haversineMeters(startLat, startLon, endLat, endLon).coerceAtLeast(50.0)
                    val eM = (endMStr.toDoubleOrNull() ?: (sM + geoLen)).coerceAtLeast(sM + 10.0)
                    val total = (eM - sM).coerceAtLeast(10.0)
                    val road = RoadAxis(
                        code = cleanCode,
                        lengthM = total,
                        startM = sM,
                        endM = eM,
                        parts = listOf(
                            RoadPart(
                                offsetM = sM,
                                endM = eM,
                                points = listOf(
                                    LatLon(lon = startLon, lat = startLat, stationM = sM),
                                    LatLon(lon = endLon, lat = endLat, stationM = eM),
                                ),
                            ),
                        ),
                        primaryCompany = company.trim(),
                        projectId = initialRoad?.projectId ?: "P1_154KM",
                    )
                    onSaveRoad(road)
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("cad_save_btn"),
            ) {
                Text(if (isAr) "حفظ وتحديث الخريطة" else "Save Corridor")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        },
    )
}
