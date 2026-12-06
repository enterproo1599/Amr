package com.example.domain

import kotlin.math.abs

data class OverlapConflict(
    val conflictingWirId: String,
    val conflictingReqNo: String,
    val overlapFromM: Double,
    val overlapToM: Double,
)

data class PrerequisiteGap(
    val requiredLayer: LayerCode,
    val missingIntervals: List<IntervalCoverage>,
)

data class WirValidationResult(
    val isValid: Boolean,
    val overlaps: List<OverlapConflict> = emptyList(),
    val prerequisiteGap: PrerequisiteGap? = null,
    val resubmissionBoundsError: String? = null,
    val rangeError: String? = null,
)

object WirEngine {

    /**
     * Tiles [fromM, toM] cleanly without gaps or overlaps using sorted split boundaries.
     * Any point outside (fromM, toM) is ignored; duplicates are merged.
     */
    fun tileSegments(
        fromM: Double,
        toM: Double,
        requestedSegments: List<WirSegment>,
    ): List<WirSegment> {
        require(toM > fromM) { "toM ($toM) must be strictly greater than fromM ($fromM)" }
        if (requestedSegments.isEmpty()) {
            return listOf(WirSegment(fromM = fromM, toM = toM, grade = SegmentGrade.A))
        }

        val boundaries = sortedSetOf<Double>()
        boundaries.add(fromM)
        boundaries.add(toM)
        for (seg in requestedSegments) {
            val s = seg.fromM.coerceIn(fromM, toM)
            val e = seg.toM.coerceIn(fromM, toM)
            if (e > s) {
                boundaries.add(s)
                boundaries.add(e)
            }
        }

        val sortedPoints = boundaries.toList()
        val rawTiled = mutableListOf<WirSegment>()
        for (i in 0 until sortedPoints.lastIndex) {
            val start = sortedPoints[i]
            val end = sortedPoints[i + 1]
            if (end - start <= 1e-6) continue
            val mid = (start + end) / 2.0
            val matching = requestedSegments.lastOrNull { mid >= it.fromM && mid <= it.toM }
                ?: requestedSegments.first()
            rawTiled.add(
                WirSegment(
                    fromM = start,
                    toM = end,
                    grade = matching.grade,
                    comment = matching.comment,
                ),
            )
        }
        return rawTiled
    }

    /**
     * Splits an existing segment list at [splitAtM] into two adjacent segments.
     */
    fun splitSegmentAt(
        segments: List<WirSegment>,
        splitAtM: Double,
        newUpperGrade: SegmentGrade? = null,
    ): List<WirSegment> {
        val out = mutableListOf<WirSegment>()
        for (seg in segments) {
            if (splitAtM > seg.fromM + 1e-6 && splitAtM < seg.toM - 1e-6) {
                out.add(seg.copy(toM = splitAtM))
                out.add(
                    seg.copy(
                        fromM = splitAtM,
                        grade = newUpperGrade ?: seg.grade,
                    ),
                )
            } else {
                out.add(seg)
            }
        }
        return out
    }

    fun deriveOverallOutcome(segments: List<WirSegment>): WirOutcome {
        if (segments.isEmpty()) return WirOutcome.PENDING
        val approvedCount = segments.count { it.grade.countsAsApproved }
        return when (approvedCount) {
            segments.size -> WirOutcome.APPROVED
            0 -> WirOutcome.NOT_APPROVED
            else -> WirOutcome.PARTIALLY_APPROVED
        }
    }

