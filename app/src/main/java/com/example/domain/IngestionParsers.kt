package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object IngestionParsers {

    private val roadCodeRegex = Regex(
        """\b((?:MR|SR)\s*\d+(?:\s*LINK\s*\d+)?)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val stationPairRegex = Regex(
        """(\d+\s*\+\s*\d+(?:\.\d+)?)\s*(?:الى|إلى|لـ|ل|حتى|->|—|–|-|:|to)\s*(\d+\s*\+\s*\d+(?:\.\d+)?)""",
        RegexOption.IGNORE_CASE,
    )

    private val knownCompanies = listOf(
        "ام تي ناشيونال" to listOf("ام تي", "ناشيونال", "mt", "national"),
        "الخليج" to listOf("الخليج", "khaleej", "gulf"),
        "الأندلس 2" to listOf("الاندلس 2", "الأندلس 2", "اندلس 2"),
        "الأندلس" to listOf("الاندلس", "الأندلس", "andalus"),
        "الفرماوي 2" to listOf("الفرماوي 2", "فرماوي 2"),
        "الفرماوي" to listOf("الفرماوي", "فرماوي", "faramawy"),
        "فادماك" to listOf("فادماك", "fadmac"),
        "الفتح" to listOf("الفتح", "fath"),
        "سيفن ستار" to listOf("سيفن ستار", "7 star", "seven star"),
        "المصرية" to listOf("المصريه", "المصرية"),
        "العلا" to listOf("العلا", "ola"),
        "جمعة بدر" to listOf("جمعه بدر", "جمعة بدر"),
    )

    fun parseWhatsAppMessage(
        rawText: String,
        validRoadCodes: Set<String> = emptySet(),
        defaultCompany: String = "",
        defaultDate: String = todayIso(),
    ): ParsedMessageBatch {
        val lines = rawText
            .split('\n', '؛', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val parsed = mutableListOf<ParsedLineItem>()
        val needsReview = mutableListOf<NeedsReviewLine>()

        var stickyCompany = defaultCompany
        var stickyDate = defaultDate

        for (rawLine in lines) {
            val western = StationUtils.toWesternDigits(rawLine)
            val norm = StationUtils.normalizeArabic(western)

            // Detect company header lines
            val detectedCompany = detectCompany(norm) ?: stickyCompany
            if (detectedCompany.isNotBlank()) stickyCompany = detectedCompany

            // Detect inline date YYYY-MM-DD or DD/MM/YYYY
            val dateMatch = Regex("""\b(\d{4}-\d{2}-\d{2}|\d{1,2}/\d{1,2}/\d{4})\b""").find(western)
            if (dateMatch != null) {
                stickyDate = normalizeDate(dateMatch.groupValues[1])
            }

            val roadMatch = roadCodeRegex.find(western)
            val pairMatch = stationPairRegex.find(western)

            if (roadMatch == null || pairMatch == null) {
                // Skip pure header lines like "شركة الخليج 2026-11-10" if they contain known company/date
                val isCompanyHeaderOnly = detectCompany(norm) != null && !western.contains("+")
                if (!isCompanyHeaderOnly) {
                    needsReview.add(
                        NeedsReviewLine(
                            rawLine = rawLine,
                            reasonAr = when {
                                roadMatch == null && pairMatch == null -> "لم يتم التعرف على اسم المحور أو المحطات"
                                roadMatch == null -> "لم يتم التعرف على كود الطريق (مثل MR1 أو SR2)"
                                else -> "تنسيق المحطات غير مكتمل (مطلوب من X+XXX إلى Y+YYY)"
                            },
                            reasonEn = when {
                                roadMatch == null && pairMatch == null -> "Missing road code and station range"
                                roadMatch == null -> "Missing road code (e.g., MR1, SR2)"
                                else -> "Incomplete station range (expected from X+XXX to Y+YYY)"
                            },
                        ),
                    )
                }
                continue
            }

            val canonicalRoad = roadMatch.groupValues[1]
                .uppercase(Locale.US)
                .replace(Regex("\\s+"), " ")
                .trim()

            if (validRoadCodes.isNotEmpty() && !validRoadCodes.contains(canonicalRoad)) {
                needsReview.add(
                    NeedsReviewLine(
                        rawLine = rawLine,
                        reasonAr = "كود الطريق $canonicalRoad غير موجود في قائمة المحاور المعتمدة",
                        reasonEn = "Road code $canonicalRoad not found in master alignment list",
                    ),
                )
                continue
            }

            val fromM = StationUtils.parseStation(pairMatch.groupValues[1])
            val toM = StationUtils.parseStation(pairMatch.groupValues[2])
            if (fromM == null || toM == null || toM <= fromM) {
                needsReview.add(
                    NeedsReviewLine(
                        rawLine = rawLine,
                        reasonAr = "قيم المحطات غير منطقية (النهاية يجب أن تكون أكبر من البداية)",
                        reasonEn = "Invalid station range (end must exceed start)",
                    ),
                )
                continue
            }

            val layer = detectLayer(norm)
            val side = detectSide(norm)

            parsed.add(
                ParsedLineItem(
                    rawLine = rawLine,
                    company = detectedCompany.ifBlank { "غير محدد" },
                    roadCode = canonicalRoad,
                    layerCode = layer,
                    side = side,
                    fromM = fromM,
                    toM = toM,
                    date = stickyDate,
                    confidence = if (detectedCompany.isNotBlank()) 0.94f else 0.78f,
                ),
            )
        }

        return ParsedMessageBatch(parsed = parsed, needsReview = needsReview)
    }

    private fun detectCompany(normLine: String): String? {
        for ((canonical, aliases) in knownCompanies) {
            if (aliases.any { normLine.contains(StationUtils.normalizeArabic(it)) }) {
                return canonical
            }
        }
        return null
    }

    private fun detectLayer(normLine: String): LayerCode {
        return when {
            normLine.contains("ثانيه") || normLine.contains("ثانية") ||
                normLine.contains("طبقه 2") || normLine.contains("g2") -> LayerCode.G2
            normLine.contains("اولي") || normLine.contains("أولى") ||
                normLine.contains("طبقه 1") || normLine.contains("g1") ||
                normLine.contains("اساس") -> LayerCode.G1
            normLine.contains("فرمه") || normLine.contains("form") ||
                normLine.contains("دمك") -> LayerCode.FORM
            normLine.contains("قطع") || normLine.contains("ردم") -> LayerCode.EARTHWORKS
            else -> LayerCode.FORM
        }
    }

    private fun detectSide(normLine: String): RoadSide {
        return when {
            normLine.contains("يمين") || normLine.contains("right") -> RoadSide.RIGHT
            normLine.contains("يسار") || normLine.contains("شمال") || normLine.contains("left") -> RoadSide.LEFT
            normLine.contains("منتصف") || normLine.contains("وسط") || normLine.contains("center") -> RoadSide.CENTER
            else -> RoadSide.BOTH
        }
    }

    private fun normalizeDate(raw: String): String {
        if (raw.contains("-")) return raw
        val parts = raw.split("/")
        if (parts.size == 3) {
            val d = parts[0].padStart(2, '0')
            val m = parts[1].padStart(2, '0')
            val y = parts[2]
            return "$y-$m-$d"
        }
        return raw
    }

    fun parseDeliveryCsv(csvContent: String): Pair<List<DeliverySection>, List<NeedsReviewLine>> {
        val sections = mutableListOf<DeliverySection>()
        val errors = mutableListOf<NeedsReviewLine>()
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        for ((idx, line) in lines.withIndex()) {
            if (idx == 0 && (line.startsWith("company", ignoreCase = true) || line.contains("road"))) continue
            val cols = line.split(',')
            if (cols.size < 5) {
                errors.add(NeedsReviewLine(line, "عدد الأعمدة غير كافٍ", "Insufficient CSV columns"))
                continue
            }
            val company = cols[0].trim()
            val road = cols[1].trim().uppercase(Locale.US)
            val layer = cols[2].trim().lowercase(Locale.US)
            val fromM = StationUtils.parseStation(cols[3])
            val toM = StationUtils.parseStation(cols[4])
            val date = cols.getOrNull(5)?.trim().orEmpty().ifBlank { todayIso() }
            val note = cols.getOrNull(6)?.trim().orEmpty()
            if (fromM == null || toM == null || toM <= fromM) {
                errors.add(NeedsReviewLine(line, "محطات غير صالحة في السطر ${idx + 1}", "Invalid stations at row ${idx + 1}"))
                continue
            }
            sections.add(
                DeliverySection(
                    id = computeDeliveryDedupeId(company, road, layer, fromM, toM, date),
                    company = company,
                    roadCode = road,
                    layerCode = layer,
                    fromM = fromM,
                    toM = toM,
                    date = date,
                    note = note,
                    source = "CSV_IMPORT",
                ),
            )
        }
        return sections to errors
    }

    fun parseStationSheetCsv(
        csvContent: String,
        toleranceMm: Double = 20.0,
    ): List<StationSheetRow> {
        val rows = mutableListOf<StationSheetRow>()
        val lines = csvContent.lines().map { it.trim() }.filter { it.isNotEmpty() }
        for ((idx, line) in lines.withIndex()) {
            if (idx == 0 && line.lowercase(Locale.US).contains("station")) continue
            val cols = line.split(',')
            if (cols.size < 5) continue
            val road = cols[0].trim().uppercase(Locale.US)
            val stationM = StationUtils.parseStation(cols[1]) ?: continue
            val easting = cols[2].trim().toDoubleOrNull() ?: 0.0
            val northing = cols[3].trim().toDoubleOrNull() ?: 0.0
            val designElev = cols[4].trim().toDoubleOrNull() ?: 0.0
            val measuredElev = cols.getOrNull(5)?.trim()?.toDoubleOrNull()
            val deltaMm = measuredElev?.let { (it - designElev) * 1000.0 }
            val within = deltaMm == null || kotlin.math.abs(deltaMm) <= toleranceMm
            rows.add(
                StationSheetRow(
                    id = "st_${idx}_${road}_$stationM",
                    roadCode = road,
                    stationM = stationM,
                    easting = easting,
                    northing = northing,
                    designElev = designElev,
                    measuredElev = measuredElev,
                    deltaElevMm = deltaMm,
                    withinTolerance = within,
                ),
            )
        }
        return rows
    }

    /**
     * Minimal pure-Kotlin DXF parser extracting LWPOLYLINE / LINE / POINT geometries.
     */
    fun parseDxfPolylines(
        dxfText: String,
        utmZone: Int = 36,
    ): List<RoadAxis> {
        val lines = dxfText.lines().map { it.trim() }
        val result = mutableListOf<RoadAxis>()
        var i = 0
        var polyIndex = 1

        while (i < lines.size - 1) {
            val code = lines[i]
            val value = lines[i + 1]
            if (code == "0" && (value == "LWPOLYLINE" || value == "POLYLINE")) {
                var layerName = "DXF_$polyIndex"
                val pts = mutableListOf<LatLon>()
                var curX: Double? = null
                var curY: Double? = null
                var cumLen = 0.0
                i += 2
                while (i < lines.size - 1) {
                    val c = lines[i]
                    val v = lines[i + 1]
                    if (c == "0" && v != "VERTEX") break
                    when (c) {
                        "8" -> if (v.isNotBlank()) layerName = v
                        "10" -> curX = v.toDoubleOrNull()
                        "20" -> {
                            curY = v.toDoubleOrNull()
                            if (curX != null && curY != null) {
                                val ll = if (curX > 1000.0) {
                                    GeoProjection.utmToWgs84(curX, curY, utmZone)
                                } else {
                                    LatLon(curX, curY)
                                }
                                val st = if (pts.isEmpty()) 0.0 else {
                                    cumLen += GeoProjection.haversineMeters(
                                        pts.last().lat, pts.last().lon, ll.lat, ll.lon,
                                    )
                                    cumLen
                                }
                                pts.add(ll.copy(stationM = st))
                                curX = null
                                curY = null
                            }
                        }
                    }
                    i += 2
                }
                if (pts.size >= 2) {
                    val total = pts.last().stationM
                    result.add(
                        RoadAxis(
                            code = layerName.uppercase(Locale.US),
                            lengthM = total,
                            startM = 0.0,
                            endM = total,
                            parts = listOf(RoadPart(0.0, total, pts)),
                            projectId = "DXF_IMPORT",
                        ),
                    )
                    polyIndex++
                }
            } else {
                i += 2
            }
        }
        return result
    }

    /**
     * Parses KML XML into RoadAxis geometries while preserving Placemark name and attributes.
     */
    fun parseKmlText(kmlText: String): List<RoadAxis> {
        val result = mutableListOf<RoadAxis>()
        val placemarkRegex = Regex("""<Placemark\b[^>]*>(.*?)</Placemark>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val nameRegex = Regex("""<name>(.*?)</name>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val coordsRegex = Regex("""<coordinates>(.*?)</coordinates>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))

        var idx = 1
        for (pmMatch in placemarkRegex.findAll(kmlText)) {
            val block = pmMatch.groupValues[1]
            val rawName = nameRegex.find(block)?.groupValues?.get(1)?.trim()
                ?.replace("<![CDATA[", "")?.replace("]]>", "")?.trim()
                .orEmpty().ifBlank { "KMZ_$idx" }

            val parts = mutableListOf<RoadPart>()
            var offsetCursor = 0.0
            for (coordMatch in coordsRegex.findAll(block)) {
                val rawCoords = coordMatch.groupValues[1].trim()
                val pts = mutableListOf<LatLon>()
                var partLen = 0.0
                for (token in rawCoords.split(Regex("""\s+"""))) {
                    val nums = token.split(',')
                    if (nums.size >= 2) {
                        val lon = nums[0].toDoubleOrNull()
                        val lat = nums[1].toDoubleOrNull()
                        if (lon != null && lat != null) {
                            if (pts.isNotEmpty()) {
                                partLen += GeoProjection.haversineMeters(pts.last().lat, pts.last().lon, lat, lon)
                            }
                            pts.add(LatLon(lon = lon, lat = lat, stationM = offsetCursor + partLen))
                        }
                    }
                }
                if (pts.size >= 2) {
                    parts.add(RoadPart(offsetM = offsetCursor, endM = offsetCursor + partLen, points = pts))
                    offsetCursor += partLen
                }
            }
            if (parts.isNotEmpty()) {
                result.add(
                    RoadAxis(
                        code = rawName.uppercase(Locale.US),
                        lengthM = offsetCursor,
                        startM = 0.0,
                        endM = offsetCursor,
                        parts = parts,
                        projectId = "KMZ_IMPORT",
                    ),
                )
                idx++
            }
        }
        return result
    }

    fun parseKmzBytes(kmzBytes: ByteArray): List<RoadAxis> {
        val kmlTexts = mutableListOf<String>()
        java.util.zip.ZipInputStream(kmzBytes.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".kml", ignoreCase = true)) {
                    kmlTexts.add(zis.readBytes().toString(Charsets.UTF_8))
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return kmlTexts.flatMap { parseKmlText(it) }
    }

    fun exportRoadsToKmzBytes(
        roads: List<RoadAxis>,
        progressMap: Map<String, RoadProgressSummary>,
    ): ByteArray {
        val kml = exportRoadsToKml(roads, progressMap)
        val baos = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(java.util.zip.ZipEntry("doc.kml"))
            zos.write(kml.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
        return baos.toByteArray()
    }

    /**
     * Deterministic PrimaryKey for delivery intervals so repeated WhatsApp/CSV/Excel
     * imports update idempotently without ever creating duplicates or sync loops.
     */
    fun computeDeliveryDedupeId(
        company: String,
        roadCode: String,
        layerCode: String,
        fromM: Double,
        toM: Double,
        date: String,
    ): String {
        val canonical = listOf(
            StationUtils.normalizeArabic(company),
            roadCode.uppercase(Locale.US).trim(),
            layerCode.lowercase(Locale.US).trim(),
            fromM.toLong().toString(),
            toM.toLong().toString(),
            date.trim(),
        ).joinToString("|")
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
        return "del_" + digest.joinToString("") { "%02x".format(it) }.take(20)
    }

    fun formatDeliveriesForWhatsApp(sections: List<DeliverySection>): String {
        if (sections.isEmpty()) return ""
        val grouped = sections.groupBy { it.company.ifBlank { "عام" } }
        return buildString {
            appendLine("📋 ملخص تسليمات الريف المصرى:")
            for ((comp, list) in grouped) {
                appendLine("شركة $comp")
                for (s in list) {
                    val lyr = LayerCode.fromCode(s.layerCode).arName
                    appendLine("${s.roadCode} من ${StationUtils.formatStationPlain(s.fromM)} إلى ${StationUtils.formatStationPlain(s.toM)} $lyr (${s.date})")
                }
            }
        }.trim()
    }

    fun exportRoadsToKml(
        roads: List<RoadAxis>,
        progressMap: Map<String, RoadProgressSummary>,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<kml xmlns="http://www.opengis.net/kml/2.2">""")
        sb.appendLine("<Document>")
        sb.appendLine("<name>الريف المصرى — شبكة مدقات غرب غرب المنيا</name>")
        for (road in roads) {
            val prog = progressMap[road.code]
            sb.appendLine("<Placemark>")
            sb.appendLine("<name>${escapeXml(road.code)}</name>")
            sb.appendLine(
                "<description>${escapeXml("الطول: ${road.lengthM.toInt()} م | فرمة: ${prog?.formPct?.toInt() ?: 0}% | أولى: ${prog?.g1Pct?.toInt() ?: 0}% | ثانية: ${prog?.g2Pct?.toInt() ?: 0}%")}</description>",
            )
            sb.appendLine("<MultiGeometry>")
            for (part in road.parts) {
                sb.appendLine("<LineString><tessellate>1</tessellate><coordinates>")
                for (pt in part.points) {
                    sb.append("${pt.lon},${pt.lat},0 ")
                }
                sb.appendLine("</coordinates></LineString>")
            }
            sb.appendLine("</MultiGeometry>")
            sb.appendLine("</Placemark>")
        }
        sb.appendLine("</Document>")
        sb.appendLine("</kml>")
        return sb.toString()
    }

    fun exportRoadsToDxf(roads: List<RoadAxis>): String = buildString {
        appendLine("0")
        appendLine("SECTION")
        appendLine("2")
        appendLine("ENTITIES")
        for (road in roads) {
            val layer = road.code.replace(Regex("""[^\w\-]"""), "_").ifBlank { "ROAD" }
            for (part in road.parts) {
                if (part.points.size < 2) continue
                appendLine("0")
                appendLine("LWPOLYLINE")
                appendLine("8")
                appendLine(layer)
                appendLine("90")
                appendLine(part.points.size.toString())
                appendLine("70")
                appendLine("0")
                for (pt in part.points) {
                    appendLine("10")
                    appendLine(String.format(Locale.US, "%.6f", pt.lon))
                    appendLine("20")
                    appendLine(String.format(Locale.US, "%.6f", pt.lat))
                }
            }
        }
        appendLine("0")
        appendLine("ENDSEC")
        appendLine("0")
        appendLine("EOF")
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun todayIso(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
