package com.example.domain

enum class ChecklistSeverity {
    OK,
    WARNING,
    MISSING,
}

data class CompletenessCheckItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val detailAr: String,
    val detailEn: String,
    val severity: ChecklistSeverity,
    val targetRoute: String,
)

object ProjectCompletenessEngine {

    fun evaluate(
        activeProjectId: String,
        roads: List<RoadAxis>,
        stationRows: List<StationSheetRow>,
        labTests: List<LabTestRecord>,
        soilTests: List<SoilTestRecord>,
        wirs: List<WirRecord>,
        outboxCount: Int,
    ): List<CompletenessCheckItem> {
        val items = mutableListOf<CompletenessCheckItem>()

        // 1. Corridor GIS geometry check
        val projectRoads = roads.filter { activeProjectId != "P1_154KM" || it.projectId == "P1_154KM" || it.projectId == "DXF_IMPORT" || it.projectId == "KMZ_IMPORT" }
        items.add(
            CompletenessCheckItem(
                id = "gis_alignments",
                titleAr = "محاور المشروع والمسارات الهندسية",
                titleEn = "Road Alignments & Geometry",
                detailAr = "محمل ${projectRoads.size} محور بإحداثيات مساحية متكاملة",
                detailEn = "${projectRoads.size} aligned corridors loaded",
                severity = if (projectRoads.isNotEmpty()) ChecklistSeverity.OK else ChecklistSeverity.MISSING,
                targetRoute = "map",
            ),
        )

        // 2. Station elevation & tolerance check
        val outOfTolStations = stationRows.count { !it.withinTolerance }
        items.add(
            when {
                stationRows.isEmpty() -> CompletenessCheckItem(
                    id = "station_levels",
                    titleAr = "شيت المناسيب والمساحة الميدانية",
                    titleEn = "Survey Elevation Station Sheet",
                    detailAr = "لم يتم استيراد نقاط مناسيب للمراجعة بعد",
                    detailEn = "No survey level rows imported yet",
                    severity = ChecklistSeverity.MISSING,
                    targetRoute = "roads",
                )
                outOfTolStations > 0 -> CompletenessCheckItem(
                    id = "station_levels",
                    titleAr = "انحراف مناسيب عن السماحية (DEFAULT)",
                    titleEn = "Level Tolerance Alerts",
                    detailAr = "يوجد $outOfTolStations نقطة تتجاوز سماحية ±20 مم",
                    detailEn = "$outOfTolStations point(s) exceed ±20mm tolerance",
                    severity = ChecklistSeverity.WARNING,
                    targetRoute = "roads",
                )
                else -> CompletenessCheckItem(
                    id = "station_levels",
                    titleAr = "نقاط المساحة والمناسيب",
                    titleEn = "Survey Level Checks",
                    detailAr = "${stationRows.size} نقطة ضمن السماحية التصميمية",
                    detailEn = "${stationRows.size} point(s) within tolerance",
                    severity = ChecklistSeverity.OK,
                    targetRoute = "roads",
                )
            },
        )

        // 3. Lab Proctor reference curves check (Form / G1 / G2)
        val hasG1Proctor = labTests.any { it.layerCode.equals("g1", ignoreCase = true) }
        val hasFormProctor = labTests.any { it.layerCode.equals("form", ignoreCase = true) }
        items.add(
            if (hasG1Proctor && hasFormProctor) {
                CompletenessCheckItem(
                    id = "lab_proctor",
                    titleAr = "منحنيات بروكتور المعملية (MDD/OMC)",
                    titleEn = "Lab Proctor Reference Curves",
                    detailAr = "مكتملة للفرمة والتربة الزلطية (${labTests.size} اختبار)",
                    detailEn = "Complete for Forma & Subbase (${labTests.size} tests)",
                    severity = ChecklistSeverity.OK,
                    targetRoute = "lab",
                )
            } else {
                val missing = buildList {
                    if (!hasFormProctor) add("الفرمة")
                    if (!hasG1Proctor) add("الطبقة الأولى")
                }.joinToString("، ")
                CompletenessCheckItem(
                    id = "lab_proctor",
                    titleAr = "نقص منحنى بروكتور معملي",
                    titleEn = "Missing Lab Proctor Curve",
                    detailAr = "يرجى إضافة مرجع MDD لطبقة: $missing",
                    detailEn = "Add Proctor curve for missing layers",
                    severity = ChecklistSeverity.WARNING,
                    targetRoute = "lab",
                )
            },
        )

        // 4. Failed compaction tests alert
        val failedCompaction = soilTests.count { !it.passed }
        if (failedCompaction > 0) {
            items.add(
                CompletenessCheckItem(
                    id = "failed_compaction",
                    titleAr = "اختبارات دمك دون الحد المطلوب",
                    titleEn = "Failed Compaction Tests",
                    detailAr = "$failedCompaction اختبار بحاجة لإعادة دك وإعادة اختبار",
                    detailEn = "$failedCompaction test(s) below required compaction",
                    severity = ChecklistSeverity.WARNING,
                    targetRoute = "lab",
                ),
            )
        }

        // 5. Pending WIR queue
        val pendingWirs = wirs.count {
            it.status == WirStatus.SUBMITTED || it.status == WirStatus.SURVEY_REVIEW || it.status == WirStatus.CONSULTANT_REVIEW
        }
        items.add(
            CompletenessCheckItem(
                id = "pending_wirs",
                titleAr = "طلبات الفحص قيد البت (WIR)",
                titleEn = "Pending WIR Reviews",
                detailAr = if (pendingWirs == 0) "لا توجد طلبات متأخرة" else "$pendingWirs طلب بانتظار المراجعة",
                detailEn = if (pendingWirs == 0) "All WIRs reviewed" else "$pendingWirs WIR awaiting review",
                severity = if (pendingWirs > 0) ChecklistSeverity.WARNING else ChecklistSeverity.OK,
                targetRoute = "wir",
            ),
        )

        // 6. Offline sync outbox
        if (outboxCount > 0) {
            items.add(
                CompletenessCheckItem(
                    id = "sync_outbox",
                    titleAr = "سجلات بانتظار المزامنة السحابية",
                    titleEn = "Offline Sync Queue",
                    detailAr = "$outboxCount عنصر محفوظ محلياً لحين توفر الشبكة",
                    detailEn = "$outboxCount record(s) queued for cloud sync",
                    severity = ChecklistSeverity.WARNING,
                    targetRoute = "more",
                ),
            )
        }

        return items
    }
}
