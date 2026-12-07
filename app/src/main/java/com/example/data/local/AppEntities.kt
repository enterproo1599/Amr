package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.DeliverySection
import com.example.domain.LabTestRecord
import com.example.domain.LatLon
import com.example.domain.LayerCode
import com.example.domain.RoadAxis
import com.example.domain.RoadPart
import com.example.domain.RoadSide
import com.example.domain.SandConeCalibration
import com.example.domain.SegmentGrade
import com.example.domain.SoilTestRecord
import com.example.domain.StationSheetRow
import com.example.domain.TeamChatMessage
import com.example.domain.WirOutcome
import com.example.domain.WirRecord
import com.example.domain.WirSegment
import com.example.domain.WirStatus
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "local_wirs")
data class LocalWirEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val memberUidsCsv: String,
    val reqNo: String,
    val projectId: String,
    val companyId: String,
    val targetType: String,
    val roadCode: String,
    val element: String,
    val layerCode: String,
    val layerDepthM: Double,
    val fromStationM: Double,
    val toStationM: Double,
    val widthM: Double,
    val inspectionDescription: String,
    val status: String,
    val overallOutcome: String,
    val attemptNo: Int,
    val supersedesWirId: String,
    val surveyComments: String,
    val consultantComments: String,
    val qcName: String,
    val qaName: String,
    val qrToken: String,
    val segmentsJson: String,
    val version: Int,
    val updatedAtMillis: Long,
    val syncStatus: String,
    val photoUrisCsv: String = "",
)

@Entity(tableName = "local_soil_tests")
data class LocalSoilTestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val memberUidsCsv: String,
    val testNo: String,
    val wirId: String,
    val companyId: String,
    val roadCode: String,
    val layerCode: String,
    val stationM: Double,
    val dryDensity: Double,
    val moisturePct: Double,
    val mdd: Double,
    val compactionPct: Double,
    val requiredPct: Double,
    val passed: Boolean,
    val oversizeCorrected: Boolean,
    val operatorName: String,
    val createdAtMillis: Long,
    val syncStatus: String,
)

@Entity(tableName = "local_lab_tests")
data class LocalLabTestEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val memberUidsCsv: String,
    val testNo: String,
    val materialName: String,
    val layerCode: String,
    val mdd: Double,
    val omc: Double,
    val createdAtMillis: Long,
    val syncStatus: String,
)

@Entity(tableName = "local_delivery_sections")
data class LocalDeliverySectionEntity(
    @PrimaryKey val id: String,
    val company: String,
    val roadCode: String,
    val layerCode: String,
    val fromM: Double,
    val toM: Double,
    val date: String,
    val note: String,
    val source: String,
)

@Entity(tableName = "local_station_sheet")
data class LocalStationSheetRowEntity(
    @PrimaryKey val id: String,
    val roadCode: String,
    val stationM: Double,
    val easting: Double,
    val northing: Double,
    val designElev: Double,
    val measuredElev: Double?,
    val deltaElevMm: Double?,
    val withinTolerance: Boolean,
)

@Entity(tableName = "local_calibrations")
data class CalibrationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val coneSandMassG: Double,
    val calibrationMoldVolCm3: Double,
    val sandBulkDensityGcm3: Double,
    val sandMassInConeG: Double,
    val notes: String,
)

@Entity(tableName = "sync_outbox")
data class SyncOutboxEntity(
    @PrimaryKey val idempotencyKey: String,
    val entityType: String,
    val entityId: String,
    val payloadJson: String,
    val retryCount: Int,
    val lastError: String,
    val status: String,
    val createdAtMillis: Long,
)

@Entity(tableName = "local_audit_logs")
data class LocalAuditLogEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val entity: String,
    val entityId: String,
    val action: String,
    val actorRole: String,
    val summary: String,
    val createdAtMillis: Long,
)

@Entity(tableName = "local_proposals")
data class LocalProposalEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val authorName: String,
    val companyId: String,
    val rawTranscript: String,
    val structuredSummary: String,
    val targetRoadCode: String,
    val layerCode: String,
    val fromM: Double,
    val toM: Double,
    val status: String,
    val requiresCoreApproval: Boolean,
    val createdAtMillis: Long,
)

@Entity(tableName = "local_team_messages")
data class LocalTeamMessageEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val senderName: String,
    val senderRole: String,
    val body: String,
    val roadCode: String,
    val createdAtMillis: Long,
)

