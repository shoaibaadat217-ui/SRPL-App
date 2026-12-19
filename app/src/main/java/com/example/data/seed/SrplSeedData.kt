package com.example.data.seed

import com.example.data.model.AuctionPlayer
import com.example.data.model.FixtureMatch
import com.example.data.model.OrganiserContact
import com.example.data.model.OrganiserMember
import com.example.data.model.PastChampion
import com.example.data.model.SquadPlayer
import com.example.data.model.TeamInfo
import com.example.data.model.teamColorFor
import androidx.compose.ui.graphics.Color

object SrplSeedData {
    const val SHEET_ID = "11P74VRF57EZegZbAaWp_736CUuhtGJMVZcYkuf31mrM"
    const val FORM_LINK =
        "https://docs.google.com/forms/d/e/1FAIpQLSe47U22J5jTQV-10CyBSV_1oeeEdXbldiBbG6st0LFLssHWfg/viewform"
    const val UPI_ID = "mazharp1999-1@okicici"
    const val UPI_NAME = "Mazhar Patel"
    const val MAP_LINK = "https://maps.app.goo.gl/fe5NijPHrn3bZ5tN9?g_st=iw"
    const val INSTA_LINK = "https://www.instagram.com/srpl_season_4"
    const val EVENT_START_EPOCH_MS = 1798129800000L // 2026-12-24T22:00:00+05:30
    const val LIVE_URL =
        "https://script.google.com/macros/s/AKfycbz8QspYp-0Ji5qqBiG_XfjGOTYU1hXzl0YPAtEMyHsbCg08EDOvqGK6I7un6hSm00e4/exec"
    const val PUBLIC_LIVE_WEB_URL = "https://shoaibaadat217-ui.github.io/SRPL-App/"
    const val AUTH_HASH =
        "87f4457e93315e65c916ca9b089fed40820f49b7cd189db5813d43e276a99fae"

    val defaultTeams: List<TeamInfo> = listOf(
        TeamInfo("Sahakar Road's Nawab", "Tousif Shaikh", "A", teamColorFor("nawab")),
        TeamInfo("Sahakar Road's Royal", "Danish Khan", "A", teamColorFor("royal")),
        TeamInfo("Sahakar Road's Kings", "Salman Shaikh", "A", teamColorFor("kings")),
        TeamInfo("Sahakar Road's Maharaja", "Sachin", "B", teamColorFor("maharaja")),
        TeamInfo("Sahakar Road's Prince", "Nadir Khan", "B", teamColorFor("prince")),
        TeamInfo("Sahakar Road's Sultan", "Danish Shaikh", "B", teamColorFor("sultan"))
    )

    val mentors: Map<String, String> = mapOf(
        "maharaja" to "Zameer Shaikh",
        "royal" to "Qayyum Qureshi",
        "nawab" to "Mazhar Khan",
        "sultan" to "Nasir Chacha",
        "prince" to "Aijaz Shaikh",
        "kings" to "Arif Shaikh"
    )

    val captainPrices: Map<String, Int> = mapOf(
        "nawab" to 1500,
        "kings" to 1500,
        "royal" to 1500,
        "prince" to 1500
    )

