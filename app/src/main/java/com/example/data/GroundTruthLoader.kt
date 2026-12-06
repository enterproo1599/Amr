package com.example.data

import android.content.Context
import com.example.domain.BasinCompanyRow
import com.example.domain.DeliverySection
import com.example.domain.ExecutiveCompanyRow
import com.example.domain.LatLon
import com.example.domain.RoadAxis
import com.example.domain.RoadPart
import org.json.JSONArray
import org.json.JSONObject

data class GroundTruthBundle(
    val roads: List<RoadAxis>,
    val deliverySections: List<DeliverySection>,
    val comps154Km: List<ExecutiveCompanyRow>,
    val comps154Total: ExecutiveCompanyRow,
    val complex7Km: List<ExecutiveCompanyRow>,
    val complex7Total: ExecutiveCompanyRow,
    val basins: List<BasinCompanyRow>,
    val basinsTotal: BasinCompanyRow,
    val asOf154Km: String,
    val asOfComplex: String,
    val asOfBasins: String,
    val asOfSections: String,
)

object GroundTruthLoader {

    fun loadFromAssets(context: Context): GroundTruthBundle {
        val raw = context.assets.open("base_data.json").bufferedReader().use { it.readText() }
        return parseFromJsonString(raw)
    }

    fun parseFromJsonString(jsonText: String): GroundTruthBundle {
        val root = JSONObject(jsonText)

        // 1. Delivery sections (778 rows)
        val secsArr = root.getJSONArray("secs")
        val sections = ArrayList<DeliverySection>(secsArr.length())
        val roadCompanyVotes = HashMap<String, HashMap<String, Int>>()

        for (i in 0 until secsArr.length()) {
            val row = secsArr.getJSONArray(i)
            val company = row.optString(0)
            val road = row.optString(1)
            val layer = row.optString(2)
            val fromM = row.optDouble(3, 0.0)
            val toM = row.optDouble(4, 0.0)
            val date = row.optString(5)
            val note = row.optString(6)
            sections.add(
                DeliverySection(
                    id = "seed_${i}_${road}_${layer}",
                    company = company,
                    roadCode = road,
                    layerCode = layer,
                    fromM = fromM,
                    toM = toM,
                    date = date,
                    note = note,
                    source = "SEED",
                ),
            )
            if (company.isNotBlank() && road.isNotBlank()) {
                val map = roadCompanyVotes.getOrPut(road) { HashMap() }
                map[company] = (map[company] ?: 0) + 1
            }
        }

        // 2. Road alignments (46 roads)
        val roadsObj = root.getJSONObject("roads")
        val roadKeys = roadsObj.keys().asSequence().toList().sortedWith(
            compareBy<String>(
                { !it.startsWith("MR") },
                { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: 999 },
                { it },
            ),
        )
        val roads = ArrayList<RoadAxis>(roadKeys.size)
        for (code in roadKeys) {
            val rObj = roadsObj.getJSONObject(code)
            val partsArr = rObj.getJSONArray("parts")
            val parts = ArrayList<RoadPart>(partsArr.length())
            for (p in 0 until partsArr.length()) {
                val pObj = partsArr.getJSONObject(p)
                val ptsArr = pObj.getJSONArray("pts")
                val pts = ArrayList<LatLon>(ptsArr.length())
                for (k in 0 until ptsArr.length()) {
                    val pt = ptsArr.getJSONArray(k)
                    pts.add(
                        LatLon(
                            lon = pt.getDouble(0),
                            lat = pt.getDouble(1),
                            stationM = pt.optDouble(2, 0.0),
                        ),
                    )
                }
                parts.add(
                    RoadPart(
                        offsetM = pObj.optDouble("off", 0.0),
                        endM = pObj.optDouble("end", 0.0),
                        points = pts,
                    ),
                )
            }
            val primaryCompany = roadCompanyVotes[code]
                ?.maxByOrNull { it.value }
                ?.key
                .orEmpty()
            roads.add(
                RoadAxis(
                    code = code,
                    lengthM = rObj.optDouble("len", 0.0),
                    startM = rObj.optDouble("start", 0.0),
                    endM = rObj.optDouble("end", 0.0),
                    parts = parts,
                    primaryCompany = primaryCompany,
                    projectId = "P1_154KM",
                ),
            )
        }

        // 3. Executive tables
        val compsArr = root.getJSONArray("comps")
        val comps = (0 until compsArr.length()).map { parseExecRow(compsArr.getJSONArray(it)) }
        val ctotal = parseExecRow(root.getJSONArray("ctotal"))

        val cxArr = root.getJSONArray("cx")
        val cx = (0 until cxArr.length()).map { parseExecRow(cxArr.getJSONArray(it)) }
        val cxt = parseExecRow(root.getJSONArray("cxt"))

        val basArr = root.getJSONArray("bas")
        val bas = (0 until basArr.length()).map { parseBasinRow(basArr.getJSONArray(it)) }
        val bast = parseBasinRow(root.getJSONArray("bast"))

        return GroundTruthBundle(
            roads = roads,
            deliverySections = sections,
            comps154Km = comps,
            comps154Total = ctotal,
            complex7Km = cx,
            complex7Total = cxt,
            basins = bas,
            basinsTotal = bast,
            asOf154Km = root.optString("asOf", "23/11/2026"),
            asOfComplex = root.optString("cxAsOf", "23/11/2026"),
            asOfBasins = root.optString("basAsOf", "05/11/2026"),
            asOfSections = root.optString("secsAsOf", "2026-11-10"),
        )
    }

    private fun parseExecRow(arr: JSONArray): ExecutiveCompanyRow = ExecutiveCompanyRow(
        company = arr.optString(0),
        totalLengthKm = arr.optDouble(1, 0.0),
        cutDesignM3 = arr.optDouble(2, 0.0),
        cutDoneM3 = arr.optDouble(3, 0.0),
        fillDesignM3 = arr.optDouble(4, 0.0),
        fillDoneM3 = arr.optDouble(5, 0.0),
        formDoneM = arr.optDouble(6, 0.0),
        formPct = arr.optDouble(7, 0.0),
        formRemainingM = arr.optDouble(8, 0.0),
        g1DoneM = arr.optDouble(9, 0.0),
        g1Pct = arr.optDouble(10, 0.0),
        g2DoneM = arr.optDouble(11, 0.0),
        g2Pct = arr.optDouble(12, 0.0),
        overallWeightedPct = arr.optDouble(13, 0.0),
    )

    private fun parseBasinRow(arr: JSONArray): BasinCompanyRow = BasinCompanyRow(
        company = arr.optString(0),
        count6000Target = arr.optInt(1, 0),
        count6000Done = arr.optInt(2, 0),
        cut6000DesignM3 = arr.optDouble(3, 0.0),
        cut6000DoneM3 = arr.optDouble(4, 0.0),
        pct6000 = arr.optDouble(5, 0.0),
        count1000Target = arr.optInt(6, 0),
        count1000Done = arr.optInt(7, 0),
        cut1000DesignM3 = arr.optDouble(8, 0.0),
        cut1000DoneM3 = arr.optDouble(9, 0.0),
        pct1000 = arr.optDouble(10, 0.0),
    )
}
