package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GroundTruthBundle
import com.example.data.GroundTruthLoader
import com.example.data.ai.AiCopilotRepository
import com.example.data.local.AppDatabase
import com.example.data.local.LocalAuditLogEntity
import com.example.data.local.LocalMappers.toDomain
import com.example.data.local.LocalMappers.toEntity
import com.example.data.local.LocalProposalEntity
import com.example.data.local.SyncOutboxEntity
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.SettingsRepository
import com.example.data.remote.FirestoreRepository
import com.example.data.remote.FsUserProfile
import com.example.domain.AccessCodeDefaults
import com.example.domain.AccessCodeEntry
import com.example.domain.Affiliation
import com.example.domain.AppCredits
import com.example.domain.AppLanguage
import com.example.domain.AppSession
import com.example.domain.AppThemeMode
import com.example.domain.CompletenessCheckItem
import com.example.domain.DeliverySection
import com.example.domain.DigitDisplayMode
import com.example.domain.GeoProjection
import com.example.domain.IngestionParsers
import com.example.domain.LabTestRecord
import com.example.domain.LayerCode
import com.example.domain.ParsedLineItem
import com.example.domain.ParsedMessageBatch
import com.example.domain.ProjectCompletenessEngine
import com.example.domain.ProjectConstants
import com.example.domain.RoadAxis
import com.example.domain.RoadProgressSummary
import com.example.domain.RoadSide
import com.example.domain.RolePermissions
import com.example.domain.SandConeCalibration
import com.example.domain.SandConeInput
import com.example.domain.SandConeResult
import com.example.domain.SnapResult
import com.example.domain.SoilTestRecord
import com.example.domain.StationSheetRow
import com.example.domain.StationUtils
import com.example.domain.TeamChatMessage
import com.example.domain.UserRole
import com.example.domain.UxMode
import com.example.domain.WirEngine
import com.example.domain.WirRecord
import com.example.domain.WirSegment
import com.example.domain.WirStatus
import com.example.domain.WirValidationResult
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