    val rosters: Map<String, List<SquadPlayer>> = mapOf(
        "nawab" to listOf(
            SquadPlayer("Hameed Shaikh", "Bowler", 11000),
            SquadPlayer("Ajinkya chavan", "Batsman", 6000),
            SquadPlayer("Ayaz Patel", "All rounder", 24000),
            SquadPlayer("Deepak Loke", "Bowler", 6000),
            SquadPlayer("Pravin Bavkar", "Batsman", 10000),
            SquadPlayer("Mavia", "Batsman", 5000),
            SquadPlayer("Faizal Patel", "Batsman", 7000),
            SquadPlayer("Faiz Patel", "Batsman", 5000),
            SquadPlayer("Sarfaraz (ABDUL)", "Bowler", 9000),
            SquadPlayer("Ammar moriya", "All rounder", 16000)
        ),
        "kings" to listOf(
            SquadPlayer("RAHUL YADAV", "Bowler", 12000),
            SquadPlayer("Ahmed khan", "All rounder", 8000),
            SquadPlayer("Shaikh ayaan", "All rounder", 28500),
            SquadPlayer("Shaikh Faizan Mohammed Fayyaz", "Bowler", 5000),
            SquadPlayer("Unaid Qureshi", "All rounder", 15000),
            SquadPlayer("ABDUL GAFFAR SHAIKH", "Batsman", 5000),
            SquadPlayer("Mohammad Asif", "Bowler", 5000),
            SquadPlayer("Naddooo bhaa gaming", "All rounder", 5000),
            SquadPlayer("Rohit yadav", "Batsman", 5000),
            SquadPlayer("Mazhar mushtaque patel", "Batsman", 11000)
        ),
        "sultan" to listOf(
            SquadPlayer("Shoaib Baloch", "All rounder", 6000),
            SquadPlayer("Viju Nachnekar", "Batsman", 10000),
            SquadPlayer("Shanwaz shaikh", "Batsman", 5000),
            SquadPlayer("MANGESH CHAHCHA", "Bowler", 6000),
            SquadPlayer("Ketan naik", "All rounder", 11000),
            SquadPlayer("ZAID", "Batsman", 7000),
            SquadPlayer("Asif khatri", "Batsman", 5000),
            SquadPlayer("Pranit Loke", "Batsman", 15000),
            SquadPlayer("Naushad", "All rounder", 6000),
            SquadPlayer("Salim patel", "All rounder", 16000)
        ),
        "royal" to listOf(
            SquadPlayer("Imtiyaz shaikh", "All rounder", 13000),
            SquadPlayer("Farhan Farooq Darvesh", "Batsman", 5000),
            SquadPlayer("Abdullah", "Batsman", 26000),
            SquadPlayer("Qayyum patel", "All rounder", 10000),
            SquadPlayer("Imran barkart ali shaikh", "All rounder", 5000),
            SquadPlayer("Gullu", "Batsman", 5000),
            SquadPlayer("SAMEER SHAIKH", "Batsman", 11000),
            SquadPlayer("Asif pro", "All rounder", 5000),
            SquadPlayer("Ashraf kasmani", "Batsman", 5000),
            SquadPlayer("Moin Patel", "Batsman", 6000)
        ),
        "prince" to listOf(
            SquadPlayer("Shoaib Mohammed Hussain Sarvaiya", "Bowler", 10000),
            SquadPlayer("Gayasuddin SaaThi", "Batsman", 6000),
            SquadPlayer("Shadman Shahnawaz Khan", "Batsman", 5000),
            SquadPlayer("Salman Sarvaiya", "Bowler", 5000),
            SquadPlayer("Faiz Shaikh", "All rounder", 21500),
            SquadPlayer("Imran Patel", "Bowler", 5000),
            SquadPlayer("Abdul samad", "All rounder", 11000),
            SquadPlayer("BILAL Farook Darvesh", "All rounder", 21500),
            SquadPlayer("ADIL", "Batsman", 5000),
            SquadPlayer("Faizan abdul kader batki", "All rounder", 6000)
        ),
        "maharaja" to listOf(
            SquadPlayer("Hamza Patel", "All rounder", 5000),
            SquadPlayer("Piyush Shekhar Parte", "Batsman", 5000),
            SquadPlayer("Khizar", "All rounder", 5000),
            SquadPlayer("Imran shaikh", "All rounder", 5000),
            SquadPlayer("Javed khan", "All rounder", 9000),
            SquadPlayer("SHOEB", "Batsman", 5000),
            SquadPlayer("Rizwan Shaikh", "All rounder", 40500),
            SquadPlayer("PRADEEP JADHAV", "Batsman", 14000),
            SquadPlayer("Tanweer Mustakim Khan", "All rounder", 5000),
            SquadPlayer("Noaman Shaikh", "All rounder", 5000)
        )
    )

