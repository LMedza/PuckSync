package com.example.util

import com.example.model.GameStatus
import com.example.model.GameUiModel
import com.example.model.UK_ZONE_ID
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure staleness evaluator for PuckSync's smart foreground auto-refresh.
 *
 * Refreshes on app resume only when:
 * 1) A daily 06:00 Europe/London cutoff has passed since the last successful sync
 *    (catching overnight North American NHL games that finished while the app stayed in memory), OR
 * 2) A tracked non-final game is at least 2h 45m past puck drop (catching finished UK matinees),
 *    throttled by a 15-minute cooldown in case a game runs into overtime or delay, OR
 * 3) No successful sync has completed yet and the brief offline retry cooldown has elapsed.
 */
object RefreshPolicy {

    private val DAILY_CUTOFF_TIME: LocalTime = LocalTime.of(6, 0)
    internal val GAME_LIKELY_FINISHED_DURATION: Duration = Duration.ofMinutes(165)
    internal val GAME_COMPLETION_COOLDOWN: Duration = Duration.ofMinutes(15)
    internal val FAILURE_RETRY_COOLDOWN: Duration = Duration.ofMinutes(2)

    /**
     * Returns the most recent 06:00 boundary in [zoneId] (Europe/London by default)
     * that is at or before [now], automatically accounting for UK GMT/BST transitions.
     */
    fun latestDailyCutoff(
        now: Instant,
        zoneId: ZoneId = UK_ZONE_ID
    ): Instant {
        val nowLocal = now.atZone(zoneId)
        val todayCutoff = nowLocal.toLocalDate()
            .atTime(DAILY_CUTOFF_TIME)
            .atZone(zoneId)
            .toInstant()
        return if (!now.isBefore(todayCutoff)) {
            todayCutoff
        } else {
            nowLocal.toLocalDate()
                .minusDays(1)
                .atTime(DAILY_CUTOFF_TIME)
                .atZone(zoneId)
                .toInstant()
        }
    }

    fun shouldRefreshSchedule(
        now: Instant,
        lastSuccessUtc: Instant?,
        lastAttemptUtc: Instant?,
        trackedGames: List<GameUiModel>,
        zoneId: ZoneId = UK_ZONE_ID
    ): Boolean {
        val elapsedSinceAttempt = lastAttemptUtc?.let { Duration.between(it, now) }

        // 1) Initial load hasn't succeeded yet (e.g., opened offline earlier)
        if (lastSuccessUtc == null) {
            return elapsedSinceAttempt == null || elapsedSinceAttempt >= FAILURE_RETRY_COOLDOWN
        }

        // 2) Daily 06:00 UK morning cutoff crossed since last successful sync
        val dailyCutoff = latestDailyCutoff(now, zoneId)
        if (lastSuccessUtc.isBefore(dailyCutoff)) {
            val attemptedSinceCutoff = lastAttemptUtc != null && !lastAttemptUtc.isBefore(dailyCutoff)
            return !attemptedSinceCutoff ||
                elapsedSinceAttempt == null ||
                elapsedSinceAttempt >= FAILURE_RETRY_COOLDOWN
        }

        // 3) Any non-final game has likely finished (>= 2h 45m after puck drop)
        val hasLikelyFinishedGame = trackedGames.any { game ->
            game.status != GameStatus.REPLAY_READY &&
                !now.isBefore(game.startTimeUtc.plus(GAME_LIKELY_FINISHED_DURATION))
        }
        if (hasLikelyFinishedGame) {
            return elapsedSinceAttempt == null || elapsedSinceAttempt >= GAME_COMPLETION_COOLDOWN
        }

        return false
    }
}
