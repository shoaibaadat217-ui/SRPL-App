package com.example.data.remote

import com.example.data.model.AuctionPlayer
import com.example.data.model.AuctionState
import com.example.data.model.FixtureMatch
import com.example.data.model.TeamInfo
import com.example.data.model.teamColorFor
import com.example.data.seed.SrplSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
private data class LivePushPayload(
    val pass: String,
    val state: AuctionState
)

class SrplNetworkClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    suspend fun fetchTabCsv(tabName: String): List<List<String>> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(tabName, "UTF-8")
        val url =
            "https://docs.google.com/spreadsheets/d/${SrplSeedData.SHEET_ID}/gviz/tq?tqx=out:csv&sheet=$encoded&_=${System.currentTimeMillis()}"
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            parseCsv(body)
        }
    }

    suspend fun fetchTeams(): List<TeamInfo> {
        val rows = fetchTabCsv("Teams")
        return rows.mapNotNull { row ->
            val name = row.getOrNull(0)?.trim().orEmpty()
            if (name.isEmpty()) return@mapNotNull null
            TeamInfo(
                name = name,
                captain = row.getOrNull(1)?.trim().orEmpty(),
                group = row.getOrNull(2)?.trim()?.uppercase().orEmpty(),
                color = teamColorFor(name)
            )
        }
    }

    suspend fun fetchMatches(): List<FixtureMatch> {
        val rows = fetchTabCsv("Matches")
        return rows.mapNotNull { row ->
            val time = row.getOrNull(0)?.trim().orEmpty()
            val teamA = row.getOrNull(3)?.trim().orEmpty()
            val teamB = row.getOrNull(4)?.trim().orEmpty()
            if (time.isEmpty() && teamA.isEmpty()) return@mapNotNull null
            FixtureMatch(
                time = time,
                group = row.getOrNull(1)?.trim()?.uppercase().orEmpty(),
                label = row.getOrNull(2)?.trim().orEmpty(),
                teamA = teamA,
                teamB = teamB,
                winner = row.getOrNull(5)?.trim().orEmpty(),
                score = row.getOrNull(6)?.trim().orEmpty()
            )
        }
    }

    suspend fun fetchAllPlayerPhotos(): Map<String, String> {
        val rows = fetchTabCsv("Auction")
        val map = LinkedHashMap<String, String>()
        SrplSeedData.manualPhoto.forEach { (k, v) ->
            map[k.trim().lowercase()] = v
        }
        rows.forEach { row ->
            val name = row.getOrNull(0)?.trim().orEmpty()
            if (name.isEmpty()) return@forEach
            val key = name.replace(Regex("\\s*\\(C\\)\\s*$", RegexOption.IGNORE_CASE), "")
                .trim()
                .lowercase()
            if (key.isEmpty() || map.containsKey(key)) return@forEach
            val rawPhoto = row.getOrNull(5)?.trim().orEmpty()
            val id = extractDrivePhotoId(rawPhoto)
            if (id.isNotBlank()) {
                map[key] = id
            }
        }
        return map
    }

    suspend fun fetchAuctionPlayers(): List<AuctionPlayer> {
        val rows = fetchTabCsv("Auction")
        val parsed = rows.mapNotNull { row ->
            val name = row.getOrNull(0)?.trim().orEmpty()
            if (name.isEmpty()) return@mapNotNull null
            val key = name.lowercase()
            val rawPhoto = row.getOrNull(5)?.trim().orEmpty()
            AuctionPlayer(
                key = key,
                name = name,
                category = row.getOrNull(1)?.trim().orEmpty(),
                jerseyName = row.getOrNull(3)?.trim().orEmpty(),
                jerseyNumber = row.getOrNull(4)?.trim().orEmpty(),
                photo = SrplSeedData.manualPhoto[key] ?: extractDrivePhotoId(rawPhoto),
                previousTeam = row.getOrNull(6)?.trim().orEmpty(),
                slot = row.getOrNull(7)?.trim()?.uppercase().orEmpty()
            )
        }
        return SrplSeedData.applyAuctionList(parsed)
    }

    suspend fun fetchLiveState(): AuctionState? {
        val rows = fetchTabCsv("Live")
        val raw = rows.firstOrNull()?.firstOrNull()?.trim().orEmpty()
        if (raw.isEmpty()) return null
        return json.decodeFromString<AuctionState>(raw)
    }

    suspend fun pushLiveState(pass: String, state: AuctionState): Boolean = withContext(Dispatchers.IO) {
        val payload = json.encodeToString(LivePushPayload(pass = pass, state = state))
        val body = payload.toRequestBody("text/plain; charset=utf-8".toMediaType())
        val req = Request.Builder().url(SrplSeedData.LIVE_URL).post(body).build()
        client.newCall(req).execute().use { resp ->
            resp.isSuccessful || resp.code in 200..399
        }
    }

    private fun extractDrivePhotoId(url: String): String {
        val idParam = Regex("[?&]id=([\\w-]+)").find(url)?.groupValues?.getOrNull(1)
        if (!idParam.isNullOrEmpty()) return idParam
        val pathParam = Regex("/d/([\\w-]+)").find(url)?.groupValues?.getOrNull(1)
        return pathParam.orEmpty()
    }

    private fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    cur.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        row.add(cur.toString())
                        cur.clear()
                    }
                    '\n', '\r' -> {
                        if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                        row.add(cur.toString())
                        rows.add(row)
                        row = mutableListOf()
                        cur.clear()
                    }
                    else -> cur.append(c)
                }
            }
            i++
        }
        if (cur.isNotEmpty() || row.isNotEmpty()) {
            row.add(cur.toString())
            rows.add(row)
        }
        return rows.drop(1).filter { r -> r.any { it.trim().isNotEmpty() } }
    }
}
