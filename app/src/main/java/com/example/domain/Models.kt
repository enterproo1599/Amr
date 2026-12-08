package com.example.domain

enum class UserRole(val code: String, val arName: String, val enName: String) {
    SUPER_ADMIN("SUPER_ADMIN", "مدير النظام الأعلى", "Super Admin"),
    PROJECT_SUPERVISOR("PROJECT_SUPERVISOR", "مشرف المشروع", "Project Supervisor"),
    CONSULTANT_ENGINEER("CONSULTANT_ENGINEER", "مهندس الاستشاري", "Consultant Engineer"),
    SURVEY_CONSULTANT("SURVEY_CONSULTANT", "استشاري المساحة", "Survey Consultant"),
    OWNER_ENGINEER("OWNER_ENGINEER", "مهندس المالك", "Owner Engineer"),
    CONTRACTOR("CONTRACTOR", "مقاول التنفيذ", "Contractor"),
    GUEST("GUEST", "ضيف (قراءة فقط)", "Guest (Read Only)");

    companion object {
        fun fromCode(code: String?): UserRole =
            entries.firstOrNull { it.code == code } ?: GUEST
    }
}

enum class Affiliation(val code: String, val arName: String, val enName: String) {
    CONSULTANT_OFFICE("CONSULTANT_OFFICE", "مكتب أ.د/ حسن مهدي للاستشارات", "Dr. Hassan Mahdy Consulting"),
    CONTRACTOR_COMPANY("CONTRACTOR_COMPANY", "شركة مقاولات", "Contractor Company"),
    OWNER_ENTITY("OWNER_ENTITY", "شركة تنمية الريف المصري الجديد", "Al-Rif Al-Masry"),
    GUEST("GUEST", "زائر", "Guest");

    companion object {
        fun fromCode(code: String?): Affiliation =
            entries.firstOrNull { it.code == code } ?: GUEST
    }
}

enum class LayerCode(val code: String, val arName: String, val enName: String, val order: Int) {
    EARTHWORKS("earthworks", "أعمال ترابية (قطع/ردم)", "Earthworks (Cut/Fill)", 0),
    FORM("form", "الفرمة", "Subgrade (Forma)", 1),
    G1("g1", "الطبقة الأولى (أساس مساعد)", "Subbase Layer 1", 2),
    G2("g2", "الطبقة الثانية (أساس مساعد)", "Subbase Layer 2", 3),
    BASIN("basin", "أحواض التجميع", "Basins", 0);

    companion object {
        fun fromCode(code: String?): LayerCode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: FORM
    }
}

enum class RoadSide(val code: String, val arName: String, val enName: String) {
    LEFT("Left", "يسار", "Left"),
    RIGHT("Right", "يمين", "Right"),
    CENTER("Center", "منتصف", "Center"),
    BOTH("Both", "كامل العرض", "Both");

    companion object {
        fun fromCode(code: String?): RoadSide =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: BOTH
    }
}

enum class WirStatus(val code: String, val arName: String, val enName: String) {
    DRAFT("DRAFT", "مسودة", "Draft"),
    SUBMITTED("SUBMITTED", "مرسل للمراجعة", "Submitted"),
    SURVEY_REVIEW("SURVEY_REVIEW", "مراجعة المساحة", "Survey Review"),
    CONSULTANT_REVIEW("CONSULTANT_REVIEW", "مراجعة الاستشاري", "Consultant Review"),
    DECIDED("DECIDED", "مبتوت فيه", "Decided"),
    WITHDRAWN("WITHDRAWN", "مسحوب", "Withdrawn");

    companion object {
        fun fromCode(code: String?): WirStatus =
            entries.firstOrNull { it.code == code } ?: DRAFT
    }
}

enum class WirOutcome(val code: String, val arName: String, val enName: String) {
    PENDING("PENDING", "قيد المراجعة", "Pending"),
    APPROVED("APPROVED", "معتمد", "Approved"),
    PARTIALLY_APPROVED("PARTIALLY_APPROVED", "معتمد جزئياً", "Partially Approved"),
    NOT_APPROVED("NOT_APPROVED", "مرفوض", "Not Approved");

    companion object {
        fun fromCode(code: String?): WirOutcome =
            entries.firstOrNull { it.code == code } ?: PENDING
    }
}

enum class SegmentGrade(
    val code: String,
    val arName: String,
    val enName: String,
    val countsAsApproved: Boolean,
) {
    A("A", "مقبول (A)", "Approved (A)", true),
    B("B", "مقبول بملاحظات (B)", "Approved w/ Notes (B)", true),
    C("C", "مرفوض — يعاد تقديمه (C)", "Revise & Resubmit (C)", false),
    D("D", "مرفوض كلياً (D)", "Rejected (D)", false);

    companion object {
        fun fromCode(code: String?): SegmentGrade =
            entries.firstOrNull { it.code == code } ?: A
    }
}

