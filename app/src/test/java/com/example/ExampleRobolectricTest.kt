package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.NhlRepository
import com.example.data.PreferencesManager
import com.example.model.ExcitementResult
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `parseSpoilerVaultJson parses scores, period fallback, three stars, and scoring summary`() {
        val payload = """
            {
              "awayTeam": { "abbrev": "OTT", "score": 4, "sog": 31 },
              "homeTeam": { "abbrev": "SEA", "score": 3, "sog": 28 },
              "gameOutcome": { "lastPeriodType": "OT" },
              "summary": {
                "scoring": [
                  {
                    "periodDescriptor": { "number": 1, "periodType": "REG" },
                    "goals": [
                      {
                        "timeInPeriod": "07:15",
                        "teamAbbrev": { "default": "OTT" },
                        "name": { "default": "Tim Stutzle" },
                        "strength": "pp",
                        "assists": [
                          { "name": { "default": "Brady Tkachuk" } },
                          { "name": { "default": "Jake Sanderson" } }
                        ]
                      }
                    ]
                  },
                  {
                    "periodDescriptor": { "number": 4, "periodType": "OT" },
                    "goals": [
                      {
                        "timeInPeriod": "02:44",
                        "teamAbbrev": { "default": "OTT" },
                        "name": { "default": "Claude Giroux" },
                        "strength": "ev",
                        "assists": []
                      }
                    ]
                  }
                ],
                "threeStars": [
                  {
                    "star": 1,
                    "name": { "default": "Tim Stutzle" },
                    "teamAbbrev": "OTT",
                    "position": "C",
                    "goals": 2,
                    "assists": 1
                  },
                  {
                    "star": 2,
                    "name": { "default": "Linus Ullmark" },
                    "teamAbbrev": "OTT",
                    "position": "G",
                    "saves": 34,
                    "savePctg": 0.919
                  }
                ]
              }
            }
        """.trimIndent()

        val vault = NhlRepository.parseSpoilerVaultJson(2026020555L, JSONObject(payload))

        assertEquals("OTT", vault.awayAbbrev)
        assertEquals("SEA", vault.homeAbbrev)
        assertEquals(4, vault.awayScore)
        assertEquals(3, vault.homeScore)
        assertEquals(31, vault.awaySog)
        assertEquals(28, vault.homeSog)
        assertEquals("FINAL (OT)", vault.finalBadge)

        // Derived from summary.scoring when linescore.byPeriod is omitted
        assertEquals(2, vault.periodScores.size)
        assertEquals("1st", vault.periodScores[0].label)
        assertEquals(1, vault.periodScores[0].awayGoals)
        assertEquals(0, vault.periodScores[0].homeGoals)
        assertEquals("OT", vault.periodScores[1].label)
        assertEquals(1, vault.periodScores[1].awayGoals)

        // Three Stars (skater + goalie)
        assertEquals(2, vault.threeStars.size)
        assertEquals("2G, 1A", vault.threeStars[0].statLine)
        assertEquals("34 SV, .919 SV%", vault.threeStars[1].statLine)

        // Scoring summary
        assertEquals("1st Period", vault.scoringByPeriod[0].periodTitle)
        assertEquals("PPG", vault.scoringByPeriod[0].goals[0].situationTag)
        assertEquals("Brady Tkachuk, Jake Sanderson", vault.scoringByPeriod[0].goals[0].assistsText)

        assertEquals("Overtime", vault.scoringByPeriod[1].periodTitle)
        assertEquals("Unassisted", vault.scoringByPeriod[1].goals[0].assistsText)
        assertNull(vault.scoringByPeriod[1].goals[0].situationTag)
    }

    @Test
    fun `parseSpoilerVaultJson handles missing optional fields defensively`() {
        val vault = NhlRepository.parseSpoilerVaultJson(999L, JSONObject("{}"))

        assertEquals("FINAL", vault.finalBadge)
        assertEquals(3, vault.periodScores.size)
        assertTrue(vault.threeStars.isEmpty())
        assertTrue(vault.scoringByPeriod.isEmpty())
    }

    @Test
    fun `preferences manager caches and clears spoiler vault alongside excitement scores`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesManager(context)
        prefs.clearScoreCache()

        assertEquals(0, prefs.getCachedScoreCount())
        assertEquals(0, prefs.getCachedVaultCount())
        assertNull(prefs.getCachedVaultJson(2026020555L))

        prefs.saveCachedExcitementScore(2026020555L, ExcitementResult.fromScore(8.7))
        prefs.saveCachedVaultJson(2026020555L, """{"gameState":"OFF"}""")

        assertEquals(1, prefs.getCachedScoreCount())
        assertEquals(1, prefs.getCachedVaultCount())
        assertEquals("""{"gameState":"OFF"}""", prefs.getCachedVaultJson(2026020555L))

        prefs.clearScoreCache()
        assertEquals(0, prefs.getCachedScoreCount())
        assertEquals(0, prefs.getCachedVaultCount())
        assertNull(prefs.getCachedVaultJson(2026020555L))
    }

    @Test
    fun `detectSpecialEventLabel recognizes Global Series, outdoor classics, neutral sites, and ignores regular games`() {
        val globalSeriesByTz = JSONObject("""{"venueTimezone": "Europe/Berlin", "neutralSite": true}""")
        assertEquals(
            "Global Series",
            com.example.data.ExcitementCalculator.detectSpecialEventLabel(globalSeriesByTz)
        )

        val winterClassic = JSONObject(
            """{"specialEvent": {"name": {"default": "2026 NHL Winter Classic"}}, "venueTimezone": "America/Chicago"}"""
        )
        assertEquals(
            "Winter Classic",
            com.example.data.ExcitementCalculator.detectSpecialEventLabel(winterClassic)
        )

        val neutralShowcase = JSONObject("""{"neutralSite": true, "venueTimezone": "America/New_York"}""")
        assertEquals(
            "Special Event",
            com.example.data.ExcitementCalculator.detectSpecialEventLabel(neutralShowcase)
        )

        val regularGame = JSONObject("""{"neutralSite": false, "venueTimezone": "America/Toronto"}""")
        assertNull(com.example.data.ExcitementCalculator.detectSpecialEventLabel(regularGame))
    }

    @Test
    fun `calculateFromJson adds plus 1_50 bonus for European Global Series play-by-play`() {
        val pbpJson = JSONObject(
            """
            {
              "venueTimezone": "Europe/Berlin",
              "neutralSite": true,
              "plays": [
                {
                  "sortOrder": 1,
                  "typeDescKey": "goal",
                  "periodDescriptor": { "periodType": "REG" },
                  "details": { "homeScore": 6, "awayScore": 1 }
                }
              ]
            }
            """.trimIndent()
        )
        // Base score for non-shutout 5-goal blowout with 0 shots/hits/penalties: 1.0 + (0.2 * 0.9) = 1.18
        // Plus 1.50 special event bonus = 2.68 -> rounds to 2.7
        val result = com.example.data.ExcitementCalculator.calculateFromJson(pbpJson)
        assertEquals(2.7, result!!.score, 0.001)
    }

    @Test
    fun `calculateFromJson detects hat tricks, 4-point nights, shutouts, goalie clinics, dual feats, and enforces home-away symmetry`() {
        // 1) Hat trick in a 5-1 game -> skater milestone only (+0.85)
        val hatTrickJson = JSONObject(
            """
            {
              "plays": [
                { "sortOrder": 1, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 1, "awayScore": 0, "scoringPlayerId": 8482116 } },
                { "sortOrder": 2, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 2, "awayScore": 0, "scoringPlayerId": 8482116 } },
                { "sortOrder": 3, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 2, "awayScore": 1, "scoringPlayerId": 8477492 } },
                { "sortOrder": 4, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 3, "awayScore": 1, "scoringPlayerId": 8482116 } }
              ]
            }
            """.trimIndent()
        )
        val hatTrickResult = com.example.data.ExcitementCalculator.calculateFromJson(hatTrickJson)!!
        assertTrue(hatTrickResult.breakdown!!.hasSkaterMilestone)
        assertTrue(!hatTrickResult.breakdown.hasGoalieShowcase)
        assertEquals(0.85, hatTrickResult.breakdown.standoutBonus, 0.001)

        // 2) 4-point night (1G + 3A) without a hat trick -> skater milestone (+0.85)
        val fourPointJson = JSONObject(
            """
            {
              "plays": [
                { "sortOrder": 1, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 1, "awayScore": 0, "scoringPlayerId": 1001, "assist1PlayerId": 2002 } },
                { "sortOrder": 2, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 2, "awayScore": 0, "scoringPlayerId": 1002, "assist1PlayerId": 1001 } },
                { "sortOrder": 3, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 3, "awayScore": 1, "scoringPlayerId": 1003, "assist2PlayerId": 1001 } },
                { "sortOrder": 4, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 4, "awayScore": 1, "scoringPlayerId": 1004, "assist1PlayerId": 1001 } }
              ]
            }
            """.trimIndent()
        )
        val fourPointResult = com.example.data.ExcitementCalculator.calculateFromJson(fourPointJson)!!
        assertTrue(fourPointResult.breakdown!!.hasSkaterMilestone)
        assertTrue(!fourPointResult.breakdown.hasGoalieShowcase)
        assertEquals(0.85, fourPointResult.breakdown.standoutBonus, 0.001)

        // 3) 35-save, 2 GA goalie clinic (no shutout) -> goalie showcase (+0.85)
        val clinicPlays = org.json.JSONArray()
        for (i in 1..35) {
            clinicPlays.put(
                JSONObject(
                    """{ "sortOrder": $i, "typeDescKey": "shot-on-goal", "periodDescriptor": { "periodType": "REG" }, "details": { "goalieInNetId": 9001 } }"""
                )
            )
        }
        clinicPlays.put(
            JSONObject("""{ "sortOrder": 40, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 1, "awayScore": 0, "scoringPlayerId": 3001, "goalieInNetId": 9002 } }""")
        )
        clinicPlays.put(
            JSONObject("""{ "sortOrder": 41, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 1, "awayScore": 1, "scoringPlayerId": 3002, "goalieInNetId": 9001 } }""")
        )
        clinicPlays.put(
            JSONObject("""{ "sortOrder": 42, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 2, "awayScore": 2, "scoringPlayerId": 3003, "goalieInNetId": 9001 } }""")
        )
        clinicPlays.put(
            JSONObject("""{ "sortOrder": 43, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 3, "awayScore": 2, "scoringPlayerId": 3004, "goalieInNetId": 9002 } }""")
        )
        val clinicResult = com.example.data.ExcitementCalculator.calculateFromJson(
            JSONObject().put("plays", clinicPlays)
        )!!
        assertTrue(!clinicResult.breakdown!!.hasSkaterMilestone)
        assertTrue(clinicResult.breakdown.hasGoalieShowcase)
        assertEquals(0.85, clinicResult.breakdown.standoutBonus, 0.001)

        // 4) Dual feat (hat trick + shutout) & strict symmetry when home/away scores are swapped
        val homeShutoutHatTrick = JSONObject(
            """
            {
              "plays": [
                { "sortOrder": 1, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 1, "awayScore": 0, "scoringPlayerId": 7001 } },
                { "sortOrder": 2, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 2, "awayScore": 0, "scoringPlayerId": 7001 } },
                { "sortOrder": 3, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 3, "awayScore": 0, "scoringPlayerId": 7001 } },
                { "sortOrder": 4, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 4, "awayScore": 0, "scoringPlayerId": 7002 } }
              ]
            }
            """.trimIndent()
        )
        val awayShutoutHatTrick = JSONObject(
            """
            {
              "plays": [
                { "sortOrder": 1, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 0, "awayScore": 1, "scoringPlayerId": 7001 } },
                { "sortOrder": 2, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 0, "awayScore": 2, "scoringPlayerId": 7001 } },
                { "sortOrder": 3, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 0, "awayScore": 3, "scoringPlayerId": 7001 } },
                { "sortOrder": 4, "typeDescKey": "goal", "periodDescriptor": { "periodType": "REG" }, "details": { "homeScore": 0, "awayScore": 4, "scoringPlayerId": 7002 } }
              ]
            }
            """.trimIndent()
        )
        val homeDual = com.example.data.ExcitementCalculator.calculateFromJson(homeShutoutHatTrick)!!
        val awayDual = com.example.data.ExcitementCalculator.calculateFromJson(awayShutoutHatTrick)!!

        assertTrue(homeDual.breakdown!!.hasSkaterMilestone)
        assertTrue(homeDual.breakdown.hasGoalieShowcase)
        assertEquals(1.25, homeDual.breakdown.standoutBonus, 0.001)
        assertEquals(homeDual, awayDual)
    }

    @Test
    fun `preferences manager persists standout breakdown fields across score_v6 cache round-trip`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesManager(context)
        prefs.clearScoreCache()

        val original = com.example.data.ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 58,
            hits = 36,
            penalties = 6,
            hasSkaterMilestone = true,
            hasGoalieShowcase = true
        )
        prefs.saveCachedExcitementScore(2026020888L, original)

        val restored = prefs.getCachedExcitementScore(2026020888L)!!
        assertEquals(original.score, restored.score, 0.001)
        assertEquals(1.25, restored.breakdown!!.standoutBonus, 0.001)
        assertTrue(restored.breakdown.hasSkaterMilestone)
        assertTrue(restored.breakdown.hasGoalieShowcase)
    }

    @Test
    fun `legacy v1 cached excitement scores are migrated cleanly without clearing spoiler vaults`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawScorePrefs = context.getSharedPreferences("puckshift_score_cache", Context.MODE_PRIVATE)
        val rawVaultPrefs = context.getSharedPreferences("puckshift_vault_cache", Context.MODE_PRIVATE)

        rawScorePrefs.edit().clear().putFloat("score_2026020100", 3.2f).commit()
        rawVaultPrefs.edit().clear().putString("vault_2026020100", """{"gameState":"OFF"}""").commit()

        val prefs = PreferencesManager(context)

        // Legacy v1 score entry removed so Global Series / special games recalculate cleanly
        assertEquals(0, prefs.getCachedScoreCount())
        assertNull(prefs.getCachedExcitementScore(2026020100L))
        // Cached Spoiler Vault remains intact
        assertEquals(1, prefs.getCachedVaultCount())
        assertEquals("""{"gameState":"OFF"}""", prefs.getCachedVaultJson(2026020100L))
    }
}
