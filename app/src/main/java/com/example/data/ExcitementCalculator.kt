package com.example.data

import com.example.model.ExcitementBreakdown
import com.example.model.ExcitementResult
import com.example.model.ExcitementTier
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.min

/**
 * Calculates a 1.0 - 10.0 Blind Excitement Score purely from NHL play-by-play events.
 *
 * Design goals:
 * - Spoiler-safe: returns only the blended ExcitementResult (score + tier + spoiler-free breakdown),
 *   never raw goals, winners, player/team IDs, or OT/SO flags.
 * - Symmetric: swapping home and away teams always produces the exact same score and summary.
 * - No OT/SO or Shutout tells: 0- and 1-goal finishes share the top closeness band, and shutouts
 *   are blended with high-save goalie clinics under a single Goaltending Showcase signal.
 * - Defensive parsing: tolerates missing/malformed fields without throwing.
 */
object ExcitementCalculator {

    const val SPECIAL_EVENT_BONUS: Double = 1.50
    const val STANDOUT_SINGLE_BONUS: Double = 0.85
    const val STANDOUT_DUAL_BONUS: Double = 1.25

    private const val GOALIE_CLINIC_MIN_SAVES: Int = 35
    private const val GOALIE_CLINIC_MAX_GA: Int = 2

    private data class PlayEvent(
        val sortOrder: Int,
        val typeDescKey: String,
        val isShootoutPeriod: Boolean,
        val homeScore: Int?,
        val awayScore: Int?,
        val scoringPlayerId: Long?,
        val assist1PlayerId: Long?,
        val assist2PlayerId: Long?,
        val goalieInNetId: Long?
    )

    /**
     * Detects marquee NHL special events (Global Series, Winter Classic, Stadium Series,
     * Heritage Classic, and neutral-site showcases) purely from spoiler-free schedule or
     * play-by-play venue/event metadata.
     */
    fun detectSpecialEventLabel(gameJson: JSONObject): String? {
        val specialEventObj = gameJson.optJSONObject("specialEvent")
        val rawEventName = when {
            specialEventObj != null -> {
                val nameObj = specialEventObj.optJSONObject("name")
                val fromName = nameObj?.optString("default", "")
                    ?: specialEventObj.optString("name", "")
                val parentObj = specialEventObj.optJSONObject("parentName")
                val fromParent = parentObj?.optString("default", "")
                    ?: specialEventObj.optString("parentName", "")
                fromName.ifBlank { fromParent }.trim()
            }
            else -> gameJson.optString("specialEvent", "").trim()
        }

        val venueTimezone = gameJson.optString("venueTimezone", "").trim()
        val isInternationalVenue = venueTimezone.isNotBlank() &&
            !venueTimezone.startsWith("America/", ignoreCase = true) &&
            !venueTimezone.startsWith("US/", ignoreCase = true) &&
            !venueTimezone.startsWith("Canada/", ignoreCase = true)

        val isNeutralSite = gameJson.optBoolean("neutralSite", false)
        val hasSpecialEventObject = specialEventObj != null && specialEventObj.length() > 0

        if (rawEventName.isBlank() && !isInternationalVenue && !isNeutralSite && !hasSpecialEventObject) {
            return null
        }

        val lower = rawEventName.lowercase()
        return when {
            lower.contains("global series") || isInternationalVenue -> "Global Series"
            lower.contains("winter classic") -> "Winter Classic"
            lower.contains("stadium series") -> "Stadium Series"
            lower.contains("heritage classic") -> "Heritage Classic"
            lower.contains("outdoor") -> "Outdoor Game"
            rawEventName.isNotBlank() -> normalizeEventLabel(rawEventName)
            else -> "Special Event"
        }
    }