    val defaultMatches: List<FixtureMatch> = listOf(
        FixtureMatch("10:00 PM", "L", "Match 1 · Turf A", "Sahakar Road's Sultan", "Sahakar Road's Royal"),
        FixtureMatch("10:00 PM", "L", "Match 2 · Turf B", "Sahakar Road's Nawab", "Sahakar Road's Prince"),
        FixtureMatch("10:30 PM", "L", "Match 3 · Turf A", "Sahakar Road's Maharaja", "Sahakar Road's Sultan"),
        FixtureMatch("10:30 PM", "L", "Match 4 · Turf B", "Sahakar Road's Kings", "Sahakar Road's Nawab"),
        FixtureMatch("11:00 PM", "L", "Match 5 · Turf A", "Sahakar Road's Maharaja", "Sahakar Road's Prince"),
        FixtureMatch("11:00 PM", "L", "Match 6 · Turf B", "Sahakar Road's Kings", "Sahakar Road's Royal"),
        FixtureMatch("11:30 PM", "L", "Match 7 · Turf A", "Sahakar Road's Sultan", "Sahakar Road's Prince"),
        FixtureMatch("11:30 PM", "L", "Match 8 · Turf B", "Sahakar Road's Royal", "Sahakar Road's Nawab"),
        FixtureMatch("12:00 AM", "L", "Match 9 · Turf A", "Sahakar Road's Maharaja", "Sahakar Road's Nawab"),
        FixtureMatch("12:00 AM", "L", "Match 10 · Turf B", "Sahakar Road's Kings", "Sahakar Road's Sultan"),
        FixtureMatch("12:30 AM", "L", "Match 11 · Turf A", "Sahakar Road's Maharaja", "Sahakar Road's Royal"),
        FixtureMatch("12:30 AM", "L", "Match 12 · Turf B", "Sahakar Road's Kings", "Sahakar Road's Prince"),
        FixtureMatch("01:00 AM", "L", "Match 13 · Turf A", "Sahakar Road's Sultan", "Sahakar Road's Nawab"),
        FixtureMatch("01:00 AM", "L", "Match 14 · Turf B", "Sahakar Road's Royal", "Sahakar Road's Prince"),
        FixtureMatch("01:30 AM", "L", "Match 15 · Turf A", "Sahakar Road's Maharaja", "Sahakar Road's Kings"),
        FixtureMatch("02:00 AM", "PO", "Qualifier 1 · Turf A", "1st (Table)", "2nd (Table)"),
        FixtureMatch("02:30 AM", "PO", "Eliminator · Turf A", "3rd (Table)", "4th (Table)"),
        FixtureMatch("03:00 AM", "PO", "Qualifier 2 · Turf A", "Loser Q1", "Winner Eliminator"),
        FixtureMatch("03:30 AM", "PO", "GRAND FINAL 🏆 · Turf A", "Winner Q1", "Winner Q2")
    )

    const val DEMO_TTCL_MATCH_ID = "demo_ttcl_sf2"

    val demoTeams: List<TeamInfo> = listOf(
        TeamInfo("A.K Gladiator", "Ahmed", "DEMO", Color(0xFFF5B727)),
        TeamInfo("Lala Army Boom Boom", "Bobby", "DEMO", Color(0xFF38BDF8))
    )

