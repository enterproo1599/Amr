package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GroundTruthBundle
import com.example.data.GroundTruthLoader
import com.example.data.ai.AiCopilotRepository
import com.example.data.local.AppDatabase
import com.example.data.local.LocalAuditLogEntity
import com.example.data.local.LocalMappers
import com.example.data.local.LocalMappers.toDomain
import com.example.data.local.LocalMappers.toEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.SettingsRepository
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.FsUserProfile
import com.example.domain.Affiliation
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.domain.DeliverySection
import com.example.domain.DigitDisplayMode
import com.example.domain.GeoProjection
import com.example.domain.IngestionParsers
import com.example.domain.LabTestRecord
import com.example.domain.LayerCode
import com.example.domain.ParsedLineItem
import com.example.domain.ParsedMessageBatch
import com.example.domain.ProjectConstants
import com.example.domain.RoadAxis
import com.example.domain.RoadProgressSummary
import com.example.domain.RoadSide
import com.example.domain.SandConeCalibration
import com.example.domain.SandConeInput
import com.example.domain.SegmentGrade
import com.example.domain.SnapResult
import com.example.domain.SoilTestRecord
import com.example.domain.StationSheetRow
import com.example.domain.StationUtils
import com.example.domain.UserRole
import com.example.domain.UxMode
import com.example.domain.WirEngine
import com.example.domain.WirOutcome
import com.example.domain.WirRecord
import com.example.domain.WirSegment
import com.example.domain.WirStatus
import com.example.domain.WirValidationResult
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class MainViewModel(
    application: Application,
    val user: FirebaseUser,
    private val firestoreRepo: FirestoreRepository,
    private val settingsRepo: SettingsRepository,
    private val aiRepo: AiCopilotRepository = AiCopilotRepository(),
) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).appDao()

    private val _groundTruth = MutableStateFlow<GroundTruthBundle?>(null)
    val groundTruth: StateFlow<GroundTruthBundle?> = _groundTruth.asStateFlow()

    private val _extraRoads = MutableStateFlow<List<RoadAxis>>(emptyList())

    val allRoads: StateFlow<List<RoadAxis>> = combine(_groundTruth, _extraRoads) { gt, extra ->
        (gt?.roads.orEmpty() + extra).distinctBy { it.code }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val preferences: StateFlow<AppPreferences> = settingsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    val userProfile: StateFlow<FsUserProfile?> = firestoreRepo.observeUserProfile(user.uid)
        .catch { cause ->
            val unwrapped = FirestoreRepository.unwrapFirestoreError(cause)
            if (unwrapped is CancellationException) throw unwrapped
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val isCreatorEmail: Boolean =
        user.isEmailVerified && user.email.equals(AppCredits.SUPER_ADMIN_EMAIL, ignoreCase = true)

    val allUsersForAdmin: StateFlow<List<FsUserProfile>> =
        if (isCreatorEmail) {
            firestoreRepo.observeAllUsersForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    val wirs: StateFlow<List<WirRecord>> = dao.observeWirs()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val soilTests: StateFlow<List<SoilTestRecord>> = dao.observeSoilTests()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val labTests: StateFlow<List<LabTestRecord>> = dao.observeLabTests()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val deliverySections: StateFlow<List<DeliverySection>> = dao.observeDeliverySections()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val stationRows: StateFlow<List<StationSheetRow>> = dao.observeStationSheetRows()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val calibrations: StateFlow<List<SandConeCalibration>> = dao.observeCalibrations()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val outboxItems: StateFlow<List<SyncOutboxEntity>> = dao.observeOutbox()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val auditLogs: StateFlow<List<LocalAuditLogEntity>> = dao.observeAuditLogs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roadProgressMap: StateFlow<Map<String, RoadProgressSummary>> =
        combine(allRoads, deliverySections, wirs) { roads, secs, wirList ->
            roads.associate { road ->
                road.code to WirEngine.computeRoadProgress(road, secs, wirList)
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _selectedRoadCode = MutableStateFlow<String?>(null)
    val selectedRoadCode: StateFlow<String?> = _selectedRoadCode.asStateFlow()

    private val _gpsSnap = MutableStateFlow<SnapResult?>(null)
    val gpsSnap: StateFlow<SnapResult?> = _gpsSnap.asStateFlow()

    private val _sharedInboxText = MutableStateFlow("")
    val sharedInboxText: StateFlow<String> = _sharedInboxText.asStateFlow()

    private val _parsedBatch = MutableStateFlow<ParsedMessageBatch?>(null)
    val parsedBatch: StateFlow<ParsedMessageBatch?> = _parsedBatch.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _aiAnswer = MutableStateFlow<String>("")
    val aiAnswer: StateFlow<String> = _aiAnswer.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    init {
        loadInitialData()
        observeRemoteStreams()
    }

    private fun loadInitialData() {
        viewModelScope.launch(Dispatchers.IO) {
            val bundle = GroundTruthLoader.loadFromAssets(getApplication())
            _groundTruth.value = bundle

            // Seed delivery sections into local Room cache on first run
            if (deliverySections.value.isEmpty()) {
                dao.upsertDeliverySections(bundle.deliverySections.map { it.toEntity() })
            }
            if (calibrations.value.isEmpty()) {
                dao.upsertCalibration(SandConeCalibration().toEntity())
            }
            if (labTests.value.isEmpty()) {
                val defaultLab = LabTestRecord(
                    id = "lab_seed_g1",
                    userId = user.uid,
                    memberUids = listOf(user.uid),
                    testNo = "PROCTOR-G1-01",
                    materialName = "تربة زلطية — محجر غرب المنيا",
                    layerCode = LayerCode.G1.code,
                    mdd = 2.14,
                    omc = 7.8,
                )
                dao.upsertLabTest(defaultLab.toEntity("SEED"))
            }
        }
    }

    private fun observeRemoteStreams() {
        viewModelScope.launch {
            firestoreRepo.observeWirs(user)
                .catch { /* keep local cache active offline */ }
                .collect { remoteList ->
                    if (remoteList.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            dao.upsertWirs(remoteList.map { it.toEntity() })
                        }
                    }
                }
        }
        viewModelScope.launch {
            firestoreRepo.observeSoilTests(user)
                .catch { /* offline fallback */ }
                .collect { remoteList ->
                    if (remoteList.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            dao.upsertSoilTests(remoteList.map { it.toEntity() })
                        }
                    }
                }
        }
        viewModelScope.launch {
            firestoreRepo.observeLabTests(user)
                .catch { /* offline fallback */ }
                .collect { remoteList ->
                    if (remoteList.isNotEmpty()) {
                        withContext(Dispatchers.IO) {
                            dao.upsertLabTests(remoteList.map { it.toEntity() })
                        }
                    }
                }
        }
    }

    fun selectRoad(code: String?) {
        _selectedRoadCode.value = code
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun onIncomingSharedText(text: String) {
        _sharedInboxText.value = text
        parseWhatsAppInput(text)
    }

    fun updateSharedInboxText(text: String) {
        _sharedInboxText.value = text
    }

    fun parseWhatsAppInput(text: String) {
        val codes = allRoads.value.map { it.code }.toSet()
        _parsedBatch.value = IngestionParsers.parseWhatsAppMessage(
            rawText = text,
            validRoadCodes = codes,
        )
    }

    fun commitParsedDeliveries(items: List<ParsedLineItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val entities = items.mapIndexed { idx, item ->
                DeliverySection(
                    id = "wa_${System.currentTimeMillis()}_$idx",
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
            recordAudit("DELIVERY_IMPORT", "batch", "CREATE", "استيراد ${items.size} قطاع من الواتساب")
            _statusBanner.value = "تم اعتماد ${items.size} قطاع وتحديث الخريطة والتقارير"
        }
    }

    fun importCsvDeliveries(csvText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val (sections, errors) = IngestionParsers.parseDeliveryCsv(csvText)
            if (sections.isNotEmpty()) {
                dao.upsertDeliverySections(sections.map { it.toEntity() })
                recordAudit("DELIVERY_CSV", "csv", "CREATE", "استيراد ${sections.size} سجل CSV")
            }
            _statusBanner.value = "تم استيراد ${sections.size} قطاع (بحاجة لمراجعة: ${errors.size})"
        }
    }

    fun importStationSheetCsv(csvText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val rows = IngestionParsers.parseStationSheetCsv(
                csvText,
                preferences.value.constants.elevationToleranceMm,
            )
            if (rows.isNotEmpty()) {
                dao.upsertStationSheetRows(rows.map { it.toEntity() })
                recordAudit("STATION_SHEET", "sheet", "CREATE", "استيراد ${rows.size} نقطة من شيت المساحة")
            }
            _statusBanner.value = "تم تحميل ${rows.size} نقطة مساحية"
        }
    }

    fun importDxfText(dxfText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = IngestionParsers.parseDxfPolylines(dxfText)
            if (parsed.isNotEmpty()) {
                _extraRoads.value = (_extraRoads.value + parsed).distinctBy { it.code }
                recordAudit("DXF_IMPORT", "roads", "CREATE", "استيراد ${parsed.size} محور من DXF")
            }
            _statusBanner.value = if (parsed.isNotEmpty()) {
                "تم استيراد ${parsed.size} محور DXF"
            } else {
                "لم يتم العثور على خطوط LWPOLYLINE في ملف DXF"
            }
        }
    }

    fun validateWirDraft(
        roadCode: String,
        layer: LayerCode,
        side: RoadSide,
        fromM: Double,
        toM: Double,
        supersedesWirId: String = "",
        enforcePrereq: Boolean = preferences.value.enforceLayerPrerequisite,
    ): WirValidationResult {
        val candidate = WirRecord(
            id = "preview_draft",
            userId = user.uid,
            memberUids = listOf(user.uid),
            reqNo = "PREVIEW",
            projectId = preferences.value.activeProjectId,
            companyId = userProfile.value?.companyId?.ifBlank { "الخليج" } ?: "الخليج",
            roadCode = roadCode,
            element = side,
            layerCode = layer,
            fromStationM = fromM,
            toStationM = toM,
            supersedesWirId = supersedesWirId,
        )
        return WirEngine.validateWirSubmission(
            candidate = candidate,
            existingWirs = wirs.value,
            deliverySections = deliverySections.value,
            enforcePrerequisite = enforcePrereq,
        )
    }

    fun createAndSubmitWir(
        roadCode: String,
        company: String,
        layer: LayerCode,
        side: RoadSide,
        fromM: Double,
        toM: Double,
        depthM: Double,
        widthM: Double,
        description: String,
        submitImmediately: Boolean,
        supersedesWirId: String = "",
        attemptNo: Int = 1,
        bypassPrerequisite: Boolean = false,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = "wir_${UUID.randomUUID().toString().take(10)}"
            val reqNo = "WIR-${roadCode.replace(" ", "")}-${System.currentTimeMillis() % 10000}"
            val status = if (submitImmediately) WirStatus.SUBMITTED else WirStatus.DRAFT
            val record = WirRecord(
                id = id,
                userId = user.uid,
                memberUids = listOf(user.uid),
                reqNo = reqNo,
                projectId = preferences.value.activeProjectId,
                companyId = company.ifBlank { "الخليج" },
                roadCode = roadCode,
                element = side,
                layerCode = layer,
                layerDepthM = depthM,
                fromStationM = fromM,
                toStationM = toM,
                widthM = widthM,
                inspectionDescription = description,
                status = status,
                overallOutcome = WirOutcome.PENDING,
                attemptNo = attemptNo,
                supersedesWirId = supersedesWirId,
                qcName = userProfile.value?.displayName ?: user.displayName ?: "مهندس جودة",
                qrToken = "QR-$reqNo",
                syncStatus = "PENDING",
            )
            dao.upsertWir(record.toEntity())
            val res = firestoreRepo.createWir(record, user.uid)
            if (res.isSuccess) {
                dao.upsertWir(record.copy(syncStatus = "SYNCED").toEntity())
                _statusBanner.value = "تم حفظ وإرسال طلب الفحص $reqNo"
            } else {
                dao.upsertOutbox(
                    SyncOutboxEntity(
                        idempotencyKey = "wir_create_$id",
                        entityType = "WIR_CREATE",
                        entityId = id,
                        payloadJson = id,
                        retryCount = 0,
                        lastError = res.exceptionOrNull()?.message ?: "Offline",
                        status = "PENDING",
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                )
                _statusBanner.value = "تم الحفظ محلياً (قائمة الانتظار للمزامنة): $reqNo"
            }
            recordAudit(
                entity = "WIR",
                entityId = id,
                action = if (submitImmediately) "SUBMIT" else "CREATE",
                summary = "$reqNo | $roadCode ${StationUtils.formatStationRange(fromM, toM)} (${layer.arName})${if (bypassPrerequisite) " [تجاوز استثنائي]" else ""}",
            )
        }
    }

    fun decideWirWithSegments(
        wir: WirRecord,
        segments: List<WirSegment>,
        surveyComments: String,
        consultantComments: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val tiled = WirEngine.tileSegments(wir.fromStationM, wir.toStationM, segments)
            val outcome = WirEngine.deriveOverallOutcome(tiled)
            val updated = wir.copy(
                status = WirStatus.DECIDED,
                overallOutcome = outcome,
                segments = tiled,
                surveyComments = surveyComments,
                consultantComments = consultantComments,
                qaName = userProfile.value?.displayName ?: AppCredits.CREATOR_AR,
                qrToken = wir.qrToken.ifBlank { "QR-${wir.reqNo}" },
                version = wir.version + 1,
                updatedAtMillis = System.currentTimeMillis(),
                syncStatus = "PENDING",
            )
            dao.upsertWir(updated.toEntity())
            val res = firestoreRepo.updateWir(updated)
            if (res.isSuccess) {
                dao.upsertWir(updated.copy(syncStatus = "SYNCED").toEntity())
            } else {
                dao.upsertOutbox(
                    SyncOutboxEntity(
                        idempotencyKey = "wir_upd_${wir.id}_${updated.version}",
                        entityType = "WIR_UPDATE",
                        entityId = wir.id,
                        payloadJson = wir.id,
                        retryCount = 0,
                        lastError = res.exceptionOrNull()?.message ?: "Offline",
                        status = "PENDING",
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
            recordAudit(
                entity = "WIR",
                entityId = wir.id,
                action = "DECIDE",
                summary = "${wir.reqNo} -> ${outcome.arName} (${tiled.size} قطاعات)",
            )
            _statusBanner.value = "تم اعتماد قرار الفحص: ${outcome.arName}"
        }
    }

    fun withdrawWir(wir: WirRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = wir.copy(
                status = WirStatus.WITHDRAWN,
                version = wir.version + 1,
                updatedAtMillis = System.currentTimeMillis(),
            )
            dao.upsertWir(updated.toEntity())
            firestoreRepo.updateWir(updated)
            recordAudit("WIR", wir.id, "WITHDRAW", "سحب الطلب ${wir.reqNo}")
            _statusBanner.value = "تم سحب الطلب ${wir.reqNo}"
        }
    }

    fun saveSandConeTest(
        roadCode: String,
        company: String,
        layer: LayerCode,
        stationM: Double,
        wirId: String,
        input: SandConeInput,
        result: com.example.domain.SandConeResult,
        operatorName: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = "soil_${UUID.randomUUID().toString().take(10)}"
            val testNo = "SC-${roadCode.replace(" ", "")}-${System.currentTimeMillis() % 10000}"
            val rec = SoilTestRecord(
                id = id,
                userId = user.uid,
                memberUids = listOf(user.uid),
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
            val res = firestoreRepo.createSoilTest(rec, user.uid)
            if (res.isSuccess) {
                dao.upsertSoilTest(rec.toEntity("SYNCED"))
            } else {
                dao.upsertOutbox(
                    SyncOutboxEntity(
                        idempotencyKey = "soil_$id",
                        entityType = "SOIL_CREATE",
                        entityId = id,
                        payloadJson = id,
                        retryCount = 0,
                        lastError = res.exceptionOrNull()?.message ?: "Offline",
                        status = "PENDING",
                        createdAtMillis = System.currentTimeMillis(),
                    ),
                )
            }
            recordAudit(
                entity = "SOIL_TEST",
                entityId = id,
                action = "CREATE",
                summary = "$testNo | $roadCode ${StationUtils.formatStation(stationM)} | ${result.compactionPct}% (${if (result.passed) "ناجح" else "راسب"})",
            )
            _statusBanner.value = "تم تسجيل اختبار الدمك $testNo (${result.compactionPct}%)"
        }
    }

    fun saveLabProctorTest(
        testNo: String,
        materialName: String,
        layer: LayerCode,
        mdd: Double,
        omc: Double,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val id = "lab_${UUID.randomUUID().toString().take(10)}"
            val rec = LabTestRecord(
                id = id,
                userId = user.uid,
                memberUids = listOf(user.uid),
                testNo = testNo.ifBlank { "LAB-${System.currentTimeMillis() % 1000}" },
                materialName = materialName,
                layerCode = layer.code,
                mdd = mdd,
                omc = omc,
            )
            dao.upsertLabTest(rec.toEntity("PENDING"))
            val res = firestoreRepo.createLabTest(rec, user.uid)
            if (res.isSuccess) {
                dao.upsertLabTest(rec.toEntity("SYNCED"))
            }
            recordAudit("LAB_TEST", id, "CREATE", "${rec.testNo} MDD=$mdd OMC=$omc%")
            _statusBanner.value = "تم حفظ اختبار بروكتور ${rec.testNo}"
        }
    }

    fun saveCalibration(cal: SandConeCalibration) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertCalibration(cal.toEntity())
            _statusBanner.value = "تم تحديث معايرة الرمل (${String.format("%.3f", cal.sandBulkDensityGcm3)} جم/سم³)"
        }
    }

    fun flushOutbox() {
        viewModelScope.launch(Dispatchers.IO) {
            val pending = dao.getPendingOutbox()
            var syncedCount = 0
            for (item in pending) {
                val res: Result<Unit> = when (item.entityType) {
                    "WIR_CREATE" -> wirs.value.firstOrNull { it.id == item.entityId }?.let {
                        firestoreRepo.createWir(it, user.uid)
                    } ?: Result.success(Unit)
                    "WIR_UPDATE" -> wirs.value.firstOrNull { it.id == item.entityId }?.let {
                        firestoreRepo.updateWir(it)
                    } ?: Result.success(Unit)
                    "SOIL_CREATE" -> soilTests.value.firstOrNull { it.id == item.entityId }?.let {
                        firestoreRepo.createSoilTest(it, user.uid)
                    } ?: Result.success(Unit)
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
            _statusBanner.value = "تمت مزامنة $syncedCount عنصر من قائمة الانتظار"
        }
    }

    fun snapGpsCoordinate(lat: Double, lon: Double) {
        val snap = GeoProjection.snapGpsToNearestRoad(lat, lon, allRoads.value)
        _gpsSnap.value = snap
        if (snap != null) {
            _selectedRoadCode.value = snap.roadCode
            _statusBanner.value = "موقعك: ${snap.roadCode} محطة ${StationUtils.formatStation(snap.stationM)} (بعد ${snap.offsetM.toInt()} م)"
        }
    }

    fun updateUserRoleAdmin(
        targetUid: String,
        role: UserRole,
        affiliation: Affiliation,
        entityName: String,
        companyId: String,
        active: Boolean,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = firestoreRepo.adminUpdateUser(targetUid, role, affiliation, entityName, companyId, active)
            if (res.isSuccess) {
                recordAudit("USER_ADMIN", targetUid, "UPDATE", "تحديث صلاحية $targetUid -> ${role.code} (نشط=$active)")
                _statusBanner.value = "تم تحديث صلاحيات المستخدم"
            } else {
                _statusBanner.value = "تعذر تحديث المستخدم: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun askAiCopilot(question: String) {
        if (!preferences.value.aiCopilotEnabled) {
            _aiAnswer.value = "المساعد الذكي مغلق حالياً من إعدادات النظام."
            return
        }
        viewModelScope.launch {
            _aiLoading.value = true
            val gt = _groundTruth.value
            val prog = roadProgressMap.value
            val summary = buildString {
                appendLine("إجمالي المحاور: ${allRoads.value.size}")
                gt?.let {
                    appendLine("موقف 154.5 كم (${it.asOf154Km}): فرمة ${it.comps154Total.formPct}%, أولى ${it.comps154Total.g1Pct}%, ثانية ${it.comps154Total.g2Pct}%, إجمالي موزون ${it.comps154Total.overallWeightedPct}%")
                    appendLine("المجمع الخدمي 7 كم (${it.asOfComplex}): نسبة إجمالية ${it.complex7Total.overallWeightedPct}%")
                    appendLine("الأحواض (${it.asOfBasins}): أحواض 6000م3 (${it.basinsTotal.count6000Done}/${it.basinsTotal.count6000Target})، أحواض 1000م3 (${it.basinsTotal.count1000Done}/${it.basinsTotal.count1000Target})")
                }
                appendLine("طلبات الفحص المسجلة: ${wirs.value.size}، اختبارات الدمك: ${soilTests.value.size}")
                val sel = _selectedRoadCode.value
                if (sel != null && prog[sel] != null) {
                    val p = prog[sel]!!
                    appendLine("المحور المحدد $sel: فرمة ${p.formPct.toInt()}%, أولى ${p.g1Pct.toInt()}%, ثانية ${p.g2Pct.toInt()}%")
                }
            }
            aiRepo.streamEngineeringAnswer(question, summary)
                .catch { err ->
                    _aiAnswer.value = "تعذر الاتصال بالمساعد الذكي: ${err.message ?: "تحقق من الشبكة"}"
                    _aiLoading.value = false
                }
                .collect { answer ->
                    _aiAnswer.value = answer
                    _aiLoading.value = false
                }
        }
    }

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    fun setUxMode(mode: UxMode) = viewModelScope.launch { settingsRepo.setUxMode(mode) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepo.setLanguage(lang) }
    fun setDigitMode(mode: DigitDisplayMode) = viewModelScope.launch { settingsRepo.setDigitMode(mode) }
    fun setSplashConfig(enabled: Boolean, sec: Float) = viewModelScope.launch { settingsRepo.setSplashConfig(enabled, sec) }
    fun setAiCopilotEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAiCopilotEnabled(enabled) }
    fun setEnforcePrerequisite(enforce: Boolean) = viewModelScope.launch { settingsRepo.setEnforcePrerequisite(enforce) }
    fun setActiveProject(projectId: String) = viewModelScope.launch { settingsRepo.setActiveProject(projectId) }
    fun updateConstants(constants: ProjectConstants) = viewModelScope.launch { settingsRepo.updateConstants(constants) }

    private suspend fun recordAudit(entity: String, entityId: String, action: String, summary: String) {
        val logId = "aud_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val roleCode = userProfile.value?.role ?: if (isCreatorEmail) UserRole.SUPER_ADMIN.code else UserRole.GUEST.code
        dao.insertAuditLog(
            LocalAuditLogEntity(
                id = logId,
                userId = user.uid,
                entity = entity,
                entityId = entityId,
                action = action,
                actorRole = roleCode,
                summary = summary,
                createdAtMillis = System.currentTimeMillis(),
            ),
        )
        firestoreRepo.appendAuditLog(
            uid = user.uid,
            logId = logId,
            entity = entity,
            entityId = entityId,
            action = action,
            actorRole = roleCode,
            summary = summary,
        )
    }
}
