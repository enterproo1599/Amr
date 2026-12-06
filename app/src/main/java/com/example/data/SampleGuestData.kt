package com.example.data

import com.example.domain.LatLon
import com.example.domain.RoadAxis
import com.example.domain.RoadPart

/**
 * Strictly isolated, offline-capable, anonymized SAMPLE data for Read-Only Guest Mode.
 * SECURITY INVARIANT: Never expose contractor company names, WIR documents, lab tests,
 * soil tests, site photos, user emails/phones, or financial amounts here.
 */
data class GuestSummaryMetric(
    val projectId: String,
    val titleAr: String,
    val titleEn: String,
    val scopeAr: String,
    val scopeEn: String,
    val formPct: Double,
    val g1Pct: Double,
    val g2Pct: Double,
    val overallPct: Double,
    val sampleNoteAr: String,
)

data class GuestCorridorShape(
    val code: String,
    val categoryAr: String,
    val categoryEn: String,
    val lengthM: Double,
    val completionPct: Double,
    val points: List<LatLon>,
)

object SampleGuestData {

    val summaryMetrics: List<GuestSummaryMetric> = listOf(
        GuestSummaryMetric(
            projectId = "P1_154KM",
            titleAr = "بيانات نموذجية مجمعة — شبكة المدقات (SAMPLE)",
            titleEn = "Sample Aggregated Overview — Corridor Network (SAMPLE)",
            scopeAr = "نطاق عمل إجمالي (١٥٤.٥ كم تقريباً)",
            scopeEn = "Aggregated Network Scope (~154.5 km)",
            formPct = 82.0,
            g1Pct = 54.0,
            g2Pct = 21.0,
            overallPct = 52.3,
            sampleNoteAr = "أرقام نموذجية توضيحية للمراجعة العامة — تتطلب صلاحية الدخول لعرض بيانات الشركات والفحص.",
        ),
        GuestSummaryMetric(
            projectId = "P2_7KM",
            titleAr = "بيانات نموذجية مجمعة — المجمع الخدمي (SAMPLE)",
            titleEn = "Sample Aggregated Overview — Service Complex (SAMPLE)",
            scopeAr = "نطاق عمل إجمالي (٧ كم تقريباً)",
            scopeEn = "Aggregated Complex Scope (~7 km)",
            formPct = 68.0,
            g1Pct = 35.0,
            g2Pct = 10.0,
            overallPct = 37.7,
            sampleNoteAr = "أرقام نموذجية مجمعة للعرض العام فقط.",
        ),
        GuestSummaryMetric(
            projectId = "BASINS",
            titleAr = "بيانات نموذجية مجمعة — أحواض التجميع (SAMPLE)",
            titleEn = "Sample Aggregated Overview — Basins (SAMPLE)",
            scopeAr = "أعمال الحفر والتجهيز المجمعة",
            scopeEn = "Aggregated Basin Earthworks",
            formPct = 90.0,
            g1Pct = 76.0,
            g2Pct = 0.0,
            overallPct = 83.0,
            sampleNoteAr = "نسب عامة بدون تفاصيل تعاقدية.",
        ),
    )

    val sampleMapShapes: List<GuestCorridorShape> = listOf(
        GuestCorridorShape(
            code = "SAMPLE-AXIS-A",
            categoryAr = "محور رئيسي (نموذج عرض)",
            categoryEn = "Primary Corridor (Sample)",
            lengthM = 4500.0,
            completionPct = 100.0,
            points = listOf(
                LatLon(29.885, 28.205, 0.0),
                LatLon(29.920, 28.220, 2250.0),
                LatLon(29.955, 28.235, 4500.0),
            ),
        ),
        GuestCorridorShape(
            code = "SAMPLE-AXIS-B",
            categoryAr = "محور فرعي (نموذج عرض)",
            categoryEn = "Secondary Link (Sample)",
            lengthM = 3200.0,
            completionPct = 58.0,
            points = listOf(
                LatLon(29.895, 28.248, 0.0),
                LatLon(29.918, 28.232, 1600.0),
                LatLon(29.942, 28.215, 3200.0),
            ),
        ),
        GuestCorridorShape(
            code = "SAMPLE-AXIS-C",
            categoryAr = "قطاع مخطط (نموذج عرض)",
            categoryEn = "Planned Segment (Sample)",
            lengthM = 2800.0,
            completionPct = 15.0,
            points = listOf(
                LatLon(29.905, 28.268, 0.0),
                LatLon(29.935, 28.258, 1400.0),
                LatLon(29.962, 28.250, 2800.0),
            ),
        ),
    )

    fun toGuestPreviewRoads(): List<RoadAxis> = sampleMapShapes.map { s ->
        RoadAxis(
            code = s.code,
            lengthM = s.lengthM,
            startM = 0.0,
            endM = s.lengthM,
            parts = listOf(RoadPart(0.0, s.lengthM, s.points)),
            primaryCompany = "", // Strictly empty in Guest Mode
            projectId = "GUEST_SAMPLE",
        )
    }
}
