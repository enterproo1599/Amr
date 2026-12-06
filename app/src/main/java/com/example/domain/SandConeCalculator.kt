package com.example.domain

import kotlin.math.roundToInt

/**
 * Sand-Cone Field Density & Compaction Calculator (ASTM D1556)
 * with optional ASTM D4718 Oversize Coarse-Fraction Correction.
 */
object SandConeCalculator {

    private const val WATER_DENSITY_GCM3 = 1.0

    fun calibrateSandDensity(
        massApparatusBeforeG: Double,
        massApparatusAfterMoldG: Double,
        massSandInConeG: Double,
        moldVolumeCm3: Double,
    ): Double {
        require(moldVolumeCm3 > 0.0) { "Mold volume must be positive" }
        val sandInMold = massApparatusBeforeG - massApparatusAfterMoldG - massSandInConeG
        require(sandInMold > 0.0) { "Sand in mold must be positive" }
        return sandInMold / moldVolumeCm3
    }

    fun calculate(input: SandConeInput): SandConeResult {
        val sandUsedInHoleG = (input.massBeforeG - input.massAfterG - input.coneMassG).coerceAtLeast(1e-6)
        require(input.sandDensityGcm3 > 0.0) { "Sand bulk density must be positive" }
        val holeVolumeCm3 = sandUsedInHoleG / input.sandDensityGcm3

        val wetDensity = input.wetSoilMassG / holeVolumeCm3

        val drySoilTinNet = (input.tinPlusDrySoilG - input.tinMassG).coerceAtLeast(1e-6)
        val waterMassG = (input.tinPlusWetSoilG - input.tinPlusDrySoilG).coerceAtLeast(0.0)
        val moisturePct = (waterMassG / drySoilTinNet) * 100.0

        val dryDensity = wetDensity / (1.0 + moisturePct / 100.0)

        var effectiveMdd = input.proctorMddGcm3
        var effectiveOmc = input.proctorOmcPct
        var coarseFractionPct = 0.0

        if (input.oversizeCorrected && input.totalDrySampleMassG > 0.0 && input.coarseRetainedMassG > 0.0) {
            val pc = (input.coarseRetainedMassG / input.totalDrySampleMassG).coerceIn(0.0, 0.99)
            val pf = 1.0 - pc
            coarseFractionPct = pc * 100.0
            val gm = input.coarseSpecificGravity.coerceAtLeast(1.0)
            // ASTM D4718: MDD_corr = 100 / ( (100 * Pf / MDD_f) + (100 * Pc / (Gm * rho_w)) )
            val denominator = (pf / input.proctorMddGcm3) + (pc / (gm * WATER_DENSITY_GCM3))
            if (denominator > 0.0) {
                effectiveMdd = 1.0 / denominator
            }
            effectiveOmc = pf * input.proctorOmcPct + pc * input.coarseMoisturePct
        }

        val compactionPct = if (effectiveMdd > 0.0) (dryDensity / effectiveMdd) * 100.0 else 0.0
        val passed = compactionPct >= input.requiredCompactionPct

        return SandConeResult(
            holeVolumeCm3 = round2(holeVolumeCm3),
            wetDensityGcm3 = round3(wetDensity),
            moisturePct = round2(moisturePct),
            dryDensityGcm3 = round3(dryDensity),
            effectiveMddGcm3 = round3(effectiveMdd),
            effectiveOmcPct = round2(effectiveOmc),
            compactionPct = round2(compactionPct),
            passed = passed,
            coarseFractionPct = round2(coarseFractionPct),
        )
    }

    private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
    private fun round3(v: Double): Double = (v * 1000.0).roundToInt() / 1000.0
}
