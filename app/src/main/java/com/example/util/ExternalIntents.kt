package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import com.example.model.GameUiModel
import com.example.model.UK_ZONE_ID
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object ExternalIntents {

    const val DAZN_PACKAGE_NAME: String = "com.dazn"
    const val DAZN_NHL_COMPETITION_URL: String =
        "https://www.dazn.com/en-GB/competition/Competition:1pgs17mufaau7ayep4xtbas9x"

    private val youtubeDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM d yyyy", Locale.US)

    private val ukDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE d MMM, HH:mm z", Locale.UK)

    fun buildDaznSearchQuery(game: GameUiModel): String {
        return "${game.awayTeam.displayCommonName} ${game.homeTeam.displayCommonName}"
    }

    fun buildYoutubeCondensedUrl(game: GameUiModel): String {
        val dateText = game.nhlGameDate.format(youtubeDateFormatter)
        val query =
            "NHL Condensed Game ${game.awayTeam.displayCommonName} vs ${game.homeTeam.displayCommonName} $dateText"
        return "https://www.youtube.com/results?search_query=${encodeQuery(query)}"
    }

    /**
     * Copies a clean DAZN search query to the clipboard, shows a confirmation toast,
     * and launches DAZN via:
     * 1) Direct NHL.TV competition App Link targeted at com.dazn
     * 2) DAZN app launcher intent (getLaunchIntentForPackage)
     * 3) Competition URL in the default browser if DAZN is not installed
     */
    fun openDaznReplay(context: Context, game: GameUiModel): Boolean {
        val query = buildDaznSearchQuery(game)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("DAZN Search", query))

        Toast.makeText(
            context,
            "Copied '$query' — paste in DAZN search",
            Toast.LENGTH_SHORT
        ).show()

        // 1) Try opening the NHL.TV competition page directly inside the DAZN app
        val daznCompetitionAppIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse(DAZN_NHL_COMPETITION_URL)
        ).apply {
            setPackage(DAZN_PACKAGE_NAME)
        }
        if (startActivitySafely(context, daznCompetitionAppIntent)) {
            return true
        }

        // 2) Fall back to launching the installed DAZN app home screen
        val daznLaunchIntent = context.packageManager.getLaunchIntentForPackage(DAZN_PACKAGE_NAME)
        if (daznLaunchIntent != null && startActivitySafely(context, daznLaunchIntent)) {
            return true
        }

        // 3) Fall back to opening the DAZN NHL.TV competition URL in the default browser
        return openUrlSafely(context, DAZN_NHL_COMPETITION_URL)
    }

    fun openYoutubeHighlights(context: Context, game: GameUiModel): Boolean {
        return openUrlSafely(context, buildYoutubeCondensedUrl(game))
    }

    fun buildYoutubePressersUrl(game: GameUiModel): String {
        val dateText = game.nhlGameDate.format(youtubeDateFormatter)
        val query =
            "${game.awayTeam.displayCommonName} ${game.homeTeam.displayCommonName} post game interview $dateText"
        return "https://www.youtube.com/results?search_query=${encodeQuery(query)}"
    }

    fun buildRedditPostGameUrl(game: GameUiModel): String {
        val dateText = game.nhlGameDate.format(youtubeDateFormatter)
        val query =
            "Post Game Thread ${game.awayTeam.displayCommonName} ${game.homeTeam.displayCommonName} $dateText"
        return "https://www.reddit.com/search/?q=${encodeQuery(query)}&sort=new"
    }

    fun openYoutubePressers(context: Context, game: GameUiModel): Boolean {
        return openUrlSafely(context, buildYoutubePressersUrl(game))
    }

    fun openRedditPostGameThread(context: Context, game: GameUiModel): Boolean {
        return openUrlSafely(context, buildRedditPostGameUrl(game))
    }

    /**
     * Opens the system calendar insert screen for watching the game live at exact UK puck-drop
     * (duration 2.5 hours). No Calendar permissions or OAuth needed.
     */
    fun scheduleWatchLive(context: Context, game: GameUiModel): Boolean {
        val startMillis = game.startTimeUtc.toEpochMilli()
        val endMillis = game.startTimeUtc.plus(Duration.ofMinutes(150)).toEpochMilli()
        val ukStartFormatted = game.startTimeUtc.atZone(UK_ZONE_ID).format(ukDateTimeFormatter)

        val description = buildString {
            appendLine("Spoiler-free NHL live puck-drop reminder from PuckSync.")
            appendLine("UK Start: $ukStartFormatted")
            appendLine()
            appendLine("DAZN UK (NHL.TV):")
            appendLine(DAZN_NHL_COMPETITION_URL)
            appendLine("DAZN Search: ${buildDaznSearchQuery(game)}")
            appendLine()
            appendLine("YouTube Condensed Game:")
            appendLine(buildYoutubeCondensedUrl(game))
        }

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(
                CalendarContract.Events.TITLE,
                "NHL Live: ${game.awayTeam.displayCommonName} @ ${game.homeTeam.displayCommonName}"
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
        }

        return startActivitySafely(context, intent)
    }

    /**
     * Opens the system calendar insert screen for a spoiler-free next-day replay
     * at the user's preferred Europe/London watch time (duration 90 minutes).
     */
    fun scheduleWatchNextDay(
        context: Context,
        game: GameUiModel,
        watchHour: Int,
        watchMinute: Int
    ): Boolean {
        val replayStart = computeNextDayWatchStart(game, watchHour, watchMinute)
        val startMillis = replayStart.toInstant().toEpochMilli()
        val endMillis = replayStart.plusMinutes(90).toInstant().toEpochMilli()

        val description = buildString {
            appendLine("Spoiler-Free Next-Day Replay Reminder (PuckSync)")
            appendLine()
            appendLine("DAZN UK (NHL.TV):")
            appendLine(DAZN_NHL_COMPETITION_URL)
            appendLine("DAZN Search: ${buildDaznSearchQuery(game)}")
            appendLine()
            appendLine("YouTube Condensed Highlights:")
            appendLine(buildYoutubeCondensedUrl(game))
        }

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(
                CalendarContract.Events.TITLE,
                "NHL Replay: ${game.awayTeam.displayCommonName} @ ${game.homeTeam.displayCommonName} (Spoiler-Free)"
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
        }

        return startActivitySafely(context, intent)
    }

    /**
     * Computes the next-day UK watch slot for a game:
     * - Starts on the calendar day following the NHL game date at the user's preferred UK watch time.
     * - Ensures at least 4 hours after puck drop so replays are available on DAZN/YouTube.
     */
    internal fun computeNextDayWatchStart(
        game: GameUiModel,
        watchHour: Int,
        watchMinute: Int
    ): ZonedDateTime {
        val preferredTime = LocalTime.of(watchHour.coerceIn(0, 23), watchMinute.coerceIn(0, 59))
        var targetDate = game.nhlGameDate.plusDays(1)
        var candidate = ZonedDateTime.of(targetDate, preferredTime, UK_ZONE_ID)
        val earliestReplayReady = game.startTimeUtc.plus(Duration.ofHours(4))

        if (candidate.toInstant().isBefore(earliestReplayReady)) {
            targetDate = targetDate.plusDays(1)
            candidate = ZonedDateTime.of(targetDate, preferredTime, UK_ZONE_ID)
        }
        return candidate
    }

    private fun openUrlSafely(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        return startActivitySafely(context, intent)
    }

    private fun startActivitySafely(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun encodeQuery(value: String): String {
        return URLEncoder.encode(value, StandardCharsets.UTF_8.name())
    }
}