@Entity(tableName = "local_custom_roads")
data class LocalCustomRoadEntity(
    @PrimaryKey val code: String,
    val primaryCompany: String,
    val lengthM: Double,
    val startM: Double,
    val endM: Double,
    val partsJson: String,
    val projectId: String,
)

object LocalMappers {
    fun segmentsToJson(segments: List<WirSegment>): String {
        val arr = JSONArray()
        for (seg in segments) {
            arr.put(
                JSONObject().apply {
                    put("fromM", seg.fromM)
                    put("toM", seg.toM)
                    put("grade", seg.grade.code)
                    put("comment", seg.comment)
                },
            )
        }
        return arr.toString()
    }

    fun jsonToSegments(raw: String): List<WirSegment> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                WirSegment(
                    fromM = obj.optDouble("fromM", 0.0),
                    toM = obj.optDouble("toM", 0.0),
                    grade = SegmentGrade.fromCode(obj.optString("grade", "A")),
                    comment = obj.optString("comment", ""),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun partsToJson(parts: List<RoadPart>): String {
        val arr = JSONArray()
        parts.forEach { p ->
            val ptsArr = JSONArray()
            p.points.forEach { pt ->
                ptsArr.put(
                    JSONObject().apply {
                        put("lon", pt.lon)
                        put("lat", pt.lat)
                        put("stationM", pt.stationM)
                    },
                )
            }
            arr.put(
                JSONObject().apply {
                    put("offsetM", p.offsetM)
                    put("endM", p.endM)
                    put("points", ptsArr)
                },
            )
        }
        return arr.toString()
    }

    fun jsonToParts(raw: String): List<RoadPart> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                val ptsArr = obj.optJSONArray("points") ?: JSONArray()
                val pts = (0 until ptsArr.length()).map { j ->
                    val po = ptsArr.getJSONObject(j)
                    LatLon(
                        lon = po.optDouble("lon", 0.0),
                        lat = po.optDouble("lat", 0.0),
                        stationM = po.optDouble("stationM", 0.0),
                    )
                }
                RoadPart(
                    offsetM = obj.optDouble("offsetM", 0.0),
                    endM = obj.optDouble("endM", 0.0),
                    points = pts,
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun WirRecord.toEntity(): LocalWirEntity = LocalWirEntity(
        id = id,
        userId = userId,
        memberUidsCsv = memberUids.joinToString(","),
        reqNo = reqNo,
        projectId = projectId,
        companyId = companyId,
        targetType = targetType,
        roadCode = roadCode,
        element = element.code,
        layerCode = layerCode.code,
        layerDepthM = layerDepthM,
        fromStationM = fromStationM,
        toStationM = toStationM,
        widthM = widthM,
        inspectionDescription = inspectionDescription,
        status = status.code,
        overallOutcome = overallOutcome.code,
        attemptNo = attemptNo,
        supersedesWirId = supersedesWirId,
        surveyComments = surveyComments,
        consultantComments = consultantComments,
        qcName = qcName,
        qaName = qaName,
        qrToken = qrToken,
        segmentsJson = segmentsToJson(segments),
        version = version,
        updatedAtMillis = updatedAtMillis,
        syncStatus = syncStatus,
        photoUrisCsv = photoUris.joinToString("|"),
    )

    fun LocalWirEntity.toDomain(): WirRecord = WirRecord(
        id = id,
        userId = userId,
        memberUids = memberUidsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
        reqNo = reqNo,
        projectId = projectId,
        companyId = companyId,
        targetType = targetType,
        roadCode = roadCode,
        element = RoadSide.fromCode(element),
        layerCode = LayerCode.fromCode(layerCode),
        layerDepthM = layerDepthM,
        fromStationM = fromStationM,
        toStationM = toStationM,
        widthM = widthM,
        inspectionDescription = inspectionDescription,
        status = WirStatus.fromCode(status),
        overallOutcome = WirOutcome.fromCode(overallOutcome),
        attemptNo = attemptNo,
        supersedesWirId = supersedesWirId,
        surveyComments = surveyComments,
        consultantComments = consultantComments,
        qcName = qcName,
        qaName = qaName,
        qrToken = qrToken,
        segments = jsonToSegments(segmentsJson),
        version = version,
        updatedAtMillis = updatedAtMillis,
        syncStatus = syncStatus,
        photoUris = photoUrisCsv.split('|').map { it.trim() }.filter { it.isNotEmpty() },
    )

    fun SoilTestRecord.toEntity(syncStatus: String = "SYNCED"): LocalSoilTestEntity =
        LocalSoilTestEntity(
            id = id,
            userId = userId,
            memberUidsCsv = memberUids.joinToString(","),
            testNo = testNo,
            wirId = wirId,
            companyId = companyId,
            roadCode = roadCode,
            layerCode = layerCode,
            stationM = stationM,
            dryDensity = dryDensity,
            moisturePct = moisturePct,
            mdd = mdd,
            compactionPct = compactionPct,
            requiredPct = requiredPct,
            passed = passed,
            oversizeCorrected = oversizeCorrected,
            operatorName = operatorName,
            createdAtMillis = createdAtMillis,
            syncStatus = syncStatus,
        )

    fun LocalSoilTestEntity.toDomain(): SoilTestRecord = SoilTestRecord(
        id = id,
        userId = userId,
        memberUids = memberUidsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
        testNo = testNo,
        wirId = wirId,
        companyId = companyId,
        roadCode = roadCode,
        layerCode = layerCode,
        stationM = stationM,
        dryDensity = dryDensity,
        moisturePct = moisturePct,
        mdd = mdd,
        compactionPct = compactionPct,
        requiredPct = requiredPct,
        passed = passed,
        oversizeCorrected = oversizeCorrected,
        operatorName = operatorName,
        createdAtMillis = createdAtMillis,
    )

    fun LabTestRecord.toEntity(syncStatus: String = "SYNCED"): LocalLabTestEntity =
        LocalLabTestEntity(
            id = id,
            userId = userId,
            memberUidsCsv = memberUids.joinToString(","),
            testNo = testNo,
            materialName = materialName,
            layerCode = layerCode,
            mdd = mdd,
            omc = omc,
            createdAtMillis = createdAtMillis,
            syncStatus = syncStatus,
        )

    fun LocalLabTestEntity.toDomain(): LabTestRecord = LabTestRecord(
        id = id,
        userId = userId,
        memberUids = memberUidsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
        testNo = testNo,
        materialName = materialName,
        layerCode = layerCode,
        mdd = mdd,
        omc = omc,
        createdAtMillis = createdAtMillis,
    )

    fun DeliverySection.toEntity(): LocalDeliverySectionEntity =
        LocalDeliverySectionEntity(id, company, roadCode, layerCode, fromM, toM, date, note, source)

    fun LocalDeliverySectionEntity.toDomain(): DeliverySection =
        DeliverySection(id, company, roadCode, layerCode, fromM, toM, date, note, source)

    fun StationSheetRow.toEntity(): LocalStationSheetRowEntity =
        LocalStationSheetRowEntity(id, roadCode, stationM, easting, northing, designElev, measuredElev, deltaElevMm, withinTolerance)

    fun LocalStationSheetRowEntity.toDomain(): StationSheetRow =
        StationSheetRow(id, roadCode, stationM, easting, northing, designElev, measuredElev, deltaElevMm, withinTolerance)

    fun SandConeCalibration.toEntity(): CalibrationEntity =
        CalibrationEntity(id, name, coneSandMassG, calibrationMoldVolCm3, sandBulkDensityGcm3, sandMassInConeG, notes)

    fun CalibrationEntity.toDomain(): SandConeCalibration =
        SandConeCalibration(id, name, coneSandMassG, calibrationMoldVolCm3, sandBulkDensityGcm3, sandMassInConeG, notes)

    fun TeamChatMessage.toEntity(): LocalTeamMessageEntity =
        LocalTeamMessageEntity(id, userId, senderName, senderRole, body, roadCode, createdAtMillis)

    fun LocalTeamMessageEntity.toDomain(): TeamChatMessage =
        TeamChatMessage(id, userId, senderName, senderRole, body, roadCode, createdAtMillis)

    fun RoadAxis.toCustomEntity(): LocalCustomRoadEntity = LocalCustomRoadEntity(
        code = code,
        primaryCompany = primaryCompany,
        lengthM = lengthM,
        startM = startM,
        endM = endM,
        partsJson = partsToJson(parts),
        projectId = projectId,
    )

    fun LocalCustomRoadEntity.toDomain(): RoadAxis = RoadAxis(
        code = code,
        lengthM = lengthM,
        startM = startM,
        endM = endM,
        parts = jsonToParts(partsJson),
        primaryCompany = primaryCompany,
        projectId = projectId,
    )
}