    val demoRosters: Map<String, List<SquadPlayer>> = mapOf(
        "a.k gladiator" to listOf(
            SquadPlayer("Asif", "Bowler", 0),
            SquadPlayer("Danish", "Bowler", 0),
            SquadPlayer("Wasid", "Bowler", 0),
            SquadPlayer("Sameer", "Batsman", 0),
            SquadPlayer("Khizar", "Batsman", 0),
            SquadPlayer("Sohail", "Batsman", 0),
            SquadPlayer("Parvez", "Batsman", 0),
            SquadPlayer("Shadman", "Batsman", 0),
            SquadPlayer("Rizwan", "All rounder", 0),
            SquadPlayer("Asif Khatri", "All rounder", 0)
        ),
        "lala army boom boom" to listOf(
            SquadPlayer("Sunny", "Bowler", 0),
            SquadPlayer("Imran", "Bowler", 0),
            SquadPlayer("Abdullah", "Batsman", 0),
            SquadPlayer("Zahid te", "Batsman", 0),
            SquadPlayer("Shadab", "Batsman", 0),
            SquadPlayer("Tausif", "Batsman", 0),
            SquadPlayer("Gayasuddin", "Batsman", 0),
            SquadPlayer("Salman", "All rounder", 0),
            SquadPlayer("Javed", "All rounder", 0),
            SquadPlayer("Adnan", "All rounder", 0)
        )
    )

    val demoMatches: List<FixtureMatch> = listOf(
        FixtureMatch(
            time = "20 Dec · 1:00 AM",
            group = "DEMO",
            label = "DEMO · TTCL S5 Semi Final 2 · Turf 2 (5 Ov)",
            teamA = "A.K Gladiator",
            teamB = "Lala Army Boom Boom"
        )
    )

    fun isDemoMatchId(matchId: String): Boolean =
        matchId == DEMO_TTCL_MATCH_ID || matchId.startsWith("demo_")

    fun matchIdFor(match: FixtureMatch?, index: Int): String =
        if (match?.group.equals("DEMO", ignoreCase = true)) DEMO_TTCL_MATCH_ID else "match_$index"

    val pastChampions: List<PastChampion> = listOf(
        PastChampion("Season 1 (2023-24)", "Nawab", "Kings"),
        PastChampion("Season 2 (2024)", "Sultan", "Royal"),
        PastChampion("Season 3 (2025)", "Maharaja", "Kings")
    )

    val rules: List<String> = listOf(
        "Har match 4 over ka hoga.",
        "Ek bowler maximum 1 over karega.",
        "Har team me 11 players.",
        "Umpire ka last decision final hoga.",
        "No Side Arm (side arm bowling allowed nahi).",
        "No Ball par ball count nahi hogi (extra ball milegi).",
        "No Ball par sirf Run Out hoga, baaki koi out nahi."
    )

    val awards: List<String> = listOf(
        "First Prize",
        "Second Prize",
        "Man of the Series",
        "Best Batsman",
        "Best Bowler",
        "Best Fielder",
        "Best Impact Player",
        "Man of the Match"
    )

    val contacts: List<OrganiserContact> = listOf(
        OrganiserContact("Salman Shaikh", "+91 99670 11038", "+919967011038"),
        OrganiserContact("Tausif Shaikh", "+91 90827 86390", "+919082786390")
    )

    val organisers: List<OrganiserMember> = listOf(
        OrganiserMember("President", "Tausif Shaikh"),
        OrganiserMember("Treasurer", "Mazhar Patel"),
        OrganiserMember("Baaki organising", "Danish Khan & Salman Shaikh"),
        OrganiserMember("Editor & Website", "Shoaib Sarvaiya")
    )

    val manualPhoto: Map<String, String> = mapOf(
        // Captains (already bundled in app/src/main/assets/photos/)
        "tousif shaikh" to "1bCKNSD-nZRqocKYW44frp1JmgbSJnPe4",
        "danish khan" to "1eZnFoosLbt2SQQIKimPaIsocTKCpCGUI",
        "salman shaikh" to "10QijLVoBjOLYGG5tUbwGWmkNuoXIRFPh",
        "sachin" to "1wAnh2DAUaRjg9DcdXfx2dN6bo38B16-w",
        "sachin intenki" to "1wAnh2DAUaRjg9DcdXfx2dN6bo38B16-w",
        "nadir khan" to "1UO3vcDcWM74Wo2DN6dxV5egTZt7kJ8CB",
        "danish shaikh" to "1VmsGfWpIT2GtkmQFy-yYlcniiNVmBRyR",
        // Manual photo overrides
        "piyush shekhar parte" to "piyush",
        "sarfaraz (abdul)" to "sarfaraz",
        "salman sarvaiya" to "salman",
        "gullu" to "gullu",
        "abdullah" to "abdullah",
        "mohammad asif" to "mohammad-asif",
        "mavia" to "mavia",
        "mangesh chahcha" to "mangesh",
        "shoeb" to "shoeb",
        "zaid" to "zaid",
        "adil" to "adil"
    )

