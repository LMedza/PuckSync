package com.example.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

val UK_ZONE_ID: ZoneId = ZoneId.of("Europe/London")
val NHL_SCHEDULE_ZONE_ID: ZoneId = ZoneId.of("America/New_York")

enum class AppTab {
    DASHBOARD,
    TEAM_SCHEDULE,
    SETTINGS
}

enum class DashboardWindow {
    LAST_7_DAYS,
    NEXT_7_DAYS
}

enum class DashboardTeamFilter {
    ALL_GAMES,
    MY_TEAM_ONLY
}

enum class TeamScheduleFilter {
    ALL_UPCOMING,
    THIS_MONTH,
    MATINEES_ONLY
}

/**
 * Spoiler-safe game status. Raw NHL states (FINAL/OFF, LIVE/CRIT, FUT/PRE) are mapped here
 * inside the repository so period numbers, clocks, OT/SO markers, and scores never enter the UI.
 */
enum class GameStatus {
    REPLAY_READY,
    IN_PROGRESS,
    UPCOMING
}

enum class ExcitementTier {
    MUST_WATCH,   // 8.5 - 10.0
    GOOD_GAME,    // 6.5 - 8.4
    SOLID,        // 4.5 - 6.4
    SKIPPABLE     // 1.0 - 4.4
}

/**
 * Spoiler-free component breakdown of a Blind Excitement Score.
 * Never exposes goal totals, team names, winners, or OT/SO flags.
 */
data class ExcitementBreakdown(
    val closeness: Double,          // 0.2 .. 4.0 (0- and 1-goal finishes both score 4.0)
    val drama: Double,              // 0.0 .. 3.5 (lead changes + non-0-0 ties)
    val pace: Double,               // 0.0 .. 2.5 (shots + hits + penalties)
    val shotsComponent: Double,     // 0.0 .. 1.25
    val hitsComponent: Double,      // 0.0 .. 0.75
    val penaltiesComponent: Double, // 0.0 .. 0.50
    val specialEventBonus: Double = 0.0,
    val standoutBonus: Double = 0.0,
    val hasSkaterMilestone: Boolean = false,
    val hasGoalieShowcase: Boolean = false
) {
    companion object {
        const val MAX_CLOSENESS = 4.0
        const val MAX_DRAMA = 3.5
        const val MAX_PACE = 2.5
        const val MAX_SHOTS = 1.25
        const val MAX_HITS = 0.75
        const val MAX_PENALTIES = 0.50
    }
}

/**
 * Blind excitement rating strictly stripped of goal totals, differentials, or OT/SO flags.
 */
data class ExcitementResult(
    val score: Double,
    val tier: ExcitementTier,
    val breakdown: ExcitementBreakdown? = null
) {
    companion object {
        fun fromScore(
            score: Double,
            breakdown: ExcitementBreakdown? = null
        ): ExcitementResult {
            val clamped = score.coerceIn(1.0, 10.0)
            val rounded = Math.round(clamped * 10.0) / 10.0
            val tier = when {
                rounded >= 8.5 -> ExcitementTier.MUST_WATCH
                rounded >= 6.5 -> ExcitementTier.GOOD_GAME
                rounded >= 4.5 -> ExcitementTier.SOLID
                else -> ExcitementTier.SKIPPABLE
            }
            return ExcitementResult(score = rounded, tier = tier, breakdown = breakdown)
        }
    }
}

sealed interface ExcitementState {
    data object Idle : ExcitementState
    data object Loading : ExcitementState
    data class Ready(val result: ExcitementResult) : ExcitementState
    data object Unavailable : ExcitementState
}

data class TeamInfo(
    val abbrev: String,
    val placeName: String,
    val commonName: String
) {
    val fullName: String
        get() = when {
            placeName.isBlank() -> commonName.ifBlank { abbrev }
            commonName.isBlank() -> placeName
            placeName.equals(commonName, ignoreCase = true) -> commonName
            else -> "$placeName $commonName"
        }

    val displayCommonName: String
        get() = commonName.ifBlank { placeName.ifBlank { abbrev } }
}

/**
 * Strictly spoiler-free UI representation of an NHL game.
 * Structurally excludes scores, winning team, OT/SO, periodDescriptor, and gameOutcome.
 */
data class GameUiModel(
    val id: Long,
    val gameType: Int,
    val status: GameStatus,
    val startTimeUtc: Instant,
    val nhlGameDate: LocalDate,
    val ukDate: LocalDate,
    val ukTime: LocalTime,
    val awayTeam: TeamInfo,
    val homeTeam: TeamInfo,
    val isMatinee: Boolean,
    val specialEventLabel: String? = null
) {
    val isSpecialEvent: Boolean
        get() = !specialEventLabel.isNullOrBlank()

    fun involvesTeam(teamAbbrev: String): Boolean {
        return awayTeam.abbrev.equals(teamAbbrev, ignoreCase = true) ||
            homeTeam.abbrev.equals(teamAbbrev, ignoreCase = true)
    }

    fun isHomeTeam(teamAbbrev: String): Boolean {
        return homeTeam.abbrev.equals(teamAbbrev, ignoreCase = true)
    }

    fun opponentOf(teamAbbrev: String): TeamInfo {
        return if (isHomeTeam(teamAbbrev)) awayTeam else homeTeam
    }
}

data class UserSettings(
    val favoriteTeamAbbrev: String = "OTT",
    val nextDayWatchHour: Int = 19,
    val nextDayWatchMinute: Int = 0,
    val showExcitementScores: Boolean = true
)
