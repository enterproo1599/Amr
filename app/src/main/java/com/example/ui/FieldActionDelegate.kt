package com.example.ui

import com.example.data.ai.AiCopilotRepository
import com.example.data.local.AppDao
import com.example.data.local.LocalAuditLogEntity
import com.example.data.local.LocalMappers.toEntity
import com.example.data.local.LocalProposalEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.remote.FirestoreRepository
import com.example.data.local.LocalTeamMessageEntity
import com.example.data.local.LocalMappers.toCustomEntity
import com.example.domain.DeliverySection
import com.example.domain.IngestionParsers
import com.example.domain.LayerCode
import com.example.domain.ParsedLineItem
import com.example.domain.RoadAxis
import com.example.domain.StationUtils
import com.example.domain.UserRole
import java.util.UUID

/**
 * Modular delegate handling ingestion deduplication, KMZ/KML/DXF parsing,
 * voice proposal structuring, and outbox flushing so MainViewModel stays concise (<= 600 lines).
 */
class FieldActionDelegate(
    private val userId: String,
    private val dao: AppDao,
    private val firestoreRepo: FirestoreRepository,
    private val aiRepo: AiCopilotRepository,
) {
    suspend fun commitParsedDeliveries(
        items: List<ParsedLineItem>,
        actorRoleCode: String,
    ): Int {
        if (items.isEmpty()) return 0
        val entities = items.map { item ->
            val dedupeId = IngestionParsers.computeDeliveryDedupeId(
                company = item.company,
                roadCode = item.roadCode,
                layerCode = item.layerCode.code,
                fromM = item.fromM,
                toM = item.toM,
                date = item.date,
            )
            DeliverySection(
                id = dedupeId,
                company = item.company,
                roadCode = item.roadCode,
                layerCode = item.layerCode.code,
                fromM = item.fromM,
                toM = item.toM,
                date = item.date,
                note = "استيراد واتساب",
                source = "WHATSAPP",
            ).toEntity()
        }
        dao.upsertDeliverySections(entities)
        recordAudit("DELIVERY_IMPORT", "batch", "CREATE", actorRoleCode, "استيراد ${items.size} قطاع من الواتساب (تحديث مدمج بدون تكرار)")
        return items.size
    }

    suspend fun importCsvDeliveries(
        csvText: String,
        actorRoleCode: String,
    ): Pair<Int, Int> {
        val (sections, errors) = IngestionParsers.parseDeliveryCsv(csvText)
        if (sections.isNotEmpty()) {
            dao.upsertDeliverySections(sections.map { it.toEntity() })
            recordAudit("DELIVERY_CSV", "csv", "CREATE", actorRoleCode, "استيراد ${sections.size} سجل CSV")
        }
        return sections.size to errors.size
    }

    suspend fun importDxfText(
        dxfText: String,
        actorRoleCode: String,
    ): List<RoadAxis> {
        val parsed = IngestionParsers.parseDxfPolylines(dxfText)
        if (parsed.isNotEmpty()) {
            recordAudit("DXF_IMPORT", "roads", "CREATE", actorRoleCode, "استيراد ${parsed.size} محور من DXF")
        }
        return parsed
    }

    suspend fun importKmlOrKmz(
        fileName: String,
        bytes: ByteArray,
        actorRoleCode: String,
    ): List<RoadAxis> {
        val parsed = if (fileName.endsWith(".kmz", ignoreCase = true)) {
            IngestionParsers.parseKmzBytes(bytes)
        } else {
            IngestionParsers.parseKmlText(bytes.toString(Charsets.UTF_8))
        }
        if (parsed.isNotEmpty()) {
            recordAudit("KMZ_IMPORT", fileName, "CREATE", actorRoleCode, "استيراد ${parsed.size} مسار من $fileName")
        }
        return parsed
    }

    suspend fun submitVoiceProposal(
        transcript: String,
        authorName: String,
        companyId: String,
        actorRoleCode: String,
        aiEnabled: Boolean,
        contextSummary: String,
    ): LocalProposalEntity {
        val draft = aiRepo.structureVoiceProposal(
            transcript = transcript,
            aiEnabled = aiEnabled,
            projectContextSummary = contextSummary,
        )
        val id = "prop_${UUID.randomUUID().toString().take(10)}"
        val entity = LocalProposalEntity(
            id = id,
            userId = userId,
            authorName = authorName,
            companyId = companyId,
            rawTranscript = transcript,
            structuredSummary = draft.summary,
            targetRoadCode = draft.roadCode,
            layerCode = draft.layerCode,
            fromM = draft.fromM,
            toM = draft.toM,
            status = "PENDING_ADMIN",
            requiresCoreApproval = draft.requiresCoreApproval,
            createdAtMillis = System.currentTimeMillis(),
        )
        dao.upsertProposal(entity)
        recordAudit("VOICE_PROPOSAL", id, "CREATE", actorRoleCode, draft.summary)
        return entity
    }

    suspend fun decideProposalAdmin(
        proposal: LocalProposalEntity,
        approve: Boolean,
        actorRoleCode: String,
    ) {
        val nextStatus = if (approve) "APPROVED" else "REJECTED"
        dao.upsertProposal(proposal.copy(status = nextStatus))
        if (approve && !proposal.requiresCoreApproval && proposal.toM > proposal.fromM) {
            val dedupeId = IngestionParsers.computeDeliveryDedupeId(
                company = proposal.companyId.ifBlank { "الخليج" },
                roadCode = proposal.targetRoadCode,
                layerCode = LayerCode.fromCode(proposal.layerCode).code,
                fromM = proposal.fromM,
                toM = proposal.toM,
                date = "PROPOSAL",
            )
            dao.upsertDeliverySections(
                listOf(
                    DeliverySection(
                        id = dedupeId,
                        company = proposal.companyId.ifBlank { "الخليج" },
                        roadCode = proposal.targetRoadCode,
                        layerCode = LayerCode.fromCode(proposal.layerCode).code,
                        fromM = proposal.fromM,
                        toM = proposal.toM,
                        date = "معتمد من الملاحظات",
                        note = proposal.structuredSummary,
                        source = "VOICE_PROPOSAL",
                    ).toEntity(),
                ),
            )
        }
        recordAudit(
            "VOICE_PROPOSAL",
            proposal.id,
            if (approve) "APPROVE" else "REJECT",
            actorRoleCode,
            "${proposal.targetRoadCode} ${StationUtils.formatStationRange(proposal.fromM, proposal.toM)} -> $nextStatus",
        )
    }

    suspend fun recordAudit(
        entity: String,
        entityId: String,
        action: String,
        actorRole: String,
        summary: String,
    ) {
        val logId = "aud_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        dao.insertAuditLog(
            LocalAuditLogEntity(
                id = logId,
                userId = userId,
                entity = entity,
                entityId = entityId,
                action = action,
                actorRole = actorRole,
                summary = summary,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
        firestoreRepo.appendAuditLog(
            uid = userId,
            logId = logId,
            entity = entity,
            entityId = entityId,
            action = action,
            actorRole = actorRole,
            summary = summary,
        )
    }

    suspend fun createAndSubmitWir(
        projectId: String,
        roadCode: String,
        company: String,
        layer: LayerCode,
        side: com.example.domain.RoadSide,
        fromM: Double,
        toM: Double,
        depthM: Double,
        widthM: Double,
        description: String,
        submitImmediately: Boolean,
        supersedesWirId: String,
        attemptNo: Int,
        bypassPrerequisite: Boolean,
        qcName: String,
        actorRoleCode: String,
        photoUris: List<String> = emptyList(),
    ): String {
        val id = "wir_${UUID.randomUUID().toString().take(10)}"
        val reqNo = "WIR-${roadCode.replace(" ", "")}-${System.currentTimeMillis() % 10000}"
        val record = com.example.domain.WirRecord(
            id = id,
            userId = userId,
            memberUids = listOf(userId),
            reqNo = reqNo,
            projectId = projectId,
            companyId = company.ifBlank { "الخليج" },
            roadCode = roadCode,
            element = side,
            layerCode = layer,
            layerDepthM = depthM,
            fromStationM = fromM,
            toStationM = toM,
            widthM = widthM,
            inspectionDescription = description,
            status = if (submitImmediately) com.example.domain.WirStatus.SUBMITTED else com.example.domain.WirStatus.DRAFT,
            overallOutcome = com.example.domain.WirOutcome.PENDING,
            attemptNo = attemptNo,
            supersedesWirId = supersedesWirId,
            qcName = qcName,
            qrToken = "QR-$reqNo",
            syncStatus = "PENDING",
            photoUris = photoUris,
        )
        dao.upsertWir(record.toEntity())
        val res = firestoreRepo.createWir(record, userId)
        val msg = if (res.isSuccess) {
            dao.upsertWir(record.copy(syncStatus = "SYNCED").toEntity())
            "تم حفظ وإرسال طلب الفحص $reqNo"
        } else {
            enqueueOutbox("wir_create_$id", "WIR_CREATE", id, res.exceptionOrNull()?.message)
            "تم الحفظ محلياً (قائمة الانتظار للمزامنة): $reqNo"
        }
        recordAudit(
            entity = "WIR",
            entityId = id,
            action = if (submitImmediately) "SUBMIT" else "CREATE",
            actorRole = actorRoleCode,
            summary = "$reqNo | $roadCode ${StationUtils.formatStationRange(fromM, toM)} (${layer.arName})${if (bypassPrerequisite) " [تجاوز استثنائي]" else ""}",
        )
        return msg
    }

    suspend fun decideWirWithSegments(
        wir: com.example.domain.WirRecord,
        segments: List<com.example.domain.WirSegment>,
        surveyComments: String,
        consultantComments: String,
        qaName: String,
        actorRoleCode: String,
    ): String {
        val tiled = com.example.domain.WirEngine.tileSegments(wir.fromStationM, wir.toStationM, segments)
        val outcome = com.example.domain.WirEngine.deriveOverallOutcome(tiled)
        val updated = wir.copy(
            status = com.example.domain.WirStatus.DECIDED,
            overallOutcome = outcome,
            segments = tiled,
            surveyComments = surveyComments,
            consultantComments = consultantComments,
            qaName = qaName,
            qrToken = wir.qrToken.ifBlank { "QR-${wir.reqNo}" },
            version = wir.version + 1,
            updatedAtMillis = System.currentTimeMillis(),
            syncStatus = "PENDING",
        )
        dao.upsertWir(updated.toEntity())
        val res = firestoreRepo.updateWir(updated)
        if (res.isSuccess) dao.upsertWir(updated.copy(syncStatus = "SYNCED").toEntity())
        else enqueueOutbox("wir_upd_${wir.id}_${updated.version}", "WIR_UPDATE", wir.id, res.exceptionOrNull()?.message)
        recordAudit("WIR", wir.id, "DECIDE", actorRoleCode, "${wir.reqNo} -> ${outcome.arName} (${tiled.size} قطاعات)")
        return outcome.arName
    }

    suspend fun saveSandConeTest(
        roadCode: String,
        company: String,
        layer: com.example.domain.LayerCode,
        stationM: Double,
        wirId: String,
        input: com.example.domain.SandConeInput,
        result: com.example.domain.SandConeResult,
        operatorName: String,
        actorRoleCode: String,
    ): String {
        val id = "soil_${UUID.randomUUID().toString().take(10)}"
        val testNo = "SC-${roadCode.replace(" ", "")}-${System.currentTimeMillis() % 10000}"
        val rec = com.example.domain.SoilTestRecord(
            id = id,
            userId = userId,
            memberUids = listOf(userId),
            testNo = testNo,
            wirId = wirId,
            companyId = company.ifBlank { "الخليج" },
            roadCode = roadCode,
            layerCode = layer.code,
            stationM = stationM,
            dryDensity = result.dryDensityGcm3,
            moisturePct = result.moisturePct,
            mdd = result.effectiveMddGcm3,
            compactionPct = result.compactionPct,
            requiredPct = input.requiredCompactionPct,
            passed = result.passed,
            oversizeCorrected = input.oversizeCorrected,
            operatorName = operatorName,
        )
        dao.upsertSoilTest(rec.toEntity("PENDING"))
        val res = firestoreRepo.createSoilTest(rec, userId)
        if (res.isSuccess) dao.upsertSoilTest(rec.toEntity("SYNCED"))
        else enqueueOutbox("soil_$id", "SOIL_CREATE", id, res.exceptionOrNull()?.message)
        recordAudit(
            "SOIL_TEST",
            id,
            "CREATE",
            actorRoleCode,
            "$testNo | $roadCode ${StationUtils.formatStation(stationM)} | ${result.compactionPct}% (${if (result.passed) "ناجح" else "راسب"})",
        )
        return testNo
    }

    suspend fun saveLabProctorTest(
        testNo: String,
        materialName: String,
        layer: LayerCode,
        mdd: Double,
        omc: Double,
        actorRoleCode: String,
    ): String {
        val id = "lab_${UUID.randomUUID().toString().take(10)}"
        val rec = com.example.domain.LabTestRecord(
            id = id,
            userId = userId,
            memberUids = listOf(userId),
            testNo = testNo.ifBlank { "LAB-${System.currentTimeMillis() % 1000}" },
            materialName = materialName,
            layerCode = layer.code,
            mdd = mdd,
            omc = omc,
        )
        dao.upsertLabTest(rec.toEntity("PENDING"))
        val res = firestoreRepo.createLabTest(rec, userId)
        if (res.isSuccess) dao.upsertLabTest(rec.toEntity("SYNCED"))
        recordAudit("LAB_TEST", id, "CREATE", actorRoleCode, "${rec.testNo} MDD=$mdd OMC=$omc%")
        return rec.testNo
    }

    suspend fun flushOutbox(
        wirs: List<com.example.domain.WirRecord>,
        soilTests: List<com.example.domain.SoilTestRecord>,
    ): Int {
        val pending = dao.getPendingOutbox()
        var syncedCount = 0
        for (item in pending) {
            val res: Result<Unit> = when (item.entityType) {
                "WIR_CREATE" -> wirs.firstOrNull { it.id == item.entityId }?.let { firestoreRepo.createWir(it, userId) } ?: Result.success(Unit)
                "WIR_UPDATE" -> wirs.firstOrNull { it.id == item.entityId }?.let { firestoreRepo.updateWir(it) } ?: Result.success(Unit)
                "SOIL_CREATE" -> soilTests.firstOrNull { it.id == item.entityId }?.let { firestoreRepo.createSoilTest(it, userId) } ?: Result.success(Unit)
                else -> Result.success(Unit)
            }
            if (res.isSuccess) {
                dao.deleteOutbox(item.idempotencyKey)
                syncedCount++
            } else {
                val nextRetries = item.retryCount + 1
                dao.upsertOutbox(
                    item.copy(
                        retryCount = nextRetries,
                        lastError = res.exceptionOrNull()?.message ?: "Retry failed",
                        status = if (nextRetries >= 3) "NEEDS_ATTENTION" else "PENDING",
                    ),
                )
            }
        }
        return syncedCount
    }

    suspend fun sendTeamMessage(
        senderName: String,
        senderRole: String,
        body: String,
        roadCode: String,
    ) {
        val clean = body.trim().take(1000)
        if (clean.isEmpty()) return
        val id = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        dao.insertTeamMessage(
            LocalTeamMessageEntity(
                id = id,
                userId = userId,
                senderName = senderName.ifBlank { "مهندس" },
                senderRole = senderRole,
                body = clean,
                roadCode = roadCode.trim().uppercase(),
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun saveCustomRoad(
        road: RoadAxis,
        actorRoleCode: String,
    ) {
        dao.upsertCustomRoad(road.toCustomEntity())
        recordAudit("CAD_ROAD", road.code, "UPSERT", actorRoleCode, "${road.code} (${road.startM.toInt()} -> ${road.endM.toInt()} م)")
    }

    suspend fun deleteCustomRoad(code: String, actorRoleCode: String) {
        dao.deleteCustomRoad(code)
        recordAudit("CAD_ROAD", code, "DELETE", actorRoleCode, "حذف المحور المخصص $code")
    }

    suspend fun enqueueOutbox(
        key: String,
        entityType: String,
        entityId: String,
        error: String?,
    ) {
        dao.upsertOutbox(
            SyncOutboxEntity(
                idempotencyKey = key,
                entityType = entityType,
                entityId = entityId,
                payloadJson = entityId,
                retryCount = 0,
                lastError = error ?: "Offline",
                status = "PENDING",
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
    }
}
