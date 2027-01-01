package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.ExcitementBreakdown
import com.example.model.ExcitementResult
import com.example.model.UserSettings
import org.json.JSONObject

class PreferencesManager(context: Context) {

    private val settingsPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_SETTINGS, Context.MODE_PRIVATE)

    private val scoreCachePrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_SCORE_CACHE, Context.MODE_PRIVATE)

    private val vaultCachePrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_VAULT_CACHE, Context.MODE_PRIVATE)

    init {
        migrateLegacyScoreCache()
    }

    private fun migrateLegacyScoreCache() {
        val legacyKeys = scoreCachePrefs.all.keys.filter { key ->
            key.startsWith(LEGACY_SCORE_KEY_PREFIX) && !key.startsWith(SCORE_KEY_PREFIX)
        }
        if (legacyKeys.isNotEmpty()) {
            val editor = scoreCachePrefs.edit()
            legacyKeys.forEach { editor.remove(it) }
            editor.apply()
        }
    }

    fun loadSettings(): UserSettings {
        return UserSettings(
            favoriteTeamAbbrev = settingsPrefs.getString(KEY_FAVORITE_TEAM, DEFAULT_TEAM)
                ?: DEFAULT_TEAM,
            nextDayWatchHour = settingsPrefs.getInt(KEY_WATCH_HOUR, DEFAULT_WATCH_HOUR)
                .coerceIn(0, 23),
            nextDayWatchMinute = settingsPrefs.getInt(KEY_WATCH_MINUTE, DEFAULT_WATCH_MINUTE)
                .coerceIn(0, 59),
            showExcitementScores = settingsPrefs.getBoolean(KEY_SHOW_EXCITEMENT, true)
        )
    }

    fun setFavoriteTeam(teamAbbrev: String) {
        settingsPrefs.edit().putString(KEY_FAVORITE_TEAM, teamAbbrev.uppercase()).apply()
    }

    fun setNextDayWatchTime(hour: Int, minute: Int) {
        settingsPrefs.edit()
            .putInt(KEY_WATCH_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_WATCH_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    fun setShowExcitementScores(show: Boolean) {
        settingsPrefs.edit().putBoolean(KEY_SHOW_EXCITEMENT, show).apply()
    }

    fun loadWatchedGameIds(): Set<Long> {
        val raw = settingsPrefs.getStringSet(KEY_WATCHED_GAMES, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun setGameWatched(gameId: Long, watched: Boolean): Set<Long> {
        val updated = loadWatchedGameIds().toMutableSet()
        if (watched) {
            updated.add(gameId)
        } else {
            updated.remove(gameId)
        }
        settingsPrefs.edit()
            .putStringSet(KEY_WATCHED_GAMES, updated.map { it.toString() }.toSet())
            .apply()
        return updated
    }

    fun getCachedExcitementScore(gameId: Long): ExcitementResult? {
        val raw = scoreCachePrefs.getString(scoreKey(gameId), null) ?: return null
        return decodeExcitementResult(raw)
    }

    fun saveCachedExcitementScore(gameId: Long, result: ExcitementResult) {
        scoreCachePrefs.edit()
            .putString(scoreKey(gameId), encodeExcitementResult(result))
            .apply()
    }

    fun getAllCachedScores(): Map<Long, ExcitementResult> {
        val result = mutableMapOf<Long, ExcitementResult>()
        for ((key, value) in scoreCachePrefs.all) {
            if (key.startsWith(SCORE_KEY_PREFIX) && value is String) {
                val gameId = key.removePrefix(SCORE_KEY_PREFIX).toLongOrNull() ?: continue
                val decoded = decodeExcitementResult(value) ?: continue
                result[gameId] = decoded
            }
        }
        return result
    }

    fun getCachedScoreCount(): Int =
        scoreCachePrefs.all.keys.count { it.startsWith(SCORE_KEY_PREFIX) }

    private fun encodeExcitementResult(result: ExcitementResult): String {
        val obj = JSONObject().put("score", result.score)
        result.breakdown?.let { b ->
            obj.put("closeness", b.closeness)
            obj.put("drama", b.drama)
            obj.put("pace", b.pace)
            obj.put("shots", b.shotsComponent)
            obj.put("hits", b.hitsComponent)
            obj.put("penalties", b.penaltiesComponent)
            obj.put("eventBonus", b.specialEventBonus)
            obj.put("standoutBonus", b.standoutBonus)
            obj.put("skaterMilestone", b.hasSkaterMilestone)
            obj.put("goalieShowcase", b.hasGoalieShowcase)
        }
        return obj.toString()
    }

    private fun decodeExcitementResult(raw: String): ExcitementResult? {
        return runCatching {
            val obj = JSONObject(raw)
            val score = obj.optDouble("score", -1.0)
            if (score < 1.0) return null
            val breakdown = if (obj.has("closeness") && obj.has("drama") && obj.has("pace")) {
                ExcitementBreakdown(
                    closeness = obj.optDouble("closeness", 0.0),
                    drama = obj.optDouble("drama", 0.0),
                    pace = obj.optDouble("pace", 0.0),
                    shotsComponent = obj.optDouble("shots", 0.0),
                    hitsComponent = obj.optDouble("hits", 0.0),
                    penaltiesComponent = obj.optDouble("penalties", 0.0),
                    specialEventBonus = obj.optDouble("eventBonus", 0.0),
                    standoutBonus = obj.optDouble("standoutBonus", 0.0),
                    hasSkaterMilestone = obj.optBoolean("skaterMilestone", false),
                    hasGoalieShowcase = obj.optBoolean("goalieShowcase", false)
                )
            } else {
                null
            }
            ExcitementResult.fromScore(score, breakdown = breakdown)
        }.getOrNull()
    }

    fun getCachedVaultJson(gameId: Long): String? {
        return vaultCachePrefs.getString(vaultKey(gameId), null)
            ?.takeIf { it.isNotBlank() }
    }

    fun saveCachedVaultJson(gameId: Long, rawJson: String) {
        vaultCachePrefs.edit()
            .putString(vaultKey(gameId), rawJson)
            .apply()
    }

    fun getCachedVaultCount(): Int = vaultCachePrefs.all.size

    fun clearScoreCache() {
        scoreCachePrefs.edit().clear().apply()
        vaultCachePrefs.edit().clear().apply()
    }

    private fun scoreKey(gameId: Long): String = "$SCORE_KEY_PREFIX$gameId"

    private fun vaultKey(gameId: Long): String = "$VAULT_KEY_PREFIX$gameId"

    companion object {
        private const val PREFS_SETTINGS = "puckshift_settings"
        private const val PREFS_SCORE_CACHE = "puckshift_score_cache"
        private const val PREFS_VAULT_CACHE = "puckshift_vault_cache"
        private const val KEY_FAVORITE_TEAM = "favorite_team_abbrev"
        private const val KEY_WATCH_HOUR = "next_day_watch_hour"
        private const val KEY_WATCH_MINUTE = "next_day_watch_minute"
        private const val KEY_SHOW_EXCITEMENT = "show_excitement_scores"
        private const val KEY_WATCHED_GAMES = "watched_game_ids"
        private const val LEGACY_SCORE_KEY_PREFIX = "score_"
        private const val SCORE_KEY_PREFIX = "score_v6_"
        private const val VAULT_KEY_PREFIX = "vault_"
        private const val DEFAULT_TEAM = "OTT"
        private const val DEFAULT_WATCH_HOUR = 19
        private const val DEFAULT_WATCH_MINUTE = 0
    }
}