    val jerseyFix: Map<String, String> = mapOf(
        "shoeb" to "10"
    )

    val auctionList: LinkedHashMap<String, List<String>> = linkedMapOf(
        "A" to listOf("Rizwan Shaikh", "Abdul samad", "Mohammad Asif", "Asif khatri", "Faizal Patel", "SAMEER SHAIKH"),
        "B" to listOf("RAHUL YADAV", "Shoaib Mohammed Hussain Sarvaiya", "Hameed Shaikh", "Shoaib Baloch", "Hamza Patel", "Imtiyaz shaikh"),
        "C" to listOf("Abdullah", "Shanwaz shaikh", "Shaikh ayaan", "Shadman Shahnawaz Khan", "Khizar", "Ayaz Patel"),
        "D" to listOf("Asif pro", "PRADEEP JADHAV", "Pranit Loke", "Faiz Patel", "Naddooo bhaa gaming", "BILAL Farook Darvesh"),
        "E" to listOf("Unaid Qureshi", "Ketan naik", "Faiz Shaikh", "Pravin Bavkar", "Javed khan", "Imran barkart ali shaikh"),
        "F" to listOf("Ahmed khan", "Ajinkya chavan", "Gayasuddin SaaThi", "Viju Nachnekar", "Farhan Farooq Darvesh", "Piyush Shekhar Parte"),
        "G" to listOf("Deepak Loke", "Qayyum patel", "MANGESH CHAHCHA", "Imran shaikh", "Shaikh Faizan Mohammed Fayyaz", "Salman Sarvaiya"),
        "H" to listOf("Mazhar mushtaque patel", "Moin Patel", "Salim patel", "Ammar moriya", "Noaman Shaikh", "Faizan abdul kader batki"),
        "I" to listOf("ADIL", "Sarfaraz (ABDUL)", "Ashraf kasmani", "Rohit yadav", "Tanweer Mustakim Khan", "Naushad"),
        "J" to listOf("ABDUL GAFFAR SHAIKH", "Gullu", "Imran Patel", "Mavia", "SHOEB", "ZAID")
    )

    private val fallbackRolesByName: Map<String, String> by lazy {
        rosters.values.flatten().associate { it.name.trim().lowercase() to it.role }
    }

    fun applyAuctionList(sheetPlayers: List<AuctionPlayer>): List<AuctionPlayer> {
        val byKey = sheetPlayers.associateBy { it.key }
        val out = mutableListOf<AuctionPlayer>()
        for ((slot, names) in auctionList) {
            for (rawName in names) {
                val trimmed = rawName.trim()
                val key = trimmed.lowercase()
                val fromSheet = byKey[key]
                if (fromSheet != null) {
                    val fixedJnum = jerseyFix[key] ?: fromSheet.jerseyNumber
                    val fixedPhoto = manualPhoto[key] ?: fromSheet.photo
                    out.add(
                        fromSheet.copy(
                            slot = slot,
                            jerseyNumber = fixedJnum,
                            photo = fixedPhoto
                        )
                    )
                } else {
                    out.add(
                        AuctionPlayer(
                            key = key,
                            name = trimmed,
                            category = fallbackRolesByName[key] ?: "",
                            jerseyName = "",
                            jerseyNumber = jerseyFix[key] ?: "",
                            photo = manualPhoto[key] ?: "",
                            previousTeam = "",
                            slot = slot
                        )
                    )
                }
            }
        }
        return out
    }
}