    /**
     * Merges overlapping or adjacent intervals into sorted, disjoint intervals.
     */
    fun mergeIntervals(intervals: List<IntervalCoverage>): List<IntervalCoverage> {
        val valid = intervals
            .filter { it.toM > it.fromM }
            .sortedWith(compareBy<IntervalCoverage> { it.fromM }.thenBy { it.toM })
        if (valid.isEmpty()) return emptyList()

        val merged = mutableListOf<IntervalCoverage>()
        var current = valid.first()
        for (i in 1 until valid.size) {
            val next = valid[i]
            if (next.fromM <= current.toM + 1e-6) {
                current = current.copy(
                    toM = maxOf(current.toM, next.toM),
                    sourceLabel = if (current.sourceLabel == next.sourceLabel) current.sourceLabel else "MERGED",
                )
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    fun computeRemainingIntervals(
        startM: Double,
        endM: Double,
        covered: List<IntervalCoverage>,
    ): List<IntervalCoverage> {
        if (endM <= startM) return emptyList()
        val merged = mergeIntervals(
            covered.mapNotNull {
                val s = maxOf(startM, it.fromM)
                val e = minOf(endM, it.toM)
                if (e > s) it.copy(fromM = s, toM = e) else null
            },
        )
        val remaining = mutableListOf<IntervalCoverage>()
        var cursor = startM
        for (c in merged) {
            if (c.fromM > cursor + 1e-6) {
                remaining.add(IntervalCoverage(cursor, c.fromM, "REMAINING"))
            }
            cursor = maxOf(cursor, c.toM)
        }
        if (cursor < endM - 1e-6) {
            remaining.add(IntervalCoverage(cursor, endM, "REMAINING"))
        }
        return remaining
    }

    fun sumLength(intervals: List<IntervalCoverage>): Double =
        intervals.sumOf { (it.toM - it.fromM).coerceAtLeast(0.0) }

    /**
     * Extracts all approved coverage intervals for a given road & layer from:
     * 1) Approved WIR segments (A/B in DECIDED WIRs), excluding WITHDRAWN and superseded WIRs
     * 2) Baseline delivery sections (sections.csv / GroundTruth)
     */
    fun collectApprovedIntervals(
        roadCode: String,
        layer: LayerCode,
        wirs: List<WirRecord>,
        deliverySections: List<DeliverySection>,
    ): List<IntervalCoverage> {
        val list = mutableListOf<IntervalCoverage>()
        for (sec in deliverySections) {
            if (sec.roadCode.equals(roadCode, ignoreCase = true) &&
                sec.layerCode.equals(layer.code, ignoreCase = true) &&
                sec.toM > sec.fromM
            ) {
                list.add(IntervalCoverage(sec.fromM, sec.toM, sec.company))
            }
        }
        for (wir in wirs) {
            if (!wir.roadCode.equals(roadCode, ignoreCase = true)) continue
            if (wir.layerCode != layer) continue
            if (wir.status == WirStatus.WITHDRAWN) continue
            if (wir.status == WirStatus.DECIDED) {
                if (wir.segments.isNotEmpty()) {
                    for (seg in wir.segments) {
                        if (seg.grade.countsAsApproved && seg.toM > seg.fromM) {
                            list.add(IntervalCoverage(seg.fromM, seg.toM, wir.reqNo))
                        }
                    }
                } else if (wir.overallOutcome == WirOutcome.APPROVED) {
                    list.add(IntervalCoverage(wir.fromStationM, wir.toStationM, wir.reqNo))
                }
            }
        }
        return mergeIntervals(list)
    }

    fun checkPrerequisite(
        roadCode: String,
        targetLayer: LayerCode,
        fromM: Double,
        toM: Double,
        wirs: List<WirRecord>,
        deliverySections: List<DeliverySection>,
    ): PrerequisiteGap? {
        val requiredLayer = when (targetLayer) {
            LayerCode.G1 -> LayerCode.FORM
            LayerCode.G2 -> LayerCode.G1
            else -> return null
        }
        val approvedPrev = collectApprovedIntervals(roadCode, requiredLayer, wirs, deliverySections)
        val gaps = computeRemainingIntervals(fromM, toM, approvedPrev)
        return if (gaps.isEmpty()) null else PrerequisiteGap(requiredLayer, gaps)
    }

    fun findOverlappingWirs(
        candidateId: String,
        roadCode: String,
        layer: LayerCode,
        element: RoadSide,
        fromM: Double,
        toM: Double,
        supersedesWirId: String,
        existingWirs: List<WirRecord>,
    ): List<OverlapConflict> {
        val conflicts = mutableListOf<OverlapConflict>()
        for (other in existingWirs) {
            if (other.id == candidateId) continue
            if (!other.roadCode.equals(roadCode, ignoreCase = true)) continue
            if (other.layerCode != layer) continue
            if (other.status == WirStatus.WITHDRAWN) continue
            if (other.id == supersedesWirId && supersedesWirId.isNotBlank()) continue

            // Side overlap check: BOTH conflicts with everything; Left != Right
            val sideOverlap = element == RoadSide.BOTH ||
                other.element == RoadSide.BOTH ||
                element == other.element
            if (!sideOverlap) continue

            // If existing WIR is decided, only A/B segments block new submissions; C/D allow resubmission
            val blockingIntervals = if (other.status == WirStatus.DECIDED && other.segments.isNotEmpty()) {
                other.segments.filter { it.grade.countsAsApproved }.map { it.fromM to it.toM }
            } else if (other.status == WirStatus.DECIDED && other.overallOutcome == WirOutcome.NOT_APPROVED) {
                emptyList()
            } else {
                listOf(other.fromStationM to other.toStationM)
            }

            for ((bStart, bEnd) in blockingIntervals) {
                val oStart = maxOf(fromM, bStart)
                val oEnd = minOf(toM, bEnd)
                if (oEnd > oStart + 1e-6) {
                    conflicts.add(
                        OverlapConflict(
                            conflictingWirId = other.id,
                            conflictingReqNo = other.reqNo,
                            overlapFromM = oStart,
                            overlapToM = oEnd,
                        ),
                    )
                }
            }
        }
        return conflicts
    }

    fun validateWirSubmission(
        candidate: WirRecord,
        existingWirs: List<WirRecord>,
        deliverySections: List<DeliverySection>,
        enforcePrerequisite: Boolean = true,
    ): WirValidationResult {
        if (candidate.toStationM <= candidate.fromStationM) {
            return WirValidationResult(
                isValid = false,
                rangeError = "محطة النهاية يجب أن تكون أكبر من محطة البداية",
            )
        }

        // Check resubmission range bounds if supersedesWirId is set
        var boundsError: String? = null
        if (candidate.supersedesWirId.isNotBlank()) {
            val parent = existingWirs.firstOrNull { it.id == candidate.supersedesWirId }
            if (parent != null) {
                val rejectedSegs = parent.segments.filter { !it.grade.countsAsApproved }
                val coveredByRejected = rejectedSegs.any {
                    candidate.fromStationM >= it.fromM - 1e-6 && candidate.toStationM <= it.toM + 1e-6
                }
                if (rejectedSegs.isNotEmpty() && !coveredByRejected) {
                    boundsError = "نطاق إعادة التقديم يجب أن يكون داخل الأجزاء المرفوضة (C/D) فقط"
                }
            }
        }

        val overlaps = findOverlappingWirs(
            candidateId = candidate.id,
            roadCode = candidate.roadCode,
            layer = candidate.layerCode,
            element = candidate.element,
            fromM = candidate.fromStationM,
            toM = candidate.toStationM,
            supersedesWirId = candidate.supersedesWirId,
            existingWirs = existingWirs,
        )

        val prereqGap = if (enforcePrerequisite) {
            checkPrerequisite(
                roadCode = candidate.roadCode,
                targetLayer = candidate.layerCode,
                fromM = candidate.fromStationM,
                toM = candidate.toStationM,
                wirs = existingWirs,
                deliverySections = deliverySections,
            )
        } else {
            null
        }

        val valid = overlaps.isEmpty() && prereqGap == null && boundsError == null
        return WirValidationResult(
            isValid = valid,
            overlaps = overlaps,
            prerequisiteGap = prereqGap,
            resubmissionBoundsError = boundsError,
        )
    }

    fun createResubmissionDraft(
        parent: WirRecord,
        rejectedSegment: WirSegment,
        newId: String,
        newReqNo: String,
        userId: String,
    ): WirRecord {
        return parent.copy(
            id = newId,
            userId = userId,
            reqNo = newReqNo,
            fromStationM = rejectedSegment.fromM,
            toStationM = rejectedSegment.toM,
            status = WirStatus.DRAFT,
            overallOutcome = WirOutcome.PENDING,
            attemptNo = parent.attemptNo + 1,
            supersedesWirId = parent.id,
            surveyComments = "",
            consultantComments = "",
            segments = emptyList(),
            version = 1,
            syncStatus = "PENDING",
        )
    }

    fun computeRoadProgress(
        road: RoadAxis,
        deliverySections: List<DeliverySection>,
        wirs: List<WirRecord>,
    ): RoadProgressSummary {
        val designLen = road.lengthM.coerceAtLeast(1.0)
        val rawFormSum = deliverySections
            .filter {
                it.roadCode.equals(road.code, ignoreCase = true) &&
                    it.layerCode.equals(LayerCode.FORM.code, ignoreCase = true)
            }
            .sumOf { (it.toM - it.fromM).coerceAtLeast(0.0) }

        val formMerged = collectApprovedIntervals(road.code, LayerCode.FORM, wirs, deliverySections)
        val g1Merged = collectApprovedIntervals(road.code, LayerCode.G1, wirs, deliverySections)
        val g2Merged = collectApprovedIntervals(road.code, LayerCode.G2, wirs, deliverySections)

        val formCovered = sumLength(formMerged).coerceAtMost(designLen)
        val g1Covered = sumLength(g1Merged).coerceAtMost(designLen)
        val g2Covered = sumLength(g2Merged).coerceAtMost(designLen)

        val formRem = computeRemainingIntervals(road.startM, road.endM, formMerged)
        val g1Rem = computeRemainingIntervals(road.startM, road.endM, g1Merged)
        val g2Rem = computeRemainingIntervals(road.startM, road.endM, g2Merged)

        val over100 = rawFormSum > designLen + 1.0 ||
            abs(sumLength(formMerged) - rawFormSum) > 5.0 && rawFormSum > designLen

        return RoadProgressSummary(
            roadCode = road.code,
            designLengthM = designLen,
            formCoveredM = formCovered,
            formPct = (formCovered / designLen * 100.0).coerceIn(0.0, 100.0),
            g1CoveredM = g1Covered,
            g1Pct = (g1Covered / designLen * 100.0).coerceIn(0.0, 100.0),
            g2CoveredM = g2Covered,
            g2Pct = (g2Covered / designLen * 100.0).coerceIn(0.0, 100.0),
            formIntervals = formMerged,
            formRemaining = formRem,
            g1Intervals = g1Merged,
            g1Remaining = g1Rem,
            g2Intervals = g2Merged,
            g2Remaining = g2Rem,
            rawFormSumM = rawFormSum,
            over100Flag = over100,
        )
    }
}
