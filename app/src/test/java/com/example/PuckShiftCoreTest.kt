package com.example

import com.example.data.ExcitementCalculator
import com.example.model.ExcitementTier
import com.example.model.GameStatus
import com.example.model.GameUiModel
import com.example.model.NhlTeams
import com.example.model.TeamInfo
import com.example.model.UK_ZONE_ID
import com.example.util.ExternalIntents
import com.example.util.RefreshPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class PuckShiftCoreTest {

    @Test
    fun `nhl teams catalog has 32 unique teams including Utah Mammoth and Ottawa Senators`() {
        assertEquals(32, NhlTeams.all.size)
        assertEquals(32, NhlTeams.all.map { it.abbrev }.toSet().size)
        assertEquals("Utah Mammoth", NhlTeams.findByAbbrev("UTA").fullName)
        assertEquals("Ottawa Senators", NhlTeams.findByAbbrev("OTT").fullName)
    }

    @Test
    fun `excitement calculator scores tight back-and-forth games much higher than blowouts`() {
        val thriller = ExcitementCalculator.computeScore(
            finalGoalDifferential = 1,
            leadChanges = 2,
            tieEvents = 3,
            shotsOnGoal = 72,
            hits = 54,
            penalties = 9
        )
        val blowout = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 48,
            hits = 28,
            penalties = 4
        )

        assertEquals(ExcitementTier.MUST_WATCH, thriller.tier)
        assertTrue(thriller.score >= 8.5)
        assertEquals(ExcitementTier.SKIPPABLE, blowout.tier)
        assertTrue(blowout.score < 4.5)
    }

    @Test
    fun `excitement calculator does not leak OT or SO via closeness band`() {
        val oneGoalReg = ExcitementCalculator.computeScore(
            finalGoalDifferential = 1,
            leadChanges = 1,
            tieEvents = 2,
            shotsOnGoal = 62,
            hits = 40,
            penalties = 7
        )
        val tiedBeforeShootout = ExcitementCalculator.computeScore(
            finalGoalDifferential = 0,
            leadChanges = 1,
            tieEvents = 2,
            shotsOnGoal = 62,
            hits = 40,
            penalties = 7
        )
        assertEquals(oneGoalReg.score, tiedBeforeShootout.score, 0.001)
    }

    @Test
    fun `dazn and youtube URLs encode team names and date safely`() {
        val start = Instant.parse("2026-12-23T00:00:00Z")
        val game = GameUiModel(
            id = 2026020555L,
            gameType = 2,
            status = GameStatus.REPLAY_READY,
            startTimeUtc = start,
            nhlGameDate = LocalDate.of(2026, 12, 22),
            ukDate = start.atZone(UK_ZONE_ID).toLocalDate(),
            ukTime = start.atZone(UK_ZONE_ID).toLocalTime(),
            awayTeam = TeamInfo("OTT", "Ottawa", "Senators"),
            homeTeam = TeamInfo("TOR", "Toronto", "Maple Leafs"),
            isMatinee = false
        )

        val daznQuery = ExternalIntents.buildDaznSearchQuery(game)
        val yt = ExternalIntents.buildYoutubeCondensedUrl(game)

        assertEquals("Senators Maple Leafs", daznQuery)
        assertTrue(ExternalIntents.DAZN_NHL_COMPETITION_URL.contains("Competition:1pgs17mufaau7ayep4xtbas9x"))

        assertTrue(yt.startsWith("https://www.youtube.com/results?search_query="))
        assertTrue(yt.contains("NHL+Condensed+Game"))
        assertTrue(yt.contains("Dec+22+2026"))
    }

    @Test
    fun `next day watch time lands on UK evening following late night puck drop`() {
        // NHL game Dec 22 7pm ET = Dec 23 00:00 GMT -> UK next-day replay is Dec 23 at 19:00 GMT
        val start = Instant.parse("2026-12-23T00:00:00Z")
        val game = GameUiModel(
            id = 2026020556L,
            gameType = 2,
            status = GameStatus.UPCOMING,
            startTimeUtc = start,
            nhlGameDate = LocalDate.of(2026, 12, 22),
            ukDate = LocalDate.of(2026, 12, 23),
            ukTime = LocalTime.of(0, 0),
            awayTeam = TeamInfo("OTT", "Ottawa", "Senators"),
            homeTeam = TeamInfo("BOS", "Boston", "Bruins"),
            isMatinee = false
        )

        val watchStart = ExternalIntents.computeNextDayWatchStart(game, 19, 0)
        assertEquals(LocalDate.of(2026, 12, 23), watchStart.toLocalDate())
        assertEquals(LocalTime.of(19, 0), watchStart.toLocalTime())
        assertEquals(UK_ZONE_ID, watchStart.zone)
    }

    @Test
    fun `rolling schedule covers next 14 days spanning December into January with zero gaps`() {
        val todayUk = LocalDate.of(2026, 12, 23)
        val dec31Game = GameUiModel(
            id = 2026020601L,
            gameType = 2,
            status = GameStatus.UPCOMING,
            startTimeUtc = Instant.parse("2026-12-31T19:00:00Z"),
            nhlGameDate = LocalDate.of(2026, 12, 31),
            ukDate = LocalDate.of(2026, 12, 31),
            ukTime = LocalTime.of(19, 0),
            awayTeam = TeamInfo("PIT", "Pittsburgh", "Penguins"),
            homeTeam = TeamInfo("OTT", "Ottawa", "Senators"),
            isMatinee = true
        )
        // Jan 2 evening NHL game (7pm ET) starts Jan 3 00:00 GMT in UK — 11 days ahead of Dec 23!
        val jan3Game = GameUiModel(
            id = 2026020625L,
            gameType = 2,
            status = GameStatus.UPCOMING,
            startTimeUtc = Instant.parse("2027-01-03T00:00:00Z"),
            nhlGameDate = LocalDate.of(2027, 1, 2),
            ukDate = LocalDate.of(2027, 1, 3),
            ukTime = LocalTime.of(0, 0),
            awayTeam = TeamInfo("OTT", "Ottawa", "Senators"),
            homeTeam = TeamInfo("WSH", "Washington", "Capitals"),
            isMatinee = false
        )

        // Simulate irregular NHL API pages: holiday jump + month-end truncation at Dec 31
        val collected = com.example.data.NhlRepository.collectRolling14DaySchedule(todayUk) { queryDate ->
            when {
                queryDate.isBefore(LocalDate.of(2026, 12, 24)) -> com.example.data.NhlRepository.SchedulePage(
                    games = emptyList(),
                    coveredDates = (0L..6L).map { queryDate.plusDays(it) }.toSet(),
                    nextStartDate = queryDate.plusDays(7)
                )

                queryDate.isBefore(LocalDate.of(2027, 1, 1)) -> com.example.data.NhlRepository.SchedulePage(
                    games = listOf(dec31Game),
                    coveredDates = setOf(
                        LocalDate.of(2026, 12, 27),
                        LocalDate.of(2026, 12, 28),
                        LocalDate.of(2026, 12, 29),
                        LocalDate.of(2026, 12, 30),
                        LocalDate.of(2026, 12, 31)
                    ),
                    nextStartDate = LocalDate.of(2027, 1, 1)
                )

                else -> com.example.data.NhlRepository.SchedulePage(
                    games = listOf(jan3Game),
                    coveredDates = (0L..6L).map { queryDate.plusDays(it) }.toSet(),
                    nextStartDate = queryDate.plusDays(7)
                )
            }
        }

        val ids = collected.map { it.id }.toSet()
        assertTrue("Expected Dec 31 Ottawa game (8 days ahead) to be included", ids.contains(dec31Game.id))
        assertTrue("Expected Jan 3 UK Ottawa game (11 days ahead) to be included", ids.contains(jan3Game.id))
    }

    @Test
    fun `dashboard matinees filter combines with both All Games and My Team Only`() {
        val ottMatinee = GameUiModel(
            id = 1L,
            gameType = 2,
            status = GameStatus.UPCOMING,
            startTimeUtc = Instant.parse("2026-12-31T19:00:00Z"),
            nhlGameDate = LocalDate.of(2026, 12, 31),
            ukDate = LocalDate.of(2026, 12, 31),
            ukTime = LocalTime.of(19, 0),
            awayTeam = TeamInfo("PIT", "Pittsburgh", "Penguins"),
            homeTeam = TeamInfo("OTT", "Ottawa", "Senators"),
            isMatinee = true
        )
        val ottLateNight = GameUiModel(
            id = 2L,
            gameType = 2,
            status = GameStatus.UPCOMING,
            startTimeUtc = Instant.parse("2026-12-30T00:00:00Z"),
            nhlGameDate = LocalDate.of(2026, 12, 29),
            ukDate = LocalDate.of(2026, 12, 30),
            ukTime = LocalTime.of(0, 0),
            awayTeam = TeamInfo("DAL", "Dallas", "Stars"),
            homeTeam = TeamInfo("OTT", "Ottawa", "Senators"),
            isMatinee = false
        )
        val otherTeamMatinee = GameUiModel(
            id = 3L,
            gameType = 2,
            status = GameStatus.UPCOMING,
            startTimeUtc = Instant.parse("2026-12-28T18:00:00Z"),
            nhlGameDate = LocalDate.of(2026, 12, 28),
            ukDate = LocalDate.of(2026, 12, 28),
            ukTime = LocalTime.of(18, 0),
            awayTeam = TeamInfo("NYR", "New York", "Rangers"),
            homeTeam = TeamInfo("BOS", "Boston", "Bruins"),
            isMatinee = true
        )
        val otherTeamLate = GameUiModel(
            id = 4L,
            gameType = 2,
            status = GameStatus.UPCOMING,
            startTimeUtc = Instant.parse("2026-12-29T01:00:00Z"),
            nhlGameDate = LocalDate.of(2026, 12, 28),
            ukDate = LocalDate.of(2026, 12, 29),
            ukTime = LocalTime.of(1, 0),
            awayTeam = TeamInfo("TOR", "Toronto", "Maple Leafs"),
            homeTeam = TeamInfo("MTL", "Montreal", "Canadiens"),
            isMatinee = false
        )

        val baseState = com.example.viewmodel.PuckShiftUiState(
            dashboardWindow = com.example.model.DashboardWindow.NEXT_7_DAYS,
            rollingGames = listOf(ottMatinee, ottLateNight, otherTeamMatinee, otherTeamLate)
        )

        val allMatinees = baseState.copy(
            dashboardTeamFilter = com.example.model.DashboardTeamFilter.ALL_GAMES,
            dashboardMatineesOnly = true
        ).dashboardGroups.flatMap { it.games }.map { it.id }.toSet()
        assertEquals(setOf(1L, 3L), allMatinees)

        val myTeamMatinees = baseState.copy(
            dashboardTeamFilter = com.example.model.DashboardTeamFilter.MY_TEAM_ONLY,
            dashboardMatineesOnly = true
        ).dashboardGroups.flatMap { it.games }.map { it.id }.toSet()
        assertEquals(setOf(1L), myTeamMatinees)

        val myTeamAll = baseState.copy(
            dashboardTeamFilter = com.example.model.DashboardTeamFilter.MY_TEAM_ONLY,
            dashboardMatineesOnly = false
        ).dashboardGroups.flatMap { it.games }.map { it.id }.toSet()
        assertEquals(setOf(1L, 2L), myTeamAll)
    }

    @Test
    fun `spoiler vault post-game URLs encode teams and NHL date safely`() {
        val start = Instant.parse("2026-12-23T00:00:00Z")
        val game = GameUiModel(
            id = 2026020555L,
            gameType = 2,
            status = GameStatus.REPLAY_READY,
            startTimeUtc = start,
            nhlGameDate = LocalDate.of(2026, 12, 22),
            ukDate = LocalDate.of(2026, 12, 23),
            ukTime = LocalTime.of(0, 0),
            awayTeam = TeamInfo("OTT", "Ottawa", "Senators"),
            homeTeam = TeamInfo("SEA", "Seattle", "Kraken"),
            isMatinee = false
        )

        val pressersUrl = ExternalIntents.buildYoutubePressersUrl(game)
        val redditUrl = ExternalIntents.buildRedditPostGameUrl(game)

        assertTrue(pressersUrl.startsWith("https://www.youtube.com/results?search_query="))
        assertTrue(pressersUrl.contains("Senators+Kraken+post+game+interview+Dec+22+2026"))
        assertTrue(redditUrl.startsWith("https://www.reddit.com/search/?q="))
        assertTrue(redditUrl.contains("Post+Game+Thread+Senators+Kraken+Dec+22+2026"))
        assertTrue(redditUrl.endsWith("&sort=new"))
    }

    @Test
    fun `special event applies plus 1_50 bonus with no floor and 10_0 cap`() {
        // Blowout game gets a pure +1.50 boost (no floor)
        val blowoutRegular = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 48,
            hits = 28,
            penalties = 4,
            isSpecialEvent = false
        )
        val blowoutSpecial = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 48,
            hits = 28,
            penalties = 4,
            isSpecialEvent = true
        )
        assertEquals(ExcitementTier.SKIPPABLE, blowoutRegular.tier)
        assertEquals(blowoutRegular.score + 1.50, blowoutSpecial.score, 0.11)
        assertTrue(blowoutSpecial.score < 4.5)

        // Mid-tier game gets +1.50 boost
        val midRegular = ExcitementCalculator.computeScore(
            finalGoalDifferential = 2,
            leadChanges = 1,
            tieEvents = 2,
            shotsOnGoal = 62,
            hits = 42,
            penalties = 7,
            isSpecialEvent = false
        )
        val midSpecial = ExcitementCalculator.computeScore(
            finalGoalDifferential = 2,
            leadChanges = 1,
            tieEvents = 2,
            shotsOnGoal = 62,
            hits = 42,
            penalties = 7,
            isSpecialEvent = true
        )
        assertEquals(midRegular.score + 1.50, midSpecial.score, 0.11)

        // Thriller special event clamps cleanly at 10.0
        val thrillerSpecial = ExcitementCalculator.computeScore(
            finalGoalDifferential = 1,
            leadChanges = 3,
            tieEvents = 4,
            shotsOnGoal = 80,
            hits = 65,
            penalties = 14,
            isSpecialEvent = true
        )
        assertEquals(10.0, thrillerSpecial.score, 0.001)
    }

    @Test
    fun `excitement breakdown and one-sentence expectation summary stay spoiler-free and tailored`() {
        val thriller = ExcitementCalculator.computeScore(
            finalGoalDifferential = 1,
            leadChanges = 2,
            tieEvents = 3,
            shotsOnGoal = 74,
            hits = 56,
            penalties = 11
        )
        val breakdown = thriller.breakdown!!
        assertEquals(4.0, breakdown.closeness, 0.001)
        assertEquals(3.5, breakdown.drama, 0.001)
        assertTrue(breakdown.pace >= 2.0)
        assertEquals(0.0, breakdown.specialEventBonus, 0.001)

        val paceTags = ExcitementCalculator.paceHighlights(breakdown)
        assertTrue(paceTags.contains("High Shot Volume"))
        assertTrue(paceTags.contains("Heavy Hitting"))
        assertTrue(paceTags.contains("Special Teams Battle"))

        val globalSeries = ExcitementCalculator.computeScore(
            finalGoalDifferential = 3,
            leadChanges = 0,
            tieEvents = 1,
            shotsOnGoal = 54,
            hits = 32,
            penalties = 5,
            isSpecialEvent = true
        )
        assertEquals(1.50, globalSeries.breakdown!!.specialEventBonus, 0.001)

        val blowout = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 44,
            hits = 24,
            penalties = 3
        )

        val thrillerSummary = ExcitementCalculator.buildExpectationSummary(thriller)
        val globalSummary = ExcitementCalculator.buildExpectationSummary(globalSeries, "Global Series")
        val blowoutSummary = ExcitementCalculator.buildExpectationSummary(blowout)

        assertTrue(thrillerSummary.isNotBlank() && thrillerSummary.endsWith("."))
        assertTrue(globalSummary.contains("Global Series"))
        assertTrue(blowoutSummary.contains("highlight", ignoreCase = true))

        // Verify strictly spoiler-free: no OT/SO or winner/goal tells
        listOf(thrillerSummary, globalSummary, blowoutSummary).forEach { summary ->
            val lower = summary.lowercase()
            assertTrue("Summary must not leak overtime: $summary", !lower.contains("overtime"))
            assertTrue("Summary must not leak shootout: $summary", !lower.contains("shootout"))
            assertTrue("Summary must not leak goal counts: $summary", !lower.contains("goals"))
        }
    }

    @Test
    fun `all 32 NHL team badge palettes meet WCAG AA text contrast and support fallback`() {
        fun channelLinear(c: Int): Double {
            val s = c / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }

        fun luminance(argb: Long): Double {
            val r = ((argb shr 16) and 0xFF).toInt()
            val g = ((argb shr 8) and 0xFF).toInt()
            val b = (argb and 0xFF).toInt()
            return 0.2126 * channelLinear(r) + 0.7152 * channelLinear(g) + 0.0722 * channelLinear(b)
        }

        fun contrastRatio(bg: Long, fg: Long): Double {
            val l1 = luminance(bg)
            val l2 = luminance(fg)
            val lighter = maxOf(l1, l2)
            val darker = minOf(l1, l2)
            return (lighter + 0.05) / (darker + 0.05)
        }

        NhlTeams.all.forEach { team ->
            val palette = NhlTeams.paletteFor(team.abbrev)
            assertEquals(team.primaryHex, palette.primaryHex)
            assertEquals(team.secondaryHex, palette.secondaryHex)
            assertEquals(team.textHex, palette.textHex)
            val ratio = contrastRatio(palette.primaryHex, palette.textHex)
            assertTrue(
                "Expected >= 4.5 contrast for ${team.abbrev}, got $ratio",
                ratio >= 4.5
            )
        }

        val fallback = NhlTeams.paletteFor("ZZZ")
        assertTrue(contrastRatio(fallback.primaryHex, fallback.textHex) >= 4.5)
    }

    @Test
    fun `refresh policy triggers after 06_00 UK cutoff in both GMT and BST without redundant daytime refreshes`() {
        // Winter (GMT = UTC+0): last sync Dec 26 at 22:00 GMT, reopen Dec 27 at 07:30 GMT -> refresh
        val lastNightGmt = Instant.parse("2026-12-26T22:00:00Z")
        val nextMorningGmt = Instant.parse("2026-12-27T07:30:00Z")
        assertTrue(
            RefreshPolicy.shouldRefreshSchedule(
                now = nextMorningGmt,
                lastSuccessUtc = lastNightGmt,
                lastAttemptUtc = lastNightGmt,
                trackedGames = emptyList()
            )
        )

        // Same day at 14:00 GMT after 07:30 GMT refresh -> do NOT refresh needlessly
        val afternoonGmt = Instant.parse("2026-12-27T14:00:00Z")
        assertFalse(
            RefreshPolicy.shouldRefreshSchedule(
                now = afternoonGmt,
                lastSuccessUtc = nextMorningGmt,
                lastAttemptUtc = nextMorningGmt,
                trackedGames = emptyList()
            )
        )

        // Pre-06:00 UK check (04:30 GMT): latest cutoff is yesterday 06:00 GMT, so 22:00 GMT sync is still fresh
        val earlyMorningGmt = Instant.parse("2026-12-27T04:30:00Z")
        assertFalse(
            RefreshPolicy.shouldRefreshSchedule(
                now = earlyMorningGmt,
                lastSuccessUtc = lastNightGmt,
                lastAttemptUtc = lastNightGmt,
                trackedGames = emptyList()
            )
        )

        // Summer (BST = UTC+1): 06:00 BST is 05:00 UTC
        val beforeSixBst = Instant.parse("2026-06-10T04:55:00Z") // 05:55 BST
        val afterSixBst = Instant.parse("2026-06-10T05:05:00Z")  // 06:05 BST
        assertTrue(
            RefreshPolicy.shouldRefreshSchedule(
                now = afterSixBst,
                lastSuccessUtc = beforeSixBst,
                lastAttemptUtc = beforeSixBst,
                trackedGames = emptyList()
            )
        )
    }

    @Test
    fun `refresh policy catches finished UK daytime matinees with 15-minute cooldown`() {
        val morningSync = Instant.parse("2026-12-27T08:00:00Z")
        val matineeStart = Instant.parse("2026-12-27T18:00:00Z")
        val upcomingMatinee = GameUiModel(
            id = 2026020999L,
            gameType = 2,
            status = GameStatus.UPCOMING,
            startTimeUtc = matineeStart,
            nhlGameDate = LocalDate.of(2026, 12, 27),
            ukDate = LocalDate.of(2026, 12, 27),
            ukTime = LocalTime.of(18, 0),
            awayTeam = TeamInfo("OTT", "Ottawa", "Senators"),
            homeTeam = TeamInfo("BOS", "Boston", "Bruins"),
            isMatinee = true
        )

        // 2h 00m after puck drop (still underway) -> skip
        assertFalse(
            RefreshPolicy.shouldRefreshSchedule(
                now = Instant.parse("2026-12-27T20:00:00Z"),
                lastSuccessUtc = morningSync,
                lastAttemptUtc = morningSync,
                trackedGames = listOf(upcomingMatinee)
            )
        )

        // 2h 50m after puck drop (likely finished) -> refresh
        val postMatinee = Instant.parse("2026-12-27T20:50:00Z")
        assertTrue(
            RefreshPolicy.shouldRefreshSchedule(
                now = postMatinee,
                lastSuccessUtc = morningSync,
                lastAttemptUtc = morningSync,
                trackedGames = listOf(upcomingMatinee)
            )
        )

        // 5 minutes after previous attempt (still in OT) -> respect 15-minute cooldown
        assertFalse(
            RefreshPolicy.shouldRefreshSchedule(
                now = Instant.parse("2026-12-27T20:55:00Z"),
                lastSuccessUtc = postMatinee,
                lastAttemptUtc = postMatinee,
                trackedGames = listOf(upcomingMatinee.copy(status = GameStatus.IN_PROGRESS))
            )
        )

        // 16 minutes later -> retry allowed
        assertTrue(
            RefreshPolicy.shouldRefreshSchedule(
                now = Instant.parse("2026-12-27T21:06:00Z"),
                lastSuccessUtc = postMatinee,
                lastAttemptUtc = postMatinee,
                trackedGames = listOf(upcomingMatinee.copy(status = GameStatus.IN_PROGRESS))
            )
        )

        // Once REPLAY_READY, stop refreshing until next 06:00 UK
        assertFalse(
            RefreshPolicy.shouldRefreshSchedule(
                now = Instant.parse("2026-12-27T21:30:00Z"),
                lastSuccessUtc = Instant.parse("2026-12-27T21:06:00Z"),
                lastAttemptUtc = Instant.parse("2026-12-27T21:06:00Z"),
                trackedGames = listOf(upcomingMatinee.copy(status = GameStatus.REPLAY_READY))
            )
        )
    }

    @Test
    fun `standout performance bonuses apply +0_85 single, +1_25 dual, cap at 10_0, and emit blended tags`() {
        val baseBlowout = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 54,
            hits = 34,
            penalties = 5
        )
        val skaterOnly = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 54,
            hits = 34,
            penalties = 5,
            hasSkaterMilestone = true
        )
        val goalieOnly = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 54,
            hits = 34,
            penalties = 5,
            hasGoalieShowcase = true
        )
        val dualFeat = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 54,
            hits = 34,
            penalties = 5,
            hasSkaterMilestone = true,
            hasGoalieShowcase = true
        )

        assertEquals(0.0, baseBlowout.breakdown!!.standoutBonus, 0.001)
        assertTrue(ExcitementCalculator.standoutHighlights(baseBlowout.breakdown).isEmpty())

        assertEquals(ExcitementCalculator.STANDOUT_SINGLE_BONUS, skaterOnly.breakdown!!.standoutBonus, 0.001)
        assertEquals(listOf("Big Individual Night"), ExcitementCalculator.standoutHighlights(skaterOnly.breakdown))
        assertEquals(baseBlowout.score + 0.85, skaterOnly.score, 0.11)

        assertEquals(ExcitementCalculator.STANDOUT_SINGLE_BONUS, goalieOnly.breakdown!!.standoutBonus, 0.001)
        assertEquals(listOf("Goaltending Showcase"), ExcitementCalculator.standoutHighlights(goalieOnly.breakdown))
        assertEquals(skaterOnly.score, goalieOnly.score, 0.001)

        assertEquals(ExcitementCalculator.STANDOUT_DUAL_BONUS, dualFeat.breakdown!!.standoutBonus, 0.001)
        assertEquals(
            listOf("Big Individual Night", "Goaltending Showcase"),
            ExcitementCalculator.standoutHighlights(dualFeat.breakdown)
        )
        assertEquals(baseBlowout.score + 1.25, dualFeat.score, 0.11)

        // Thriller with both standout feats still caps cleanly at 10.0
        val cappedThriller = ExcitementCalculator.computeScore(
            finalGoalDifferential = 1,
            leadChanges = 3,
            tieEvents = 4,
            shotsOnGoal = 78,
            hits = 60,
            penalties = 12,
            hasSkaterMilestone = true,
            hasGoalieShowcase = true
        )
        assertEquals(10.0, cappedThriller.score, 0.001)
    }

    @Test
    fun `my team decisive expectation copy stays neutral and never leaks spoiler terms`() {
        val quietBlowout = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 46,
            hits = 24,
            penalties = 3
        )
        val standoutBlowout = ExcitementCalculator.computeScore(
            finalGoalDifferential = 5,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 56,
            hits = 34,
            penalties = 5,
            hasSkaterMilestone = true,
            hasGoalieShowcase = true
        )
        val goalieDuel = ExcitementCalculator.computeScore(
            finalGoalDifferential = 1,
            leadChanges = 0,
            tieEvents = 0,
            shotsOnGoal = 62,
            hits = 28,
            penalties = 4,
            hasGoalieShowcase = true
        )

        val neutralSummary = ExcitementCalculator.buildExpectationSummary(quietBlowout, isFavoriteTeamGame = false)
        val myTeamSummary = ExcitementCalculator.buildExpectationSummary(quietBlowout, isFavoriteTeamGame = true)
        val myTeamStandoutSummary = ExcitementCalculator.buildExpectationSummary(standoutBlowout, isFavoriteTeamGame = true)
        val neutralStandoutSummary = ExcitementCalculator.buildExpectationSummary(standoutBlowout, isFavoriteTeamGame = false)
        val goalieDuelSummary = ExcitementCalculator.buildExpectationSummary(goalieDuel, isFavoriteTeamGame = true)

        assertTrue(neutralSummary.contains("highlight package", ignoreCase = true))
        assertTrue(myTeamSummary.contains("decisive", ignoreCase = true))
        assertFalse(myTeamSummary.contains("skippable", ignoreCase = true))
        assertFalse(myTeamSummary.contains("won", ignoreCase = true))
        assertFalse(myTeamSummary.contains("lost", ignoreCase = true))
        assertTrue(myTeamStandoutSummary.contains("standout", ignoreCase = true))

        val forbiddenTokens = listOf("shutout", "hat trick", "overtime", "shootout", "goals", "won", "lost")
        listOf(
            neutralSummary,
            myTeamSummary,
            myTeamStandoutSummary,
            neutralStandoutSummary,
            goalieDuelSummary
        ).forEach { summary ->
            val lower = summary.lowercase()
            forbiddenTokens.forEach { token ->
                assertFalse("Summary must not leak '$token': $summary", lower.contains(token))
            }
        }
    }
}