enum class AppThemeMode(val code: String, val arName: String, val enName: String) {
    DAY("DAY", "نهاري", "Day"),
    NIGHT("NIGHT", "ليلي", "Night"),
    SUNLIGHT("SUNLIGHT", "تباين عالي (شمس)", "Sunlight High Contrast");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: NIGHT
    }
}

enum class UxMode(val code: String, val arName: String, val enName: String) {
    EASY("EASY", "وضع مبسط (أقل من دقيقة)", "Easy Mode"),
    STANDARD("STANDARD", "وضع قياسي", "Standard"),
    ADMIN("ADMIN", "وضع الإدارة", "Admin");

    companion object {
        fun fromCode(code: String?): UxMode =
            entries.firstOrNull { it.code == code } ?: EASY
    }
}

enum class AppLanguage(val code: String) {
    AR("AR"),
    EN("EN");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class DigitDisplayMode(val code: String, val arName: String, val enName: String) {
    WESTERN("WESTERN", "أرقام إنجليزية (0-9)", "Western (0-9)"),
    ARABIC_INDIC("ARABIC_INDIC", "أرقام عربية (٠-٩)", "Arabic-Indic (٠-٩)");

    companion object {
        fun fromCode(code: String?): DigitDisplayMode =
            entries.firstOrNull { it.code == code } ?: WESTERN
    }
}

data class LatLon(
    val lon: Double,
    val lat: Double,
    val stationM: Double = 0.0,
)

data class RoadPart(
    val offsetM: Double,
    val endM: Double,
    val points: List<LatLon>,
)

data class RoadAxis(
    val code: String,
    val lengthM: Double,
    val startM: Double,
    val endM: Double,
    val parts: List<RoadPart>,
    val primaryCompany: String = "",
    val projectId: String = "P1_154KM",
)

data class DeliverySection(
    val id: String,
    val company: String,
    val roadCode: String,
    val layerCode: String,
    val fromM: Double,
    val toM: Double,
    val date: String,
    val note: String = "",
    val source: String = "SEED",
)

data class ExecutiveCompanyRow(
    val company: String,
    val totalLengthKm: Double,
    val cutDesignM3: Double,
    val cutDoneM3: Double,
    val fillDesignM3: Double,
    val fillDoneM3: Double,
    val formDoneM: Double,
    val formPct: Double,
    val formRemainingM: Double,
    val g1DoneM: Double,
    val g1Pct: Double,
    val g2DoneM: Double,
    val g2Pct: Double,
    val overallWeightedPct: Double,
)

data class BasinCompanyRow(
    val company: String,
    val count6000Target: Int,
    val count6000Done: Int,
    val cut6000DesignM3: Double,
    val cut6000DoneM3: Double,
    val pct6000: Double,
    val count1000Target: Int,
    val count1000Done: Int,
    val cut1000DesignM3: Double,
    val cut1000DoneM3: Double,
    val pct1000: Double,
)

data class WirSegment(
    val fromM: Double,
    val toM: Double,
    val grade: SegmentGrade,
    val comment: String = "",
)

data class WirRecord(
    val id: String,
    val userId: String,
    val memberUids: List<String>,
    val reqNo: String,
    val projectId: String,
    val companyId: String,
    val targetType: String = "ROAD_SEGMENT",
    val roadCode: String,
    val element: RoadSide = RoadSide.BOTH,
    val layerCode: LayerCode = LayerCode.FORM,
    val layerDepthM: Double = 0.25,
    val fromStationM: Double,
    val toStationM: Double,
    val widthM: Double = 10.0,
    val inspectionDescription: String = "",
    val status: WirStatus = WirStatus.DRAFT,
    val overallOutcome: WirOutcome = WirOutcome.PENDING,
    val attemptNo: Int = 1,
    val supersedesWirId: String = "",
    val surveyComments: String = "",
    val consultantComments: String = "",
    val qcName: String = "",
    val qaName: String = "",
    val qrToken: String = "",
    val segments: List<WirSegment> = emptyList(),
    val version: Int = 1,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val syncStatus: String = "SYNCED",
    val photoUris: List<String> = emptyList(),
)

data class SandConeCalibration(
    val id: String = "default_cal",
    val name: String = "معايرة رمل قياسية #1",
    val coneSandMassG: Double = 420.0,
    val calibrationMoldVolCm3: Double = 2124.0,
    val sandBulkDensityGcm3: Double = 1.48,
    val sandMassInConeG: Double = 420.0,
    val notes: String = "",
)

data class SandConeInput(
    val massBeforeG: Double,
    val massAfterG: Double,
    val coneMassG: Double,
    val sandDensityGcm3: Double,
    val wetSoilMassG: Double,
    val tinMassG: Double,
    val tinPlusWetSoilG: Double,
    val tinPlusDrySoilG: Double,
    val proctorMddGcm3: Double,
    val proctorOmcPct: Double,
    val requiredCompactionPct: Double = 95.0,
    val oversizeCorrected: Boolean = false,
    val coarseRetainedMassG: Double = 0.0,
    val totalDrySampleMassG: Double = 0.0,
    val coarseSpecificGravity: Double = 2.65,
    val coarseMoisturePct: Double = 1.5,
)

data class SandConeResult(
    val holeVolumeCm3: Double,
    val wetDensityGcm3: Double,
    val moisturePct: Double,
    val dryDensityGcm3: Double,
    val effectiveMddGcm3: Double,
    val effectiveOmcPct: Double,
    val compactionPct: Double,
    val passed: Boolean,
    val coarseFractionPct: Double = 0.0,
)

data class SoilTestRecord(
    val id: String,
    val userId: String,
    val memberUids: List<String>,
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
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class LabTestRecord(
    val id: String,
    val userId: String,
    val memberUids: List<String>,
    val testNo: String,
    val materialName: String,
    val layerCode: String,
    val mdd: Double,
    val omc: Double,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class StationSheetRow(
    val id: String,
    val roadCode: String,
    val stationM: Double,
    val easting: Double,
    val northing: Double,
    val designElev: Double,
    val measuredElev: Double?,
    val deltaElevMm: Double?,
    val withinTolerance: Boolean,
)

data class IntervalCoverage(
    val fromM: Double,
    val toM: Double,
    val sourceLabel: String = "",
)

data class RoadProgressSummary(
    val roadCode: String,
    val designLengthM: Double,
    val formCoveredM: Double,
    val formPct: Double,
    val g1CoveredM: Double,
    val g1Pct: Double,
    val g2CoveredM: Double,
    val g2Pct: Double,
    val formIntervals: List<IntervalCoverage>,
    val formRemaining: List<IntervalCoverage>,
    val g1Intervals: List<IntervalCoverage>,
    val g1Remaining: List<IntervalCoverage>,
    val g2Intervals: List<IntervalCoverage>,
    val g2Remaining: List<IntervalCoverage>,
    val rawFormSumM: Double = formCoveredM,
    val over100Flag: Boolean = false,
)

data class ParsedLineItem(
    val rawLine: String,
    val company: String,
    val roadCode: String,
    val layerCode: LayerCode,
    val side: RoadSide,
    val fromM: Double,
    val toM: Double,
    val date: String,
    val confidence: Float,
)

data class NeedsReviewLine(
    val rawLine: String,
    val reasonAr: String,
    val reasonEn: String,
)

data class ParsedMessageBatch(
    val parsed: List<ParsedLineItem>,
    val needsReview: List<NeedsReviewLine>,
)

data class ProjectConstants(
    val requiredCompactionSubgradePct: Double = 95.0,
    val requiredCompactionSubbasePct: Double = 95.0,
    val elevationToleranceMm: Double = 20.0,
    val chainageReconciliationTolerancePct: Double = 0.5,
    val defaultCoarseSpecificGravity: Double = 2.65,
    val defaultLayerDepthM: Double = 0.25,
    val defaultRoadWidthM: Double = 10.0,
)

data class TeamChatMessage(
    val id: String,
    val userId: String,
    val senderName: String,
    val senderRole: String,
    val body: String,
    val roadCode: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
)

data class WorkWeekBar(
    val weekStartIso: String,
    val formM: Double,
    val g1M: Double,
    val g2M: Double,
) {
    val totalM: Double get() = formM + g1M + g2M
}

data class AccessCodeEntry(
    val code: String,
    val displayName: String,
    val role: UserRole,
    val affiliation: Affiliation,
    val entityName: String,
    val companyId: String = "",
    val active: Boolean = true,
    val builtIn: Boolean = false,
)

data class AppSession(
    val uid: String,
    val accessCode: String,
    val displayName: String,
    val role: UserRole,
    val affiliation: Affiliation,
    val entityName: String,
    val companyId: String = "",
) {
    val isSuperAdmin: Boolean get() = role == UserRole.SUPER_ADMIN
}

object AppCredits {
    const val CLIENT_NAME_AR = "شركة تنمية الريف المصري الجديد"
    const val CLIENT_NAME_EN = "Egyptian Countryside Development Co."
    const val CONSULTANT_NAME_AR = "مكتب أ.د/ حسن مهدي للاستشارات الهندسية"
    const val CONSULTANT_NAME_EN = "Prof. Dr. Hassan Mahdy Consulting Office"
    const val CREATOR_AR = "م/ عمرو حسين عيسى"
    const val CREATOR_EN = "Eng. Amr Hussein Eissa"
    const val CREATOR_PHONE = "01032258579"
    const val FOOTER_AR =
        "إنشاء: $CREATOR_AR ($CREATOR_PHONE) | بإشراف: $CONSULTANT_NAME_AR | $CLIENT_NAME_AR"
}
