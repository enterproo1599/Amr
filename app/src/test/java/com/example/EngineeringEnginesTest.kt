package com.example

import com.example.domain.DeliverySection
import com.example.domain.GeoProjection
import com.example.domain.IngestionParsers
import com.example.domain.LayerCode
import com.example.domain.LatLon
import com.example.domain.RoadAxis
import com.example.domain.RoadPart
import com.example.domain.RoadSide
import com.example.domain.SandConeCalculator
import com.example.domain.SandConeInput
import com.example.domain.SegmentGrade
import com.example.domain.StationUtils
import com.example.domain.WirEngine
import com.example.domain.WirOutcome
import com.example.domain.WirRecord
import com.example.domain.WirSegment
import com.example.domain.WirStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineeringEnginesTest {

    @Test
    fun `station parsing formatting and unicode bidi isolate`() {
        assertEquals(40.0, StationUtils.parseStation("0+040")!!, 0.001)
        assertEquals(2380.5, StationUtils.parseStation("2+380.5")!!, 0.001)
        assertEquals(1040.0, StationUtils.parseStation("١+٠٤٠")!!, 0.001)

        val formatted = StationUtils.formatStation(40.0)
        assertTrue(formatted.startsWith("\u2066"))
        assertTrue(formatted.endsWith("\u2069"))
        assertTrue(formatted.contains("0+040"))

        val normalized = StationUtils.normalizeArabic("الأندلسَ — فرمة أولى ١٢")
        assertTrue(normalized.contains("الاندلس"))
        assertTrue(normalized.contains("فرمه اولي 12"))
    }

    @Test
    fun `wir segment tiling splitting outcome derivation and overlap rules`() {
        val initial = listOf(WirSegment(0.0, 400.0, SegmentGrade.A))
        val split1 = WirEngine.splitSegmentAt(initial, 160.0, SegmentGrade.C)
        assertEquals(2, split1.size)
        assertEquals(0.0, split1[0].fromM, 0.01)
        assertEquals(160.0, split1[0].toM, 0.01)
        assertEquals(160.0, split1[1].fromM, 0.01)
        assertEquals(400.0, split1[1].toM, 0.01)
        assertEquals(WirOutcome.PARTIALLY_APPROVED, WirEngine.deriveOverallOutcome(split1))

        val parentWir = WirRecord(
            id = "wir_1",
            userId = "u1",
            memberUids = listOf("u1"),
            reqNo = "WIR-1",
            projectId = "P1_154KM",
            companyId = "الخليج",
            roadCode = "SR2",
            element = RoadSide.BOTH,
            layerCode = LayerCode.FORM,
            fromStationM = 0.0,
            toStationM = 400.0,
            status = WirStatus.DECIDED,
            overallOutcome = WirOutcome.PARTIALLY_APPROVED,
            segments = split1,
        )

        // Overlapping approved 0+000..0+160 must fail validation
        val overlapCandidate = parentWir.copy(
            id = "wir_2",
            reqNo = "WIR-2",
            fromStationM = 100.0,
            toStationM = 200.0,
            status = WirStatus.DRAFT,
        )
        val overlapCheck = WirEngine.validateWirSubmission(overlapCandidate, listOf(parentWir), emptyList(), enforcePrerequisite = false)
        assertFalse(overlapCheck.isValid)
        assertTrue(overlapCheck.overlaps.isNotEmpty())

        // Resubmission strictly inside rejected 160..400 must pass
        val resub = WirEngine.createResubmissionDraft(parentWir, split1[1], "wir_resub", "WIR-1-R2", "u1")
        val resubCheck = WirEngine.validateWirSubmission(resub, listOf(parentWir), emptyList(), enforcePrerequisite = false)
        assertTrue(resubCheck.isValid)

        // N-1 prerequisite: requesting G1 where FORM is missing 200..300 must flag prerequisiteGap
        val g1Candidate = parentWir.copy(
            id = "wir_g1",
            reqNo = "WIR-G1",
            layerCode = LayerCode.G1,
            fromStationM = 0.0,
            toStationM = 300.0,
        )
        val prereqCheck = WirEngine.validateWirSubmission(g1Candidate, listOf(parentWir), emptyList(), enforcePrerequisite = true)
        assertFalse(prereqCheck.isValid)
        assertNotNull(prereqCheck.prerequisiteGap)
        assertEquals(LayerCode.FORM, prereqCheck.prerequisiteGap!!.requiredLayer)
    }

    @Test
    fun `progress aggregation merges overlaps and flags over 100 percent`() {
        val road = RoadAxis(
            code = "SR99",
            lengthM = 1000.0,
            startM = 0.0,
            endM = 1000.0,
            parts = listOf(RoadPart(0.0, 1000.0, listOf(LatLon(29.9, 28.2, 0.0), LatLon(29.91, 28.2, 1000.0)))),
        )
        val secs = listOf(
            DeliverySection("s1", "الخليج", "SR99", "form", 0.0, 700.0, "2026-10-01"),
            DeliverySection("s2", "الخليج", "SR99", "form", 500.0, 1000.0, "2026-10-02"),
        )
        val summary = WirEngine.computeRoadProgress(road, secs, emptyList())
        assertEquals(1000.0, summary.formCoveredM, 0.01)
        assertEquals(100.0, summary.formPct, 0.01)
        assertTrue(summary.over100Flag)
        assertTrue(summary.formRemaining.isEmpty())
    }

    @Test
    fun `sand cone calculator standard and astm d4718 oversize correction`() {
        val rhoSand = SandConeCalculator.calibrateSandDensity(
            massApparatusBeforeG = 7100.0,
            massApparatusAfterMoldG = 3536.0,
            massSandInConeG = 420.0,
            moldVolumeCm3 = 2124.0,
        )
        assertEquals(1.48, rhoSand, 0.01)

        val stdResult = SandConeCalculator.calculate(
            SandConeInput(
                massBeforeG = 6520.0,
                massAfterG = 3180.0,
                coneMassG = 420.0,
                sandDensityGcm3 = rhoSand,
                wetSoilMassG = 4080.0,
                tinMassG = 45.0,
                tinPlusWetSoilG = 295.0,
                tinPlusDrySoilG = 276.5,
                proctorMddGcm3 = 2.14,
                proctorOmcPct = 7.8,
                requiredCompactionPct = 95.0,
            ),
        )
        assertTrue(stdResult.holeVolumeCm3 > 1900.0)
        assertTrue(stdResult.dryDensityGcm3 in 1.85..2.05)
        assertEquals(stdResult.compactionPct >= 95.0, stdResult.passed)

        val oversizeResult = SandConeCalculator.calculate(
            SandConeInput(
                massBeforeG = 6520.0,
                massAfterG = 3180.0,
                coneMassG = 420.0,
                sandDensityGcm3 = rhoSand,
                wetSoilMassG = 4200.0,
                tinMassG = 45.0,
                tinPlusWetSoilG = 295.0,
                tinPlusDrySoilG = 276.5,
                proctorMddGcm3 = 2.10,
                proctorOmcPct = 8.2,
                oversizeCorrected = true,
                coarseRetainedMassG = 600.0,
                totalDrySampleMassG = 3600.0,
                coarseSpecificGravity = 2.65,
            ),
        )
        assertTrue(oversizeResult.effectiveMddGcm3 > 2.10)
        assertEquals(16.67, oversizeResult.coarseFractionPct, 0.1)
    }

    @Test
    fun `geo projection utm36n roundtrip and whatsapp arabic parser`() {
        val lat = 28.232891
        val lon = 29.877351
        val utm = GeoProjection.wgs84ToUtm(lat, lon, 36)
        val back = GeoProjection.utmToWgs84(utm.easting, utm.northing, 36)
        assertEquals(lat, back.lat, 0.0001)
        assertEquals(lon, back.lon, 0.0001)

        val msg = """
            شركة الخليج
            SR2 من 0+040 الى 0+160 يمين الطبقة الاولى دمك
            طريق MR3 كم ١+٢٠٠ : ١+٤٨٠ فرمة
            رسالة ناقصة بدون محطات
        """.trimIndent()
        val batch = IngestionParsers.parseWhatsAppMessage(msg, setOf("SR2", "MR3"))
        assertEquals(2, batch.parsed.size)
        assertEquals(1, batch.needsReview.size)
        assertEquals("SR2", batch.parsed[0].roadCode)
        assertEquals(LayerCode.G1, batch.parsed[0].layerCode)
        assertEquals(RoadSide.RIGHT, batch.parsed[0].side)
        assertEquals(40.0, batch.parsed[0].fromM, 0.01)
        assertEquals(160.0, batch.parsed[0].toM, 0.01)
        assertEquals(1200.0, batch.parsed[1].fromM, 0.01)
        assertEquals(1480.0, batch.parsed[1].toM, 0.01)
    }
}
