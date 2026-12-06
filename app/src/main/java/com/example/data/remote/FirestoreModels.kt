package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.LocalMappers
import com.example.domain.Affiliation
import com.example.domain.LabTestRecord
import com.example.domain.LayerCode
import com.example.domain.RoadSide
import com.example.domain.SoilTestRecord
import com.example.domain.UserRole
import com.example.domain.WirOutcome
import com.example.domain.WirRecord
import com.example.domain.WirStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FsUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val affiliation: String = Affiliation.GUEST.code,
    val entityName: String = "ضيف",
    val role: String = UserRole.GUEST.code,
    val companyId: String = "",
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("userId", userId)
        put("displayName", displayName)
        if (!email.isNullOrBlank()) put("email", email)
        put("affiliation", affiliation)
        put("entityName", entityName)
        put("role", role)
        put("companyId", companyId)
        put("active", active)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class FsWir(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberUids: List<String> = emptyList(),
    val reqNo: String = "",
    val projectId: String = "P1_154KM",
    val companyId: String = "",
    val targetType: String = "ROAD_SEGMENT",
    val roadCode: String = "",
    val element: String = RoadSide.BOTH.code,
    val layerCode: String = LayerCode.FORM.code,
    val layerDepthM: Double? = null,
    val fromStationM: Double = 0.0,
    val toStationM: Double = 100.0,
    val widthM: Double? = null,
    val inspectionDescription: String? = null,
    val status: String = WirStatus.DRAFT.code,
    val overallOutcome: String = WirOutcome.PENDING.code,
    val attemptNo: Int = 1,
    val supersedesWirId: String? = null,
    val surveyComments: String? = null,
    val consultantComments: String? = null,
    val qcName: String? = null,
    val qaName: String? = null,
    val qrToken: String? = null,
    val segmentsJson: String? = null,
    val version: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): WirRecord = WirRecord(
        id = id,
        userId = userId,
        memberUids = memberUids,
        reqNo = reqNo,
        projectId = projectId,
        companyId = companyId,
        targetType = targetType,
        roadCode = roadCode,
        element = RoadSide.fromCode(element),
        layerCode = LayerCode.fromCode(layerCode),
        layerDepthM = layerDepthM ?: 0.25,
        fromStationM = fromStationM,
        toStationM = toStationM,
        widthM = widthM ?: 10.0,
        inspectionDescription = inspectionDescription.orEmpty(),
        status = WirStatus.fromCode(status),
        overallOutcome = WirOutcome.fromCode(overallOutcome),
        attemptNo = attemptNo,
        supersedesWirId = supersedesWirId.orEmpty(),
        surveyComments = surveyComments.orEmpty(),
        consultantComments = consultantComments.orEmpty(),
        qcName = qcName.orEmpty(),
        qaName = qaName.orEmpty(),
        qrToken = qrToken.orEmpty(),
        segments = LocalMappers.jsonToSegments(segmentsJson.orEmpty()),
        version = version,
        updatedAtMillis = updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
        syncStatus = "SYNCED",
    )

    companion object {
        fun toCreateMap(wir: WirRecord, uid: String): Map<String, Any> = buildMap {
            val members = (wir.memberUids + uid).distinct().take(20)
            put("userId", uid)
            put("memberUids", members)
            put("reqNo", wir.reqNo.take(80))
            put("projectId", wir.projectId.take(64))
            put("companyId", wir.companyId.ifBlank { "GENERAL" }.take(64))
            put("targetType", wir.targetType)
            put("roadCode", wir.roadCode.take(40))
            put("element", wir.element.code)
            put("layerCode", wir.layerCode.code)
            put("layerDepthM", wir.layerDepthM.coerceIn(0.0, 10.0))
            put("fromStationM", wir.fromStationM.coerceAtLeast(0.0))
            put("toStationM", wir.toStationM.coerceAtLeast(wir.fromStationM + 1.0))
            put("widthM", wir.widthM.coerceIn(0.0, 200.0))
            if (wir.inspectionDescription.isNotBlank()) put("inspectionDescription", wir.inspectionDescription.take(300))
            put("status", wir.status.code)
            put("overallOutcome", wir.overallOutcome.code)
            put("attemptNo", wir.attemptNo.coerceIn(1, 100))
            if (wir.supersedesWirId.isNotBlank()) put("supersedesWirId", wir.supersedesWirId.take(128))
            if (wir.surveyComments.isNotBlank()) put("surveyComments", wir.surveyComments.take(2000))
            if (wir.consultantComments.isNotBlank()) put("consultantComments", wir.consultantComments.take(2000))
            if (wir.qcName.isNotBlank()) put("qcName", wir.qcName.take(100))
            if (wir.qaName.isNotBlank()) put("qaName", wir.qaName.take(100))
            if (wir.qrToken.isNotBlank()) put("qrToken", wir.qrToken.take(128))
            val segJson = LocalMappers.segmentsToJson(wir.segments)
            if (wir.segments.isNotEmpty() && segJson.length <= 8000) put("segmentsJson", segJson)
            put("version", wir.version.coerceAtLeast(1))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        fun toUpdateMap(wir: WirRecord, nextVersion: Int): Map<String, Any> = buildMap {
            put("status", wir.status.code)
            put("overallOutcome", wir.overallOutcome.code)
            put("surveyComments", wir.surveyComments.take(2000))
            put("consultantComments", wir.consultantComments.take(2000))
            put("qcName", wir.qcName.take(100))
            put("qaName", wir.qaName.take(100))
            if (wir.qrToken.isNotBlank()) put("qrToken", wir.qrToken.take(128))
            val segJson = LocalMappers.segmentsToJson(wir.segments)
            if (segJson.length <= 8000) put("segmentsJson", segJson)
            put("version", nextVersion)
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FsSoilTest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberUids: List<String> = emptyList(),
    val testNo: String = "",
    val wirId: String = "",
    val companyId: String = "",
    val roadCode: String = "",
    val layerCode: String = "",
    val stationM: Double = 0.0,
    val dryDensity: Double = 1.9,
    val moisturePct: Double = 8.0,
    val mdd: Double = 2.0,
    val compactionPct: Double = 95.0,
    val requiredPct: Double = 95.0,
    val passed: Boolean = true,
    val oversizeCorrected: Boolean = false,
    val operatorName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): SoilTestRecord = SoilTestRecord(
        id = id,
        userId = userId,
        memberUids = memberUids,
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
        operatorName = operatorName.orEmpty(),
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )

    companion object {
        fun toCreateMap(test: SoilTestRecord, uid: String): Map<String, Any> = buildMap {
            val members = (test.memberUids + uid).distinct().take(20)
            put("userId", uid)
            put("memberUids", members)
            put("testNo", test.testNo.take(64))
            put("wirId", test.wirId.take(128))
            put("companyId", test.companyId.ifBlank { "GENERAL" }.take(64))
            put("roadCode", test.roadCode.take(40))
            put("layerCode", test.layerCode.take(40))
            put("stationM", test.stationM.coerceAtLeast(0.0))
            put("dryDensity", test.dryDensity.coerceIn(0.1, 4.0))
            put("moisturePct", test.moisturePct.coerceIn(0.0, 100.0))
            put("mdd", test.mdd.coerceIn(0.1, 4.0))
            put("compactionPct", test.compactionPct.coerceIn(0.0, 200.0))
            put("requiredPct", test.requiredPct.coerceIn(50.0, 110.0))
            put("passed", test.passed)
            put("oversizeCorrected", test.oversizeCorrected)
            if (test.operatorName.isNotBlank()) put("operatorName", test.operatorName.take(100))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FsLabTest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberUids: List<String> = emptyList(),
    val testNo: String = "",
    val materialName: String = "",
    val layerCode: String = "",
    val mdd: Double = 2.1,
    val omc: Double = 8.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toDomain(): LabTestRecord = LabTestRecord(
        id = id,
        userId = userId,
        memberUids = memberUids,
        testNo = testNo,
        materialName = materialName,
        layerCode = layerCode,
        mdd = mdd,
        omc = omc,
        createdAtMillis = createdAt?.toDate()?.time ?: System.currentTimeMillis(),
    )

    companion object {
        fun toCreateMap(test: LabTestRecord, uid: String): Map<String, Any> = buildMap {
            val members = (test.memberUids + uid).distinct().take(20)
            put("userId", uid)
            put("memberUids", members)
            put("testNo", test.testNo.take(64))
            put("materialName", test.materialName.take(120))
            put("layerCode", test.layerCode.take(40))
            put("mdd", test.mdd.coerceIn(0.1, 4.0))
            put("omc", test.omc.coerceIn(0.0, 100.0))
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FsAuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entity: String = "",
    val entityId: String = "",
    val action: String = "",
    val actorRole: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)