    private fun normalizeEventLabel(raw: String): String {
        val cleaned = raw
            .replace(Regex("^\\d{4}(?:-\\d{2,4})?\\s+"), "")
            .replace(Regex("^NHL\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
        return cleaned.ifBlank { "Special Event" }
    }

    fun calculateFromJson(
        root: JSONObject,
        isSpecialEventHint: Boolean = false
    ): ExcitementResult? {
        val playsArray = root.optJSONArray("plays") ?: return null
        if (playsArray.length() == 0) return null

        val isSpecialEvent = isSpecialEventHint || detectSpecialEventLabel(root) != null

        val events = ArrayList<PlayEvent>(playsArray.length())
        for (i in 0 until playsArray.length()) {
            val play = playsArray.optJSONObject(i) ?: continue
            val sortOrder = play.optInt("sortOrder", i)
            val typeDescKey = play.optString("typeDescKey", "")
            val periodDescriptor = play.optJSONObject("periodDescriptor")
            val periodType = periodDescriptor?.optString("periodType", "") ?: ""
            val isShootout = periodType.equals("SO", ignoreCase = true)

            val details = play.optJSONObject("details")
            val hasGoalScores = details != null &&
                (details.has("homeScore") || details.has("awayScore"))
            val homeScore = if (hasGoalScores) details?.optInt("homeScore", 0) else null
            val awayScore = if (hasGoalScores) details?.optInt("awayScore", 0) else null

            val scoringPlayerId = details?.optLong("scoringPlayerId", -1L)?.takeIf { it > 0L }
            val assist1PlayerId = details?.optLong("assist1PlayerId", -1L)?.takeIf { it > 0L }
            val assist2PlayerId = details?.optLong("assist2PlayerId", -1L)?.takeIf { it > 0L }
            val goalieInNetId = details?.optLong("goalieInNetId", -1L)?.takeIf { it > 0L }

            events.add(
                PlayEvent(
                    sortOrder = sortOrder,
                    typeDescKey = typeDescKey,
                    isShootoutPeriod = isShootout,
                    homeScore = homeScore,
                    awayScore = awayScore,
                    scoringPlayerId = scoringPlayerId,
                    assist1PlayerId = assist1PlayerId,
                    assist2PlayerId = assist2PlayerId,
                    goalieInNetId = goalieInNetId
                )
            )
        }

        if (events.isEmpty()) return null
        events.sortBy { it.sortOrder }

        var shotsOnGoal = 0
        var hits = 0
        var penalties = 0

        var lastHomeScore = 0
        var lastAwayScore = 0
        var lastNonZeroLeader = 0 // -1 = away, 0 = none yet, 1 = home
        var leadChanges = 0
        var tieEvents = 0
        var trackedAnyGoal = false

        val skaterGoals = HashMap<Long, Int>()
        val skaterPoints = HashMap<Long, Int>()
        val goalieSaves = HashMap<Long, Int>()
        val goalieGoalsAgainst = HashMap<Long, Int>()

        for (event in events) {
            if (event.isShootoutPeriod) continue

            when (event.typeDescKey) {
                "shot-on-goal" -> {
                    shotsOnGoal++
                    event.goalieInNetId?.let { goalieId ->
                        goalieSaves[goalieId] = (goalieSaves[goalieId] ?: 0) + 1
                    }
                }
                "hit" -> hits++
                "penalty" -> penalties++
                "goal" -> {
                    val h = event.homeScore ?: lastHomeScore
                    val a = event.awayScore ?: lastAwayScore
                    if (h == lastHomeScore && a == lastAwayScore && trackedAnyGoal) {
                        continue
                    }
                    trackedAnyGoal = true
                    lastHomeScore = h
                    lastAwayScore = a

                    event.goalieInNetId?.let { goalieId ->
                        goalieGoalsAgainst[goalieId] = (goalieGoalsAgainst[goalieId] ?: 0) + 1
                    }
                    event.scoringPlayerId?.let { scorerId ->
                        skaterGoals[scorerId] = (skaterGoals[scorerId] ?: 0) + 1
                        skaterPoints[scorerId] = (skaterPoints[scorerId] ?: 0) + 1
                    }
                    event.assist1PlayerId?.let { a1 ->
                        skaterPoints[a1] = (skaterPoints[a1] ?: 0) + 1
                    }
                    event.assist2PlayerId?.let { a2 ->
                        skaterPoints[a2] = (skaterPoints[a2] ?: 0) + 1
                    }

                    if (h + a > 0) {
                        val leader = h.compareTo(a)
                        if (leader == 0) {
                            tieEvents++
                        } else {
                            if (lastNonZeroLeader != 0 && leader != lastNonZeroLeader) {
                                leadChanges++
                            }
                            lastNonZeroLeader = leader
                        }
                    }
                }
            }
        }

        val hasSkaterMilestone =
            skaterGoals.values.any { it >= 3 } || skaterPoints.values.any { it >= 4 }

        val isShutout =
            (lastHomeScore == 0 || lastAwayScore == 0) && (trackedAnyGoal || shotsOnGoal >= 30)
        val hasHighSaveClinic = goalieSaves.any { (goalieId, saves) ->
            saves >= GOALIE_CLINIC_MIN_SAVES &&
                (goalieGoalsAgainst[goalieId] ?: 0) <= GOALIE_CLINIC_MAX_GA
        }
        val hasGoalieShowcase = isShutout || hasHighSaveClinic

        return computeScore(
            finalGoalDifferential = abs(lastHomeScore - lastAwayScore),
            leadChanges = leadChanges,
            tieEvents = tieEvents,
            shotsOnGoal = shotsOnGoal,
            hits = hits,
            penalties = penalties,
            isSpecialEvent = isSpecialEvent,
            hasSkaterMilestone = hasSkaterMilestone,
            hasGoalieShowcase = hasGoalieShowcase
        )
    }

    internal fun computeScore(
        finalGoalDifferential: Int,
        leadChanges: Int,
        tieEvents: Int,
        shotsOnGoal: Int,
        hits: Int,
        penalties: Int,
        isSpecialEvent: Boolean = false,
        hasSkaterMilestone: Boolean = false,
        hasGoalieShowcase: Boolean = false
    ): ExcitementResult {
        // 1) Closeness (max 4.0): 0 or 1 goal diff share the exact same top score so OT/SO isn't a tell.
        val closeness = when (finalGoalDifferential) {
            0, 1 -> 4.0
            2 -> 3.0
            3 -> 1.8
            4 -> 0.9
            else -> 0.2
        }

        // 2) Drama (max 3.5): lead changes and ties (excluding 0-0) drive comeback energy.
        val drama = min(3.5, (leadChanges * 1.0) + (tieEvents * 0.65))

        // 3) Pace & Physicality (max 2.5): shots, hits, and penalties scaled around NHL averages.
        val shotsComponent = ((shotsOnGoal - 40).coerceAtLeast(0) / 36.0).coerceIn(0.0, 1.0) * 1.25
        val hitsComponent = ((hits - 22).coerceAtLeast(0) / 42.0).coerceIn(0.0, 1.0) * 0.75
        val penaltiesComponent = ((penalties - 3).coerceAtLeast(0) / 10.0).coerceIn(0.0, 1.0) * 0.50
        val pace = shotsComponent + hitsComponent + penaltiesComponent

        // 4) Symmetric bonuses (Special Event + Standout Performance), overall capped at 10.0.
        val baseScore = 1.0 + ((closeness + drama + pace) * 0.9)
        val eventBonus = if (isSpecialEvent) SPECIAL_EVENT_BONUS else 0.0
        val standoutBonus = when {
            hasSkaterMilestone && hasGoalieShowcase -> STANDOUT_DUAL_BONUS
            hasSkaterMilestone || hasGoalieShowcase -> STANDOUT_SINGLE_BONUS
            else -> 0.0
        }
        val finalScore = (baseScore + eventBonus + standoutBonus).coerceAtMost(10.0)

        val breakdown = ExcitementBreakdown(
            closeness = roundTenth(closeness),
            drama = roundTenth(drama),
            pace = roundTenth(pace),
            shotsComponent = roundHundredth(shotsComponent),
            hitsComponent = roundHundredth(hitsComponent),
            penaltiesComponent = roundHundredth(penaltiesComponent),
            specialEventBonus = eventBonus,
            standoutBonus = standoutBonus,
            hasSkaterMilestone = hasSkaterMilestone,
            hasGoalieShowcase = hasGoalieShowcase
        )
        return ExcitementResult.fromScore(finalScore, breakdown = breakdown)
    }

    /**
     * Generates a single spoiler-free sentence describing what watching this game will feel like,
     * tailored to the score's component profile without revealing scores, winners, shutouts,
     * hat tricks, or OT/SO outcomes.
     */
    fun buildExpectationSummary(
        result: ExcitementResult,
        specialEventLabel: String? = null,
        isFavoriteTeamGame: Boolean = false
    ): String {
        val b = result.breakdown ?: return when (result.tier) {
            ExcitementTier.MUST_WATCH ->
                "Expect an electric, must-watch replay packed with tension and momentum swings right to the final horn."
            ExcitementTier.GOOD_GAME ->
                "Expect a thoroughly entertaining replay with strong pace and enough late intrigue to stay hooked."
            ExcitementTier.SOLID ->
                "Expect a solid, watchable matchup with lively stretches, though it falls short of pure chaos."
            ExcitementTier.SKIPPABLE ->
                if (isFavoriteTeamGame) {
                    "Expect a decisive, one-sided contest—worth a watch if you want to see a dominant showing, or quick highlights if short on time."
                } else {
                    "Expect a quieter or more lopsided affair that is better suited to a quick highlight package."
                }
        }

        val isClose = b.closeness >= 3.8
        val isCompetitive = b.closeness >= 2.8
        val isHighDrama = b.drama >= 2.2
        val isSomeDrama = b.drama >= 1.0
        val isHighPace = b.pace >= 1.6
        val isSolidPace = b.pace >= 0.9
        val hasEventBoost = b.specialEventBonus > 0.0
        val hasStandout = b.standoutBonus > 0.0
        val eventName = specialEventLabel?.takeIf { it.isNotBlank() } ?: "special-event"

        if (hasEventBoost) {
            val baseScore = 1.0 + ((b.closeness + b.drama + b.pace) * 0.9)
            return when {
                baseScore >= 7.2 ->
                    "Expect a marquee $eventName atmosphere paired with genuine back-and-forth drama that easily justifies a full replay."
                isClose ->
                    "Expect a tight, down-to-the-wire contest elevated by big-stage $eventName atmosphere."
                else ->
                    "Expect a marquee $eventName showcase whose occasion and atmosphere elevate a more measured game script."
            }
        }

        return when {
            isClose && isHighDrama && isHighPace ->
                "Expect an end-to-end thriller with relentless tempo, multiple momentum swings, and tension right to the final horn."
            isClose && isHighDrama ->
                "Expect a gripping back-and-forth roller-coaster where repeated momentum shifts keep the outcome in doubt until the buzzer."
            isClose && isHighPace && hasStandout ->
                "Expect a fast, physical knife-edge battle headlined by a standout individual showcase right down to the wire."
            isClose && isHighPace ->
                "Expect a fast, physical duel where both sides trade heavy chances and the result stays on a knife-edge to the end."
            isClose && isSomeDrama ->
                "Expect a tense, competitive battle with meaningful swings that stays tightly contested deep into the third period."
            isClose && b.hasGoalieShowcase ->
                "Expect a razor-thin chess match headlined by elite goaltending that keeps every shift tense into the closing minutes."
            isClose ->
                "Expect a disciplined, low-chaos chess match where neither side gives an inch and the finish stays razor-thin."
            isCompetitive && isHighDrama ->
                "Expect an entertaining clash with lively swings and pushbacks before one side finally creates late breathing room."
            isCompetitive && isHighPace ->
                "Expect a high-tempo, energetic replay packed with chances and physical play that stays competitive well into the third."
            isCompetitive && hasStandout ->
                "Expect a competitive matchup elevated by a standout individual performance that delivers plenty of memorable moments."
            isCompetitive && isSolidPace ->
                "Expect a solid, well-paced matchup with decent flow and stretches of real intrigue, even without full-tilt chaos."
            isCompetitive ->
                "Expect a measured, steady contest that stays within reach for most of the night without wild swings."
            hasStandout && isFavoriteTeamGame ->
                "Expect a decisive, one-sided contest featuring a standout individual showcase—worth a full replay if you're hoping for a dominant showing, or highlights if short on time."
            hasStandout ->
                "Expect a decisive margin made far more memorable by a standout individual showcase that gives the replay real highlight value."
            isHighPace && isSomeDrama ->
                "Expect plenty of pace, physicality, and early fireworks before the margin eventually stretches out late."
            isHighPace && isFavoriteTeamGame ->
                "Expect a decisive contest with high shot volume and physical edge—worth watching for a dominant performance, or quick highlights if short on time."
            isHighPace ->
                "Expect high shot volume and physical edge across stretches, though the scoreboard separates enough that highlights may suffice."
            isSomeDrama ->
                "Expect a brief pocket of momentum shifts early on before one side takes firm control of the game."
            isFavoriteTeamGame ->
                "Expect a decisive, one-sided game where one club takes firm control early—worth a watch if you want to see a dominant showing, or quick highlights if short on time."
            else ->
                "Expect a quiet, one-sided affair with minimal momentum swings—best caught as a quick highlight package rather than a full replay."
        }
    }

    /**
     * Returns spoiler-free qualitative flavor tags derived from the pace sub-components.
     */
    fun paceHighlights(breakdown: ExcitementBreakdown): List<String> {
        val tags = mutableListOf<String>()
        if (breakdown.shotsComponent >= 0.80) tags.add("High Shot Volume")
        if (breakdown.hitsComponent >= 0.45) tags.add("Heavy Hitting")
        if (breakdown.penaltiesComponent >= 0.30) tags.add("Special Teams Battle")
        return tags
    }

    /**
     * Returns blended, strictly spoiler-free tags for standout individual feats.
     * Shutouts are deliberately blended with high-save goalie clinics under "Goaltending Showcase"
     * so an early 1-0 goal never spoils the rest of a replay.
     */
    fun standoutHighlights(breakdown: ExcitementBreakdown): List<String> {
        val tags = mutableListOf<String>()
        if (breakdown.hasSkaterMilestone) tags.add("Big Individual Night")
        if (breakdown.hasGoalieShowcase) tags.add("Goaltending Showcase")
        return tags
    }

    private fun roundTenth(value: Double): Double = Math.round(value * 10.0) / 10.0
    private fun roundHundredth(value: Double): Double = Math.round(value * 100.0) / 100.0
}
