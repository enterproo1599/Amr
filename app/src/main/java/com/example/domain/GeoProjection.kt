package com.example.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class CoordinateCrs(val epsg: Int, val arName: String, val enName: String) {
    WGS84(4326, "WGS84 (خط طول / عرض)", "WGS84 (Lat/Lon)"),
    UTM_35N(32635, "UTM Zone 35N", "UTM 35N"),
    UTM_36N(32636, "UTM Zone 36N (المنيا)", "UTM 36N (Minya)"),
    UTM_37N(32637, "UTM Zone 37N", "UTM 37N"),
    EGYPT_1907_RED_BELT(22992, "حزام مصر الأحمر (EPSG:22992)", "Egypt 1907 Red Belt"),
    EGYPT_1907_PURPLE_BELT(22993, "حزام مصر البنفسجي (EPSG:22993)", "Egypt 1907 Purple Belt"),
    EGYPT_1907_EXTENDED_PURPLE(22994, "حزام مصر الممتد (EPSG:22994)", "Egypt 1907 Extended Belt"),
}

data class ProjectedCoord(
    val easting: Double,
    val northing: Double,
    val crs: CoordinateCrs,
)

data class SnapResult(
    val roadCode: String,
    val stationM: Double,
    val offsetM: Double,
    val projectedPoint: LatLon,
)

data class ReconciliationResult(
    val designLengthM: Double,
    val geometryLengthM: Double,
    val deltaM: Double,
    val deltaPct: Double,
    val withinTolerance: Boolean,
)

object GeoProjection {

    private const val EARTH_RADIUS_M = 6371000.0
    private const val WGS84_A = 6378137.0
    private const val WGS84_F = 1.0 / 298.257223563
    private const val WGS84_E2 = 2 * WGS84_F - WGS84_F * WGS84_F

