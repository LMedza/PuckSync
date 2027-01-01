package com.example.data

import com.example.model.ExcitementResult
import com.example.model.GameStatus
import com.example.model.GameUiModel
import com.example.model.NHL_SCHEDULE_ZONE_ID
import com.example.model.PeriodLineScore
import com.example.model.SpoilerVaultData
import com.example.model.TeamInfo
import com.example.model.ThreeStarItem
import com.example.model.UK_ZONE_ID
import com.example.model.VaultGoalEvent
import com.example.model.VaultPeriodScoring
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import java.util.concurrent.TimeUnit

class NhlRepository(
    private val preferencesManager: PreferencesManager,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val playByPlaySemaphore = Semaphore(permits = 3)

    internal data class SchedulePage(
        val games: List<GameUiModel>,
        val coveredDates: Set<LocalDate>,
        val nextStartDate: LocalDate?
    )

    /**
     * Fetches the rolling 21-day NHL slate covering [today - 7 days, today + 14 days] in Europe/London,
     * walking across week, month, and year boundaries until every target date is covered with zero gaps.
     * Strips all spoiler fields at parse time.
     */
    suspend fun fetchRolling14DaySchedule(
        todayUk: LocalDate = LocalDate.now(UK_ZONE_ID)
    ): List<GameUiModel> = withContext(Dispatchers.IO) {
        collectRolling14DaySchedule(todayUk = todayUk) { date ->
            fetchSchedulePage(date)
        }
    }

    /**
     * Fetches all remaining regular season & playoff games for [teamAbbrev].
     */
    suspend fun fetchTeamSeasonSchedule(teamAbbrev: String): List<GameUiModel> =
        withContext(Dispatchers.IO) {
            val code = teamAbbrev.uppercase()
            val body = executeGet("$BASE_URL/club-schedule-season/$code/now")
            val root = JSONObject(body)
            val gamesArray = root.optJSONArray("games") ?: return@withContext emptyList()
            val todayUk = LocalDate.now(UK_ZONE_ID)

            val upcoming = ArrayList<GameUiModel>()
            for (i in 0 until gamesArray.length()) {
                val gameJson = gamesArray.optJSONObject(i) ?: continue
                val rawState = gameJson.optString("gameState", "")
                val gameType = gameJson.optInt("gameType", 2)
                if (gameType < 2) continue
                if (rawState != "FUT" && rawState != "PRE") continue

                val gameDateStr = gameJson.optString("gameDate", "")
                val parsed = parseGameObject(gameJson, fallbackDateStr = gameDateStr) ?: continue
                if (!parsed.ukDate.isBefore(todayUk) || !parsed.nhlGameDate.isBefore(todayUk)) {
                    upcoming.add(parsed)
                }
            }

            upcoming.sortedBy { it.startTimeUtc }
        }

    /**
     * Returns a cached Blind Excitement Score if available, or fetches play-by-play with bounded
     * concurrency (max 3 concurrent requests) and caches the result permanently once calculated.
     */
    suspend fun getOrCalculateExcitementScore(
        gameId: Long,
        isSpecialEventHint: Boolean = false
    ): ExcitementResult? {
        preferencesManager.getCachedExcitementScore(gameId)?.let { return it }

        return playByPlaySemaphore.withPermit {
            // Re-check cache after acquiring permit in case another coroutine already computed it.
            preferencesManager.getCachedExcitementScore(gameId)?.let { return@withPermit it }

            withContext(Dispatchers.IO) {
                try {
                    val body = executeGet("$BASE_URL/gamecenter/$gameId/play-by-play")
                    val root = JSONObject(body)
                    val result = ExcitementCalculator.calculateFromJson(
                        root = root,
                        isSpecialEventHint = isSpecialEventHint
                    )
                    if (result != null) {
                        preferencesManager.saveCachedExcitementScore(gameId, result)
                    }
                    result
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    /**
     * Fetches (or loads from permanent SharedPreferences cache) the full post-game Spoiler Vault
     * payload for a watched game from GET /v1/gamecenter/{gameId}/landing.
     */
    suspend fun fetchSpoilerVault(gameId: Long): SpoilerVaultData = withContext(Dispatchers.IO) {
        preferencesManager.getCachedVaultJson(gameId)?.let { cachedJson ->
            runCatching { parseSpoilerVaultJson(gameId, JSONObject(cachedJson)) }
                .getOrNull()
                ?.let { return@withContext it }
        }

        val rawBody = executeGet("$BASE_URL/gamecenter/$gameId/landing")
        val root = JSONObject(rawBody)
        val parsed = parseSpoilerVaultJson(gameId, root)

        val rawState = root.optString("gameState", "").uppercase()
        if (rawState == "OFF" || rawState == "FINAL" || root.has("gameOutcome")) {
            preferencesManager.saveCachedVaultJson(gameId, rawBody)
        }
        parsed
    }

    private fun fetchSchedulePage(date: LocalDate): SchedulePage {
        val body = executeGet("$BASE_URL/schedule/$date")
        return parseSchedulePage(JSONObject(body))
    }

    internal fun parseSchedulePage(root: JSONObject): SchedulePage {
        val nextStartDate = root.optString("nextStartDate", "")
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

        val gameWeek = root.optJSONArray("gameWeek")
            ?: return SchedulePage(emptyList(), emptySet(), nextStartDate)

        val games = ArrayList<GameUiModel>()
        val coveredDates = HashSet<LocalDate>()

        for (dayIdx in 0 until gameWeek.length()) {
            val dayObj = gameWeek.optJSONObject(dayIdx) ?: continue
            val dayDateStr = dayObj.optString("date", "")
            dayDateStr.takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                ?.let { coveredDates.add(it) }

            val dayGames = dayObj.optJSONArray("games") ?: continue
            for (gIdx in 0 until dayGames.length()) {
                val gameJson = dayGames.optJSONObject(gIdx) ?: continue
                parseGameObject(gameJson, fallbackDateStr = dayDateStr)?.let { games.add(it) }
            }
        }
        return SchedulePage(
            games = games,
            coveredDates = coveredDates,
            nextStartDate = nextStartDate
        )
    }

    /**
     * Parses a single NHL game JSON object into a strictly spoiler-free [GameUiModel].
     * Deliberately ignores scores, periodDescriptor, gameOutcome, clock, and winning team fields.
     */
    internal fun parseGameObject(
        gameJson: JSONObject,
        fallbackDateStr: String = ""
    ): GameUiModel? {
        val id = gameJson.optLong("id", -1L)
        if (id <= 0L) return null

        val startTimeStr = gameJson.optString("startTimeUTC", "")
        if (startTimeStr.isBlank()) return null
        val startInstant = try {
            Instant.parse(startTimeStr)
        } catch (_: Exception) {
            return null
        }

        val gameType = gameJson.optInt("gameType", 2)
        val rawState = gameJson.optString("gameState", "FUT").uppercase()
        val status = when (rawState) {
            "OFF", "FINAL" -> GameStatus.REPLAY_READY
            "LIVE", "CRIT" -> GameStatus.IN_PROGRESS
            else -> GameStatus.UPCOMING
        }

        val ukDateTime = startInstant.atZone(UK_ZONE_ID)
        val ukDate = ukDateTime.toLocalDate()
        val ukTime = ukDateTime.toLocalTime()

        val nhlGameDate = fallbackDateStr
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: startInstant.atZone(NHL_SCHEDULE_ZONE_ID).toLocalDate()

        val awayTeam = parseTeam(gameJson.optJSONObject("awayTeam"))
        val homeTeam = parseTeam(gameJson.optJSONObject("homeTeam"))

        val isMatinee = !ukTime.isBefore(MATINEE_START) && !ukTime.isAfter(MATINEE_END)
        val specialEventLabel = ExcitementCalculator.detectSpecialEventLabel(gameJson)

        return GameUiModel(
            id = id,
            gameType = gameType,
            status = status,
            startTimeUtc = startInstant,
            nhlGameDate = nhlGameDate,
            ukDate = ukDate,
            ukTime = ukTime,
            awayTeam = awayTeam,
            homeTeam = homeTeam,
            isMatinee = isMatinee,
            specialEventLabel = specialEventLabel
        )
    }

    private fun parseTeam(teamJson: JSONObject?): TeamInfo {
        if (teamJson == null) {
            return TeamInfo(abbrev = "NHL", placeName = "", commonName = "TBD")
        }
        val abbrev = teamJson.optString("abbrev", "NHL").uppercase()
        val placeName = teamJson.optJSONObject("placeName")?.optString("default", "").orEmpty()
        val commonName = teamJson.optJSONObject("commonName")?.optString("default", "").orEmpty()
        return TeamInfo(
            abbrev = abbrev,
            placeName = placeName,
            commonName = commonName.ifBlank { abbrev }
        )
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "PuckSync-Android/1.0")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("NHL API returned HTTP ${response.code}")
            }
            return response.body?.string()
                ?: throw IOException("Empty response body from NHL API")
        }
    }

    companion object {
        private const val BASE_URL = "https://api-web.nhle.com/v1"
        private const val MAX_SCHEDULE_PAGES = 12
        private val MATINEE_START: LocalTime = LocalTime.of(12, 0)
        private val MATINEE_END: LocalTime = LocalTime.of(21, 0)

        internal fun collectRolling14DaySchedule(
            todayUk: LocalDate,
            fetchPage: (LocalDate) -> SchedulePage
        ): List<GameUiModel> {
            // Fetch 1-day buffer on both sides of [today - 7, today + 14] so late-night NA games
            // that cross midnight into UK time at the edges of the window are always captured.
            val queryStart = todayUk.minusDays(8)
            val queryEnd = todayUk.plusDays(15)
            val targetDates = generateSequence(queryStart) { date ->
                if (date.isBefore(queryEnd)) date.plusDays(1) else null
            }.toList()

            val coveredDates = HashSet<LocalDate>()
            val visitedQueries = HashSet<LocalDate>()
            val uniqueGames = LinkedHashMap<Long, GameUiModel>()

            var requestCount = 0
            while (requestCount < MAX_SCHEDULE_PAGES) {
                val nextQueryDate = targetDates.firstOrNull {
                    it !in coveredDates && it !in visitedQueries
                } ?: break

                visitedQueries.add(nextQueryDate)
                requestCount++

                val page = fetchPage(nextQueryDate)
                for (game in page.games) {
                    uniqueGames[game.id] = game
                }

                if (page.coveredDates.isNotEmpty()) {
                    coveredDates.addAll(page.coveredDates)
                    // If the NHL API jumped past empty/holiday break days to the next active day,
                    // mark the skipped gap as covered so we advance cleanly instead of re-querying it.
                    val earliestReturned = page.coveredDates.min()
                    if (earliestReturned.isAfter(nextQueryDate)) {
                        var gapDate = nextQueryDate
                        while (gapDate.isBefore(earliestReturned)) {
                            coveredDates.add(gapDate)
                            gapDate = gapDate.plusDays(1)
                        }
                    }
                } else {
                    coveredDates.add(nextQueryDate)
                    val nextStart = page.nextStartDate
                    if (nextStart != null && nextStart.isAfter(nextQueryDate)) {
                        var gapDate = nextQueryDate
                        while (gapDate.isBefore(nextStart) && !gapDate.isAfter(queryEnd)) {
                            coveredDates.add(gapDate)
                            gapDate = gapDate.plusDays(1)
                        }
                    }
                }
            }

            val minDate = todayUk.minusDays(7)
            val maxDate = todayUk.plusDays(14)

            return uniqueGames.values
                .filter { game ->
                    val inUkWindow = !game.ukDate.isBefore(minDate) && !game.ukDate.isAfter(maxDate)
                    val inNhlWindow = !game.nhlGameDate.isBefore(minDate) && !game.nhlGameDate.isAfter(maxDate)
                    inUkWindow || inNhlWindow
                }
                .sortedBy { it.startTimeUtc }
        }

        internal fun parseSpoilerVaultJson(gameId: Long, root: JSONObject): SpoilerVaultData {
            val awayJson = root.optJSONObject("awayTeam")
            val homeJson = root.optJSONObject("homeTeam")

            val awayAbbrev = awayJson?.optString("abbrev", "AWY")?.uppercase().orEmpty().ifBlank { "AWY" }
            val homeAbbrev = homeJson?.optString("abbrev", "HME")?.uppercase().orEmpty().ifBlank { "HME" }
            val awayScore = awayJson?.optInt("score", 0) ?: 0
            val homeScore = homeJson?.optInt("score", 0) ?: 0
            val awaySog = awayJson?.optInt("sog", 0) ?: 0
            val homeSog = homeJson?.optInt("sog", 0) ?: 0

            val lastPeriodType = root.optJSONObject("gameOutcome")
                ?.optString("lastPeriodType", "REG")
                ?.uppercase()
                ?: "REG"
            val finalBadge = when (lastPeriodType) {
                "OT" -> "FINAL (OT)"
                "SO" -> "FINAL (SO)"
                else -> "FINAL"
            }

            val summary = root.optJSONObject("summary")
            val scoringByPeriod = parseScoringByPeriod(summary)
            val periodScores = parsePeriodLineScores(
                summary = summary,
                awayAbbrev = awayAbbrev,
                homeAbbrev = homeAbbrev,
                lastPeriodType = lastPeriodType
            )
            val threeStars = parseThreeStars(summary)

            return SpoilerVaultData(
                gameId = gameId,
                awayAbbrev = awayAbbrev,
                homeAbbrev = homeAbbrev,
                awayScore = awayScore,
                homeScore = homeScore,
                awaySog = awaySog,
                homeSog = homeSog,
                finalBadge = finalBadge,
                periodScores = periodScores,
                threeStars = threeStars,
                scoringByPeriod = scoringByPeriod
            )
        }

        private fun parsePeriodLineScores(
            summary: JSONObject?,
            awayAbbrev: String,
            homeAbbrev: String,
            lastPeriodType: String
        ): List<PeriodLineScore> {
            val byPeriodArray = summary?.optJSONObject("linescore")?.optJSONArray("byPeriod")
            if (byPeriodArray != null && byPeriodArray.length() > 0) {
                val result = ArrayList<PeriodLineScore>(byPeriodArray.length())
                for (i in 0 until byPeriodArray.length()) {
                    val periodObj = byPeriodArray.optJSONObject(i) ?: continue
                    val descriptor = periodObj.optJSONObject("periodDescriptor")
                    val number = descriptor?.optInt("number", i + 1) ?: (i + 1)
                    val type = descriptor?.optString("periodType", "REG")?.uppercase() ?: "REG"
                    val label = shortPeriodLabel(number, type)
                    result.add(
                        PeriodLineScore(
                            label = label,
                            awayGoals = periodObj.optInt("away", 0),
                            homeGoals = periodObj.optInt("home", 0)
                        )
                    )
                }
                if (result.isNotEmpty()) return result
            }

            // Fallback: derive period-by-period goals from summary.scoring
            val scoringArray = summary?.optJSONArray("scoring")
            val derived = ArrayList<PeriodLineScore>()
            if (scoringArray != null && scoringArray.length() > 0) {
                for (i in 0 until scoringArray.length()) {
                    val periodObj = scoringArray.optJSONObject(i) ?: continue
                    val descriptor = periodObj.optJSONObject("periodDescriptor")
                    val number = descriptor?.optInt("number", i + 1) ?: (i + 1)
                    val type = descriptor?.optString("periodType", "REG")?.uppercase() ?: "REG"
                    val goalsArr = periodObj.optJSONArray("goals")

                    var awayCount = 0
                    var homeCount = 0
                    if (goalsArr != null) {
                        for (g in 0 until goalsArr.length()) {
                            val goalObj = goalsArr.optJSONObject(g) ?: continue
                            val team = readLocalizedOrPlainString(goalObj, "teamAbbrev").uppercase()
                            when (team) {
                                awayAbbrev -> awayCount++
                                homeAbbrev -> homeCount++
                            }
                        }
                    }
                    derived.add(
                        PeriodLineScore(
                            label = shortPeriodLabel(number, type),
                            awayGoals = awayCount,
                            homeGoals = homeCount
                        )
                    )
                }
            }

            if (derived.isNotEmpty()) return derived

            val fallback = mutableListOf(
                PeriodLineScore("1st", 0, 0),
                PeriodLineScore("2nd", 0, 0),
                PeriodLineScore("3rd", 0, 0)
            )
            if (lastPeriodType == "OT" || lastPeriodType == "SO") {
                fallback.add(PeriodLineScore("OT", 0, 0))
            }
            if (lastPeriodType == "SO") {
                fallback.add(PeriodLineScore("SO", 0, 0))
            }
            return fallback
        }

        private fun parseScoringByPeriod(summary: JSONObject?): List<VaultPeriodScoring> {
            val scoringArray = summary?.optJSONArray("scoring") ?: return emptyList()
            val periods = ArrayList<VaultPeriodScoring>(scoringArray.length())

            for (i in 0 until scoringArray.length()) {
                val periodObj = scoringArray.optJSONObject(i) ?: continue
                val descriptor = periodObj.optJSONObject("periodDescriptor")
                val number = descriptor?.optInt("number", i + 1) ?: (i + 1)
                val type = descriptor?.optString("periodType", "REG")?.uppercase() ?: "REG"
                val title = fullPeriodTitle(number, type)

                val goalsArr = periodObj.optJSONArray("goals")
                val goals = ArrayList<VaultGoalEvent>()
                if (goalsArr != null) {
                    for (g in 0 until goalsArr.length()) {
                        val goalObj = goalsArr.optJSONObject(g) ?: continue
                        val time = goalObj.optString("timeInPeriod", "").ifBlank {
                            if (type == "SO") "SO" else "--:--"
                        }
                        val team = readLocalizedOrPlainString(goalObj, "teamAbbrev")
                            .uppercase()
                            .ifBlank { "NHL" }
                        val scorer = readLocalizedOrPlainString(goalObj, "name").ifBlank {
                            val first = readLocalizedOrPlainString(goalObj, "firstName")
                            val last = readLocalizedOrPlainString(goalObj, "lastName")
                            "$first $last".trim().ifBlank { "Unknown Scorer" }
                        }

                        val assistsList = ArrayList<String>()
                        val assistsArr = goalObj.optJSONArray("assists")
                        if (assistsArr != null) {
                            for (a in 0 until assistsArr.length()) {
                                val assistObj = assistsArr.optJSONObject(a) ?: continue
                                val assistName = readLocalizedOrPlainString(assistObj, "name")
                                if (assistName.isNotBlank()) {
                                    assistsList.add(assistName)
                                }
                            }
                        }
                        val assistsText = if (assistsList.isEmpty()) {
                            "Unassisted"
                        } else {
                            assistsList.joinToString(", ")
                        }

                        val situationTag = buildSituationTag(goalObj, type)

                        goals.add(
                            VaultGoalEvent(
                                timeInPeriod = time,
                                teamAbbrev = team,
                                scorerName = scorer,
                                assistsText = assistsText,
                                situationTag = situationTag
                            )
                        )
                    }
                }

                periods.add(VaultPeriodScoring(periodTitle = title, goals = goals))
            }

            return periods
        }

        private fun parseThreeStars(summary: JSONObject?): List<ThreeStarItem> {
            val starsArray = summary?.optJSONArray("threeStars") ?: return emptyList()
            val stars = ArrayList<ThreeStarItem>(starsArray.length())

            for (i in 0 until starsArray.length()) {
                val starObj = starsArray.optJSONObject(i) ?: continue
                val starNum = starObj.optInt("star", i + 1)
                val playerName = readLocalizedOrPlainString(starObj, "name").ifBlank { "Player" }
                val teamAbbrev = readLocalizedOrPlainString(starObj, "teamAbbrev")
                    .uppercase()
                    .ifBlank { "NHL" }
                val position = starObj.optString("position", "").uppercase()
                val statLine = formatStarStatLine(starObj, position)

                stars.add(
                    ThreeStarItem(
                        starNumber = starNum,
                        playerName = playerName,
                        teamAbbrev = teamAbbrev,
                        position = position,
                        statLine = statLine
                    )
                )
            }

            return stars.sortedBy { it.starNumber }
        }

        private fun formatStarStatLine(starObj: JSONObject, position: String): String {
            val isGoalie = position == "G" || starObj.has("savePctg") || starObj.has("saves")
            if (isGoalie) {
                val parts = mutableListOf<String>()
                if (starObj.has("saves")) {
                    parts.add("${starObj.optInt("saves", 0)} SV")
                }
                if (starObj.has("savePctg")) {
                    val pctDouble = starObj.optDouble("savePctg", Double.NaN)
                    if (!pctDouble.isNaN() && pctDouble > 0.0) {
                        val normalized = if (pctDouble > 1.0) pctDouble / 100.0 else pctDouble
                        val formatted = String.format(Locale.US, "%.3f", normalized).removePrefix("0")
                        parts.add("$formatted SV%")
                    } else {
                        val rawPct = starObj.optString("savePctg", "").trim()
                        if (rawPct.isNotBlank()) parts.add("$rawPct SV%")
                    }
                }
                if (parts.isEmpty() && starObj.has("goalsAgainstAverage")) {
                    val gaa = starObj.optDouble("goalsAgainstAverage", Double.NaN)
                    if (!gaa.isNaN()) {
                        parts.add(String.format(Locale.US, "%.2f GAA", gaa))
                    }
                }
                return parts.joinToString(", ").ifBlank { "Goalie" }
            }

            val goals = starObj.optInt("goals", 0)
            val assists = starObj.optInt("assists", 0)
            return "${goals}G, ${assists}A"
        }

        private fun buildSituationTag(goalObj: JSONObject, periodType: String): String? {
            if (periodType == "SO") return "SO"

            val tags = mutableListOf<String>()
            when (goalObj.optString("strength", "").lowercase()) {
                "pp" -> tags.add("PPG")
                "sh" -> tags.add("SHG")
            }

            val modifier = goalObj.optString("goalModifier", "").lowercase()
            when {
                modifier.contains("empty") || goalObj.optBoolean("isEmptyNet", false) -> tags.add("ENG")
                modifier.contains("penalty-shot") || modifier == "ps" -> tags.add("PS")
            }

            return tags.takeIf { it.isNotEmpty() }?.joinToString(" · ")
        }

        private fun readLocalizedOrPlainString(obj: JSONObject, key: String): String {
            val nested = obj.optJSONObject(key)
            if (nested != null) {
                return nested.optString("default", "").trim()
            }
            return obj.optString(key, "").trim()
        }

        private fun shortPeriodLabel(number: Int, type: String): String {
            return when (type) {
                "SO" -> "SO"
                "OT" -> if (number > 4) "${number - 3}OT" else "OT"
                else -> when (number) {
                    1 -> "1st"
                    2 -> "2nd"
                    3 -> "3rd"
                    else -> "${number}th"
                }
            }
        }

        private fun fullPeriodTitle(number: Int, type: String): String {
            return when (type) {
                "SO" -> "Shootout"
                "OT" -> if (number > 4) "${number - 3}OT" else "Overtime"
                else -> when (number) {
                    1 -> "1st Period"
                    2 -> "2nd Period"
                    3 -> "3rd Period"
                    else -> "Period $number"
                }
            }
        }
    }
}