class MainViewModel(
    application: Application,
    val session: AppSession,
    private val firestoreRepo: FirestoreRepository,
    private val settingsRepo: SettingsRepository,
    private val aiRepo: AiCopilotRepository = AiCopilotRepository(),
) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).appDao()
    private val actions = FieldActionDelegate(session.uid, dao, firestoreRepo, aiRepo)

    private val _groundTruth = MutableStateFlow<GroundTruthBundle?>(null)
    val groundTruth: StateFlow<GroundTruthBundle?> = _groundTruth.asStateFlow()

    private val _extraRoads = MutableStateFlow<List<RoadAxis>>(emptyList())

    private val savedCustomRoads: StateFlow<List<RoadAxis>> = dao.observeCustomRoads()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allRoads: StateFlow<List<RoadAxis>> = combine(_groundTruth, _extraRoads, savedCustomRoads) { gt, extra, custom ->
        val merged = linkedMapOf<String, RoadAxis>()
        gt?.roads.orEmpty().forEach { merged[it.code] = it }
        extra.forEach { merged[it.code] = it }
        custom.forEach { merged[it.code] = it }
        merged.values.toList()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val preferences: StateFlow<AppPreferences> = settingsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferences())

    val accessCodes: StateFlow<List<AccessCodeEntry>> = preferences
        .map { it.accessCodes }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccessCodeDefaults.defaultEntries)

    val userProfile: StateFlow<FsUserProfile?> = firestoreRepo.observeUserProfile(session)
        .catch { emit(firestoreRepo.sessionToProfile(session)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, firestoreRepo.sessionToProfile(session))

    val userRole: StateFlow<UserRole> = userProfile
        .map { RolePermissions.effectiveRole(it, session.isSuperAdmin) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, session.role)

    val isPendingActivation: StateFlow<Boolean> = userProfile
        .map { RolePermissions.isPendingActivation(it, session.isSuperAdmin) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, session.role == UserRole.GUEST)

    val allUsersForAdmin: StateFlow<List<FsUserProfile>> =
        if (session.isSuperAdmin) {
            firestoreRepo.observeAllUsersForAdmin()
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
        } else {
            MutableStateFlow(emptyList())
        }

    val wirs: StateFlow<List<WirRecord>> = dao.observeWirs()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roleFilteredWirs: StateFlow<List<WirRecord>> = combine(wirs, userRole, userProfile) { list, role, profile ->
        RolePermissions.filterWirsForRole(list, role, profile?.companyId ?: session.companyId)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val soilTests: StateFlow<List<SoilTestRecord>> = dao.observeSoilTests()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roleFilteredSoilTests: StateFlow<List<SoilTestRecord>> = combine(soilTests, userRole, userProfile) { list, role, profile ->
        RolePermissions.filterSoilTestsForRole(list, role, profile?.companyId ?: session.companyId)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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

    val proposals: StateFlow<List<LocalProposalEntity>> = dao.observeProposals()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val teamMessages: StateFlow<List<TeamChatMessage>> = dao.observeTeamMessages()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val roadProgressMap: StateFlow<Map<String, RoadProgressSummary>> =
        combine(allRoads, deliverySections, wirs) { roads, secs, wirList ->
            roads.associate { road ->
                road.code to WirEngine.computeRoadProgress(road, secs, wirList)
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val completenessChecklist: StateFlow<List<CompletenessCheckItem>> =
        combine(preferences, allRoads, stationRows, labTests, roleFilteredSoilTests) { prefs, roads, stations, labs, soils ->
            Triple(prefs.activeProjectId, roads, Triple(stations, labs, soils))
        }.combine(combine(roleFilteredWirs, outboxItems) { w, o -> w to o }) { left, right ->
            ProjectCompletenessEngine.evaluate(
                activeProjectId = left.first,
                roads = left.second,
                stationRows = left.third.first,
                labTests = left.third.second,
                soilTests = left.third.third,
                wirs = right.first,
                outboxCount = right.second.size,
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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

    private val _aiAnswer = MutableStateFlow("")
    val aiAnswer: StateFlow<String> = _aiAnswer.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    init {
        loadInitialData()
        observeRemoteStreams()
    }

    private fun actorRoleCode(): String = userRole.value.code

    private fun loadInitialData() {
        viewModelScope.launch(Dispatchers.IO) {
            val bundle = GroundTruthLoader.loadFromAssets(getApplication())
            _groundTruth.value = bundle

            if (deliverySections.value.isEmpty()) {
                dao.upsertDeliverySections(bundle.deliverySections.map { it.toEntity() })
            }
            if (calibrations.value.isEmpty()) {
                dao.upsertCalibration(SandConeCalibration().toEntity())
            }
            if (labTests.value.isEmpty()) {
                val defaultLab = LabTestRecord(
                    id = "lab_seed_g1",
                    userId = session.uid,
                    memberUids = listOf(session.uid),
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
        if (!firestoreRepo.isFirebaseReady) return
        viewModelScope.launch {
            firestoreRepo.observeWirs(session.uid, session.isSuperAdmin)
                .catch { /* keep local cache active offline */ }
                .collect { remoteList ->
                    if (remoteList.isNotEmpty()) {
                        withContext(Dispatchers.IO) { dao.upsertWirs(remoteList.map { it.toEntity() }) }
                    }
                }
        }
        viewModelScope.launch {
            firestoreRepo.observeSoilTests(session.uid, session.isSuperAdmin)
                .catch { /* offline fallback */ }
                .collect { remoteList ->
                    if (remoteList.isNotEmpty()) {
                        withContext(Dispatchers.IO) { dao.upsertSoilTests(remoteList.map { it.toEntity() }) }
                    }
                }
        }
        viewModelScope.launch {
            firestoreRepo.observeLabTests(session.uid, session.isSuperAdmin)
                .catch { /* offline fallback */ }
                .collect { remoteList ->
                    if (remoteList.isNotEmpty()) {
                        withContext(Dispatchers.IO) { dao.upsertLabTests(remoteList.map { it.toEntity() }) }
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
        _parsedBatch.value = IngestionParsers.parseWhatsAppMessage(rawText = text, validRoadCodes = codes)
    }

    fun commitParsedDeliveries(items: List<ParsedLineItem>) {
        if (!RolePermissions.canImportDeliveriesOrGis(userRole.value)) {
            _statusBanner.value = "صلاحيتك الحالية لا تسمح باعتماد الاستيراد"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val count = actions.commitParsedDeliveries(items, actorRoleCode())
            if (count > 0) _statusBanner.value = "تم اعتماد $count قطاع وتحديث الخريطة والتقارير (بدون تكرار)"
        }
    }

    fun importCsvDeliveries(csvText: String) {
        if (!RolePermissions.canImportDeliveriesOrGis(userRole.value)) return
        viewModelScope.launch(Dispatchers.IO) {
            val (ok, errs) = actions.importCsvDeliveries(csvText, actorRoleCode())
            _statusBanner.value = "تم استيراد $ok قطاع (بحاجة لمراجعة: $errs)"
        }
    }

    fun importStationSheetCsv(csvText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val rows = IngestionParsers.parseStationSheetCsv(csvText, preferences.value.constants.elevationToleranceMm)
            if (rows.isNotEmpty()) {
                dao.upsertStationSheetRows(rows.map { it.toEntity() })
                actions.recordAudit("STATION_SHEET", "sheet", "CREATE", actorRoleCode(), "استيراد ${rows.size} نقطة من شيت المساحة")
            }
            _statusBanner.value = "تم تحميل ${rows.size} نقطة مساحية"
        }
    }

    fun importDxfText(dxfText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = actions.importDxfText(dxfText, actorRoleCode())
            if (parsed.isNotEmpty()) {
                _extraRoads.value = (_extraRoads.value + parsed).distinctBy { it.code }
                _statusBanner.value = "تم استيراد ${parsed.size} محور DXF"
            } else {
                _statusBanner.value = "لم يتم العثور على خطوط LWPOLYLINE في ملف DXF"
            }
        }
    }

    fun importKmlOrKmzBytes(fileName: String, bytes: ByteArray) {
        viewModelScope.launch(Dispatchers.IO) {
            val parsed = runCatching { actions.importKmlOrKmz(fileName, bytes, actorRoleCode()) }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) {
                _extraRoads.value = (_extraRoads.value + parsed).distinctBy { it.code }
                _statusBanner.value = "تم استيراد ${parsed.size} مسار من $fileName"
            } else {
                _statusBanner.value = "تعذر قراءة مسارات صالحة من $fileName"
            }
        }
    }

    fun submitVoiceProposal(transcript: String) {
        if (transcript.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val author = userProfile.value?.displayName ?: session.displayName
            val company = (userProfile.value?.companyId ?: session.companyId).ifBlank { "الخليج" }
            val entity = actions.submitVoiceProposal(
                transcript = transcript,
                authorName = author,
                companyId = company,
                actorRoleCode = actorRoleCode(),
                aiEnabled = preferences.value.aiCopilotEnabled,
                contextSummary = buildProjectSummaryString(),
            )
            _statusBanner.value = if (entity.requiresCoreApproval) {
                "تم إرسال المقترح لانتظار موافقة مدير النظام (${entity.targetRoadCode})"
            } else {
                "تم حفظ الملاحظة الميدانية (${entity.targetRoadCode})"
            }
        }
    }

    fun decideProposalAdmin(proposal: LocalProposalEntity, approve: Boolean) {
        if (!RolePermissions.canManageUsersAndSettings(userRole.value)) {
            _statusBanner.value = "اعتماد المقترحات متاح لمدير النظام فقط"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            actions.decideProposalAdmin(proposal, approve, actorRoleCode())
            _statusBanner.value = if (approve) "تم اعتماد المقترح وتطبيقه" else "تم رفض المقترح"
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
            userId = session.uid,
            memberUids = listOf(session.uid),
            reqNo = "PREVIEW",
            projectId = preferences.value.activeProjectId,
            companyId = (userProfile.value?.companyId ?: session.companyId).ifBlank { "الخليج" },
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
        photoUris: List<String> = emptyList(),
    ) {
        if (!RolePermissions.canCreateOrSubmitWir(userRole.value)) {
            _statusBanner.value = "صلاحيتك الحالية للعرض فقط — أدخل كود مهندس أو استشاري للتعديل"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val qcName = userProfile.value?.displayName ?: session.displayName
            _statusBanner.value = actions.createAndSubmitWir(
                preferences.value.activeProjectId, roadCode, company, layer, side, fromM, toM,
                depthM, widthM, description, submitImmediately, supersedesWirId, attemptNo, bypassPrerequisite, qcName, actorRoleCode(), photoUris,
            )
        }
    }

    fun decideWirWithSegments(
        wir: WirRecord,
        segments: List<WirSegment>,
        surveyComments: String,
        consultantComments: String,
    ) {
        if (!RolePermissions.canDecideWir(userRole.value)) {
            _statusBanner.value = "اعتماد القرارات متاح للاستشاري أو المساحة أو المالك فقط"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val qaName = userProfile.value?.displayName ?: session.displayName
            val outcomeAr = actions.decideWirWithSegments(wir, segments, surveyComments, consultantComments, qaName, actorRoleCode())
            _statusBanner.value = "تم اعتماد قرار الفحص: $outcomeAr"
        }
    }

    fun withdrawWir(wir: WirRecord) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = wir.copy(status = WirStatus.WITHDRAWN, version = wir.version + 1, updatedAtMillis = System.currentTimeMillis())
            dao.upsertWir(updated.toEntity())
            firestoreRepo.updateWir(updated)
            actions.recordAudit("WIR", wir.id, "WITHDRAW", actorRoleCode(), "سحب الطلب ${wir.reqNo}")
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
        result: SandConeResult,
        operatorName: String,
    ) {
        if (!RolePermissions.canEditLabOrSoilTests(userRole.value)) return
        viewModelScope.launch(Dispatchers.IO) {
            val testNo = actions.saveSandConeTest(roadCode, company, layer, stationM, wirId, input, result, operatorName, actorRoleCode())
            _statusBanner.value = "تم تسجيل اختبار الدمك $testNo (${result.compactionPct}%)"
        }
    }

    fun saveLabProctorTest(testNo: String, materialName: String, layer: LayerCode, mdd: Double, omc: Double) {
        if (!RolePermissions.canEditLabOrSoilTests(userRole.value)) return
        viewModelScope.launch(Dispatchers.IO) {
            val savedNo = actions.saveLabProctorTest(testNo, materialName, layer, mdd, omc, actorRoleCode())
            _statusBanner.value = "تم حفظ اختبار بروكتور $savedNo"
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
            val syncedCount = actions.flushOutbox(wirs.value, soilTests.value)
            _statusBanner.value = if (syncedCount > 0) {
                "تمت مزامنة $syncedCount عنصر بنجاح"
            } else {
                "جميع السجلات محفوظة محلياً على الجهاز بأمان"
            }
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

    fun addOrUpdateAccessCode(entry: AccessCodeEntry) {
        if (!RolePermissions.canManageUsersAndSettings(userRole.value)) return
        val normCode = AccessCodeDefaults.normalizeCode(entry.code)
        if (normCode.length < 3) {
            _statusBanner.value = "يجب أن لا يقل الكود عن 3 أحرف أو أرقام"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val current = accessCodes.value.toMutableList()
            val cleanEntry = entry.copy(code = normCode)
            val idx = current.indexOfFirst { AccessCodeDefaults.normalizeCode(it.code) == normCode }
            if (idx >= 0) current[idx] = cleanEntry else current.add(0, cleanEntry)
            settingsRepo.saveAccessCodes(current)
            actions.recordAudit("ACCESS_CODE", normCode, "UPSERT", actorRoleCode(), "حفظ كود الدخول $normCode (${cleanEntry.role.arName})")
            _statusBanner.value = "تم حفظ كود الدخول $normCode بنجاح"
        }
    }

    fun toggleAccessCodeActive(code: String, active: Boolean) {
        if (!RolePermissions.canManageUsersAndSettings(userRole.value)) return
        val norm = AccessCodeDefaults.normalizeCode(code)
        viewModelScope.launch(Dispatchers.IO) {
            val current = accessCodes.value
            if (!active) {
                val activeAdmins = current.count { it.role == UserRole.SUPER_ADMIN && it.active && AccessCodeDefaults.normalizeCode(it.code) != norm }
                val targetIsAdmin = current.any { AccessCodeDefaults.normalizeCode(it.code) == norm && it.role == UserRole.SUPER_ADMIN }
                if (targetIsAdmin && activeAdmins == 0) {
                    _statusBanner.value = "لا يمكن إيقاف كود المدير الأعلى الوحيد النشط"
                    return@launch
                }
            }
            val updated = current.map {
                if (AccessCodeDefaults.normalizeCode(it.code) == norm) it.copy(active = active) else it
            }
            settingsRepo.saveAccessCodes(updated)
            _statusBanner.value = if (active) "تم تفعيل الكود $norm" else "تم إيقاف الكود $norm"
        }
    }

    fun deleteAccessCode(code: String) {
        if (!RolePermissions.canManageUsersAndSettings(userRole.value)) return
        val norm = AccessCodeDefaults.normalizeCode(code)
        viewModelScope.launch(Dispatchers.IO) {
            val current = accessCodes.value
            val target = current.firstOrNull { AccessCodeDefaults.normalizeCode(it.code) == norm }
            if (target?.role == UserRole.SUPER_ADMIN && current.count { it.role == UserRole.SUPER_ADMIN && it.active } <= 1) {
                _statusBanner.value = "لا يمكن حذف كود المدير الأعلى الوحيد"
                return@launch
            }
            val updated = current.filterNot { AccessCodeDefaults.normalizeCode(it.code) == norm }
            settingsRepo.saveAccessCodes(updated)
            _statusBanner.value = "تم حذف الكود $norm"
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
                actions.recordAudit("USER_ADMIN", targetUid, "UPDATE", actorRoleCode(), "تحديث صلاحية $targetUid -> ${role.code} (نشط=$active)")
                _statusBanner.value = "تم تحديث صلاحيات المستخدم"
            } else {
                _statusBanner.value = "تمت إدارة الصلاحيات محلياً عبر أكواد الدخول"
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
            aiRepo.streamEngineeringAnswer(question, buildProjectSummaryString())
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

    private fun buildProjectSummaryString(): String = buildString {
        val gt = _groundTruth.value
        val prog = roadProgressMap.value
        appendLine("إجمالي المحاور: ${allRoads.value.size}")
        gt?.let {
            appendLine("موقف 154.5 كم (${it.asOf154Km}): فرمة ${it.comps154Total.formPct}%, أولى ${it.comps154Total.g1Pct}%, ثانية ${it.comps154Total.g2Pct}%, إجمالي موزون ${it.comps154Total.overallWeightedPct}%")
            appendLine("المجمع الخدمي 7 كم (${it.asOfComplex}): نسبة إجمالية ${it.complex7Total.overallWeightedPct}%")
            appendLine("الأحواض (${it.asOfBasins}): أحواض 6000م3 (${it.basinsTotal.count6000Done}/${it.basinsTotal.count6000Target})، أحواض 1000م3 (${it.basinsTotal.count1000Done}/${it.basinsTotal.count1000Target})")
        }
        appendLine("طلبات الفحص المسجلة: ${roleFilteredWirs.value.size}، اختبارات الدمك: ${roleFilteredSoilTests.value.size}")
        val sel = _selectedRoadCode.value
        if (sel != null && prog[sel] != null) {
            val p = prog[sel]!!
            appendLine("المحور المحدد $sel: فرمة ${p.formPct.toInt()}%, أولى ${p.g1Pct.toInt()}%, ثانية ${p.g2Pct.toInt()}%")
        }
    }

    fun sendTeamMessage(body: String, roadCode: String = "") {
        viewModelScope.launch(Dispatchers.IO) {
            val sender = userProfile.value?.displayName ?: session.displayName
            actions.sendTeamMessage(sender, userRole.value.arName, body, roadCode)
        }
    }

    fun upsertCustomRoad(road: RoadAxis) {
        if (!RolePermissions.canImportDeliveriesOrGis(userRole.value)) {
            _statusBanner.value = "تعديل مسارات الـ CAD متاح للاستشاري والإدارة فقط"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            actions.saveCustomRoad(road, actorRoleCode())
            _statusBanner.value = "تم حفظ تعديل المحور ${road.code}"
        }
    }

    fun deleteCustomRoad(code: String) {
        if (!RolePermissions.canManageUsersAndSettings(userRole.value)) return
        viewModelScope.launch(Dispatchers.IO) {
            actions.deleteCustomRoad(code, actorRoleCode())
            _statusBanner.value = "تم استعادة المحور $code للأصل"
        }
    }

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    fun setUxMode(mode: UxMode) = viewModelScope.launch { settingsRepo.setUxMode(mode) }
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { settingsRepo.setLanguage(lang) }
    fun setDigitMode(mode: DigitDisplayMode) = viewModelScope.launch { settingsRepo.setDigitMode(mode) }
    fun setSplashConfig(enabled: Boolean, sec: Float) = viewModelScope.launch { settingsRepo.setSplashConfig(enabled, sec) }
    fun setReduceMotion(enabled: Boolean) = viewModelScope.launch { settingsRepo.setReduceMotion(enabled) }
    fun setFontScale(scale: Float) = viewModelScope.launch { settingsRepo.setFontScale(scale) }
    fun setOnboardingCompleted(done: Boolean) = viewModelScope.launch { settingsRepo.setOnboardingCompleted(done) }
    fun setAppTitleOverride(title: String) = viewModelScope.launch { settingsRepo.setAppTitleOverride(title) }
    fun setCustomLogoUri(uri: String) = viewModelScope.launch { settingsRepo.setCustomLogoUri(uri) }
    fun setTelegramGroupUrl(url: String) = viewModelScope.launch { settingsRepo.setTelegramGroupUrl(url) }
    fun setHiddenTabsCsv(csv: String) = viewModelScope.launch { settingsRepo.setHiddenTabsCsv(csv) }
    fun setUserPin(pin: String) = viewModelScope.launch { settingsRepo.setUserPin(pin) }
    fun clearUserPin() = viewModelScope.launch { settingsRepo.clearUserPin() }
    fun setAiCopilotEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAiCopilotEnabled(enabled) }
    fun setEnforcePrerequisite(enforce: Boolean) = viewModelScope.launch { settingsRepo.setEnforcePrerequisite(enforce) }
    fun setActiveProject(projectId: String) = viewModelScope.launch { settingsRepo.setActiveProject(projectId) }
    fun updateConstants(constants: ProjectConstants) = viewModelScope.launch { settingsRepo.updateConstants(constants) }
}