    // Helmert 1906 ellipsoid for Egypt 1907 belts
    private const val HELMERT_A = 6378200.0
    private const val HELMERT_F = 1.0 / 298.3
    private const val HELMERT_E2 = 2 * HELMERT_F - HELMERT_F * HELMERT_F

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_M * c
    }

    fun polylineLengthMeters(points: List<LatLon>): Double {
        if (points.size < 2) return 0.0
        var sum = 0.0
        for (i in 0 until points.lastIndex) {
            sum += haversineMeters(points[i].lat, points[i].lon, points[i + 1].lat, points[i + 1].lon)
        }
        return sum
    }

    fun roadGeometryLengthMeters(road: RoadAxis): Double =
        road.parts.sumOf { polylineLengthMeters(it.points) }

    fun reconcileLength(
        road: RoadAxis,
        tolerancePct: Double = 0.5,
    ): ReconciliationResult {
        val geomLen = roadGeometryLengthMeters(road)
        val designLen = road.lengthM.coerceAtLeast(1.0)
        val delta = geomLen - designLen
        val pct = abs(delta) / designLen * 100.0
        return ReconciliationResult(
            designLengthM = road.lengthM,
            geometryLengthM = geomLen,
            deltaM = delta,
            deltaPct = pct,
            withinTolerance = pct <= tolerancePct,
        )
    }

    fun wgs84ToUtm(lat: Double, lon: Double, zone: Int = 36): ProjectedCoord {
        val crs = when (zone) {
            35 -> CoordinateCrs.UTM_35N
            37 -> CoordinateCrs.UTM_37N
            else -> CoordinateCrs.UTM_36N
        }
        val lonOrigin = (zone - 1) * 6.0 - 180.0 + 3.0
        val (e, n) = transverseMercatorForward(
            latDeg = lat,
            lonDeg = lon,
            a = WGS84_A,
            e2 = WGS84_E2,
            k0 = 0.9996,
            lon0Deg = lonOrigin,
            lat0Deg = 0.0,
            falseEasting = 500000.0,
            falseNorthing = 0.0,
        )
        return ProjectedCoord(e, n, crs)
    }

    fun utmToWgs84(easting: Double, northing: Double, zone: Int = 36): LatLon {
        val lonOrigin = (zone - 1) * 6.0 - 180.0 + 3.0
        return transverseMercatorInverse(
            easting = easting,
            northing = northing,
            a = WGS84_A,
            e2 = WGS84_E2,
            k0 = 0.9996,
            lon0Deg = lonOrigin,
            lat0Deg = 0.0,
            falseEasting = 500000.0,
            falseNorthing = 0.0,
        )
    }

    fun wgs84ToEgyptBelt(lat: Double, lon: Double, crs: CoordinateCrs): ProjectedCoord {
        val (lon0, lat0, fe, fn) = when (crs) {
            CoordinateCrs.EGYPT_1907_PURPLE_BELT -> listOf(27.0, 30.0, 700000.0, 200000.0)
            CoordinateCrs.EGYPT_1907_EXTENDED_PURPLE -> listOf(27.0, 23.0, 700000.0, 200000.0)
            else -> listOf(31.0, 30.0, 615000.0, 810000.0)
        }
        // Molodensky-like approximate shift WGS84 -> Old Egyptian (Helmert 1906)
        val latAdj = lat + 0.00112
        val lonAdj = lon + 0.00138
        val (e, n) = transverseMercatorForward(
            latDeg = latAdj,
            lonDeg = lonAdj,
            a = HELMERT_A,
            e2 = HELMERT_E2,
            k0 = 1.0,
            lon0Deg = lon0,
            lat0Deg = lat0,
            falseEasting = fe,
            falseNorthing = fn,
        )
        return ProjectedCoord(e, n, crs)
    }

    fun egyptBeltToWgs84(easting: Double, northing: Double, crs: CoordinateCrs): LatLon {
        val (lon0, lat0, fe, fn) = when (crs) {
            CoordinateCrs.EGYPT_1907_PURPLE_BELT -> listOf(27.0, 30.0, 700000.0, 200000.0)
            CoordinateCrs.EGYPT_1907_EXTENDED_PURPLE -> listOf(27.0, 23.0, 700000.0, 200000.0)
            else -> listOf(31.0, 30.0, 615000.0, 810000.0)
        }
        val helmertLatLon = transverseMercatorInverse(
            easting = easting,
            northing = northing,
            a = HELMERT_A,
            e2 = HELMERT_E2,
            k0 = 1.0,
            lon0Deg = lon0,
            lat0Deg = lat0,
            falseEasting = fe,
            falseNorthing = fn,
        )
        return LatLon(
            lon = helmertLatLon.lon - 0.00138,
            lat = helmertLatLon.lat - 0.00112,
        )
    }

    fun interpolateSegment(road: RoadAxis, fromM: Double, toM: Double): List<List<LatLon>> {
        val result = mutableListOf<List<LatLon>>()
        for (part in road.parts) {
            if (part.points.size < 2) continue
            val segStart = maxOf(fromM, part.offsetM)
            val segEnd = minOf(toM, part.endM)
            if (segEnd <= segStart) continue

            val subPts = mutableListOf<LatLon>()
            for (i in 0 until part.points.lastIndex) {
                val p1 = part.points[i]
                val p2 = part.points[i + 1]
                val s1 = p1.stationM
                val s2 = p2.stationM
                if (s2 <= s1) continue
                val overlapStart = maxOf(segStart, s1)
                val overlapEnd = minOf(segEnd, s2)
                if (overlapEnd <= overlapStart) continue

                val t1 = (overlapStart - s1) / (s2 - s1)
                val t2 = (overlapEnd - s1) / (s2 - s1)
                val startPt = LatLon(
                    lon = p1.lon + (p2.lon - p1.lon) * t1,
                    lat = p1.lat + (p2.lat - p1.lat) * t1,
                    stationM = overlapStart,
                )
                val endPt = LatLon(
                    lon = p1.lon + (p2.lon - p1.lon) * t2,
                    lat = p1.lat + (p2.lat - p1.lat) * t2,
                    stationM = overlapEnd,
                )
                if (subPts.isEmpty()) subPts.add(startPt)
                subPts.add(endPt)
            }
            if (subPts.size >= 2) result.add(subPts)
        }
        return result
    }

    fun snapGpsToNearestRoad(lat: Double, lon: Double, roads: List<RoadAxis>): SnapResult? {
        var best: SnapResult? = null
        val latRad = Math.toRadians(lat)
        val metersPerDegLat = 110800.0
        val metersPerDegLon = 111320.0 * cos(latRad)

        for (road in roads) {
            for (part in road.parts) {
                for (i in 0 until part.points.lastIndex) {
                    val a = part.points[i]
                    val b = part.points[i + 1]
                    val ax = (a.lon - lon) * metersPerDegLon
                    val ay = (a.lat - lat) * metersPerDegLat
                    val bx = (b.lon - lon) * metersPerDegLon
                    val by = (b.lat - lat) * metersPerDegLat
                    val dx = bx - ax
                    val dy = by - ay
                    val lenSq = dx * dx + dy * dy
                    val t = if (lenSq <= 1e-6) 0.0 else (-(ax * dx + ay * dy) / lenSq).coerceIn(0.0, 1.0)
                    val px = ax + t * dx
                    val py = ay + t * dy
                    val dist = sqrt(px * px + py * py)
                    val station = a.stationM + t * (b.stationM - a.stationM)
                    if (best == null || dist < best.offsetM) {
                        best = SnapResult(
                            roadCode = road.code,
                            stationM = station,
                            offsetM = dist,
                            projectedPoint = LatLon(
                                lon = a.lon + t * (b.lon - a.lon),
                                lat = a.lat + t * (b.lat - a.lat),
                                stationM = station,
                            ),
                        )
                    }
                }
            }
        }
        return best
    }

    fun douglasPeucker(points: List<LatLon>, epsilonDeg: Double): List<LatLon> {
        if (points.size <= 2) return points
        var maxDist = 0.0
        var index = 0
        val first = points.first()
        val last = points.last()
        for (i in 1 until points.lastIndex) {
            val d = perpendicularDist(points[i], first, last)
            if (d > maxDist) {
                maxDist = d
                index = i
            }
        }
        return if (maxDist > epsilonDeg) {
            val left = douglasPeucker(points.subList(0, index + 1), epsilonDeg)
            val right = douglasPeucker(points.subList(index, points.size), epsilonDeg)
            left.dropLast(1) + right
        } else {
            listOf(first, last)
        }
    }

    private fun perpendicularDist(p: LatLon, a: LatLon, b: LatLon): Double {
        val dx = b.lon - a.lon
        val dy = b.lat - a.lat
        val mag = sqrt(dx * dx + dy * dy)
        if (mag < 1e-12) return sqrt((p.lon - a.lon).pow(2) + (p.lat - a.lat).pow(2))
        return abs(dy * p.lon - dx * p.lat + b.lon * a.lat - b.lat * a.lon) / mag
    }

    private fun meridionalArc(latRad: Double, a: Double, e2: Double): Double {
        val e4 = e2 * e2
        val e6 = e4 * e2
        return a * (
            (1 - e2 / 4 - 3 * e4 / 64 - 5 * e6 / 256) * latRad -
                (3 * e2 / 8 + 3 * e4 / 32 + 45 * e6 / 1024) * sin(2 * latRad) +
                (15 * e4 / 256 + 45 * e6 / 1024) * sin(4 * latRad) -
                (35 * e6 / 3072) * sin(6 * latRad)
            )
    }

    private fun transverseMercatorForward(
        latDeg: Double,
        lonDeg: Double,
        a: Double,
        e2: Double,
        k0: Double,
        lon0Deg: Double,
        lat0Deg: Double,
        falseEasting: Double,
        falseNorthing: Double,
    ): Pair<Double, Double> {
        val lat = Math.toRadians(latDeg)
        val lon = Math.toRadians(lonDeg)
        val lon0 = Math.toRadians(lon0Deg)
        val lat0 = Math.toRadians(lat0Deg)

        val ep2 = e2 / (1 - e2)
        val sinLat = sin(lat)
        val cosLat = cos(lat)
        val tanLat = tan(lat)

        val n = a / sqrt(1 - e2 * sinLat * sinLat)
        val t = tanLat * tanLat
        val c = ep2 * cosLat * cosLat
        val A = cosLat * (lon - lon0)
        val M = meridionalArc(lat, a, e2)
        val M0 = meridionalArc(lat0, a, e2)

        val easting = falseEasting + k0 * n * (
            A + (1 - t + c) * A.pow(3) / 6 +
                (5 - 18 * t + t * t + 72 * c - 58 * ep2) * A.pow(5) / 120
            )
        val northing = falseNorthing + k0 * (
            M - M0 + n * tanLat * (
                A * A / 2 +
                    (5 - t + 9 * c + 4 * c * c) * A.pow(4) / 24 +
                    (61 - 58 * t + t * t + 600 * c - 330 * ep2) * A.pow(6) / 720
                )
            )
        return easting to northing
    }

    private fun transverseMercatorInverse(
        easting: Double,
        northing: Double,
        a: Double,
        e2: Double,
        k0: Double,
        lon0Deg: Double,
        lat0Deg: Double,
        falseEasting: Double,
        falseNorthing: Double,
    ): LatLon {
        val ep2 = e2 / (1 - e2)
        val e1 = (1 - sqrt(1 - e2)) / (1 + sqrt(1 - e2))
        val M0 = meridionalArc(Math.toRadians(lat0Deg), a, e2)
        val M = M0 + (northing - falseNorthing) / k0
        val mu = M / (a * (1 - e2 / 4 - 3 * e2 * e2 / 64 - 5 * e2.pow(3) / 256))

        val phi1 = mu +
            (3 * e1 / 2 - 27 * e1.pow(3) / 32) * sin(2 * mu) +
            (21 * e1 * e1 / 16 - 55 * e1.pow(4) / 32) * sin(4 * mu) +
            (151 * e1.pow(3) / 96) * sin(6 * mu) +
            (1097 * e1.pow(4) / 512) * sin(8 * mu)

        val sinP = sin(phi1)
        val cosP = cos(phi1)
        val tanP = tan(phi1)
        val C1 = ep2 * cosP * cosP
        val T1 = tanP * tanP
        val N1 = a / sqrt(1 - e2 * sinP * sinP)
        val R1 = a * (1 - e2) / (1 - e2 * sinP * sinP).pow(1.5)
        val D = (easting - falseEasting) / (N1 * k0)

        val lat = phi1 - (N1 * tanP / R1) * (
            D * D / 2 -
                (5 + 3 * T1 + 10 * C1 - 4 * C1 * C1 - 9 * ep2) * D.pow(4) / 24 +
                (61 + 90 * T1 + 298 * C1 + 45 * T1 * T1 - 252 * ep2 - 3 * C1 * C1) * D.pow(6) / 720
            )
        val lon = Math.toRadians(lon0Deg) + (
            D -
                (1 + 2 * T1 + C1) * D.pow(3) / 6 +
                (5 - 2 * C1 + 28 * T1 - 3 * C1 * C1 + 8 * ep2 + 24 * T1 * T1) * D.pow(5) / 120
            ) / cosP

        return LatLon(lon = Math.toDegrees(lon), lat = Math.toDegrees(lat))
    }

    fun inferUtmZone(lon: Double): Int = (floor((lon + 180.0) / 6.0).toInt() + 1).coerceIn(1, 60)
}
