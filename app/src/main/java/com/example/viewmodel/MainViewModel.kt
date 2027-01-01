package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.NhlRepository
import com.example.data.PreferencesManager
import com.example.model.AppTab
import com.example.model.DashboardTeamFilter
import com.example.model.DashboardWindow
import com.example.model.ExcitementResult
import com.example.model.ExcitementState
import com.example.model.GameStatus
import com.example.model.GameUiModel
import com.example.model.SpoilerVaultUiState
import com.example.model.TeamScheduleFilter
import com.example.model.UK_ZONE_ID
import com.example.model.UserSettings
import com.example.ui.components.ExcitementBreakdownSelection
import com.example.util.RefreshPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

data class DayGameGroup(
    val date: LocalDate,
    val games: List<GameUiModel>
)

data class PuckShiftUiState(
    val currentTab: AppTab = AppTab.DASHBOARD,
    val dashboardWindow: DashboardWindow = DashboardWindow.LAST_7_DAYS,
    val dashboardTeamFilter: DashboardTeamFilter = DashboardTeamFilter.ALL_GAMES,
    val dashboardMatineesOnly: Boolean = false,
    val teamScheduleFilter: TeamScheduleFilter = TeamScheduleFilter.ALL_UPCOMING,
    val settings: UserSettings = UserSettings(),
    val watchedGameIds: Set<Long> = emptySet(),
    val excitementByGameId: Map<Long, ExcitementState> = emptyMap(),
    val cachedScoreCount: Int = 0,
    val cachedVaultCount: Int = 0,
    val spoilerVaultState: SpoilerVaultUiState = SpoilerVaultUiState.Closed,
    val selectedExcitementBreakdown: ExcitementBreakdownSelection? = null,
    val rollingGames: List<GameUiModel> = emptyList(),
    val isDashboardLoading: Boolean = true,
    val isDashboardRefreshing: Boolean = false,
    val dashboardError: String? = null,
    val teamScheduleGames: List<GameUiModel> = emptyList(),
    val isTeamScheduleLoading: Boolean = true,
    val isTeamScheduleRefreshing: Boolean = false,
    val teamScheduleError: String? = null
) {
    val dashboardGroups: List<DayGameGroup>
        get() {
            val fav = settings.favoriteTeamAbbrev
            val todayUk = LocalDate.now(UK_ZONE_ID)
            val maxNextDate = todayUk.plusDays(14)

            val combinedGames = LinkedHashMap<Long, GameUiModel>()
            rollingGames.forEach { combinedGames[it.id] = it }
            if (dashboardWindow == DashboardWindow.NEXT_7_DAYS) {
                teamScheduleGames.forEach { game ->
                    val inNext14 = (!game.ukDate.isBefore(todayUk) && !game.ukDate.isAfter(maxNextDate)) ||
                        (!game.nhlGameDate.isBefore(todayUk) && !game.nhlGameDate.isAfter(maxNextDate))
                    if (inNext14 && !combinedGames.containsKey(game.id)) {
                        combinedGames[game.id] = game
                    }
                }
            }

            val byWindow = when (dashboardWindow) {
                DashboardWindow.LAST_7_DAYS -> combinedGames.values.filter {
                    it.status == GameStatus.REPLAY_READY
                }
                DashboardWindow.NEXT_7_DAYS -> combinedGames.values.filter {
                    it.status != GameStatus.REPLAY_READY
                }
            }
            val teamFiltered = when (dashboardTeamFilter) {
                DashboardTeamFilter.ALL_GAMES -> byWindow
                DashboardTeamFilter.MY_TEAM_ONLY -> byWindow.filter { it.involvesTeam(fav) }
            }
            val filtered = if (dashboardWindow == DashboardWindow.NEXT_7_DAYS && dashboardMatineesOnly) {
                teamFiltered.filter { it.isMatinee }
            } else {
                teamFiltered
            }

            val grouped = filtered.groupBy { it.ukDate }
            val sortedDates = when (dashboardWindow) {
                DashboardWindow.LAST_7_DAYS -> grouped.keys.sortedDescending()
                DashboardWindow.NEXT_7_DAYS -> grouped.keys.sorted()
            }

            return sortedDates.map { date ->
                val dayGames = grouped.getValue(date).sortedWith(
                    compareByDescending<GameUiModel> { it.involvesTeam(fav) }
                        .thenBy { it.startTimeUtc }
                )
                DayGameGroup(date = date, games = dayGames)
            }
        }

    val filteredTeamSchedule: List<GameUiModel>
        get() {
            val currentMonth = YearMonth.now(UK_ZONE_ID)
            return when (teamScheduleFilter) {
                TeamScheduleFilter.ALL_UPCOMING -> teamScheduleGames
                TeamScheduleFilter.THIS_MONTH -> teamScheduleGames.filter {
                    YearMonth.from(it.ukDate) == currentMonth
                }
                TeamScheduleFilter.MATINEES_ONLY -> teamScheduleGames.filter { it.isMatinee }
            }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesManager = PreferencesManager(application.applicationContext)
    private val repository = NhlRepository(preferencesManager)

    private val _uiState = MutableStateFlow(PuckShiftUiState())
    val uiState: StateFlow<PuckShiftUiState> = _uiState.asStateFlow()

    private var lastDashboardRefreshUtc: Instant? = null
    private var lastDashboardAttemptUtc: Instant? = null
    private var lastTeamScheduleRefreshUtc: Instant? = null
    private var lastTeamScheduleAttemptUtc: Instant? = null

    init {
        val savedSettings = preferencesManager.loadSettings()
        val watchedIds = preferencesManager.loadWatchedGameIds()
        val cachedScores = preferencesManager.getAllCachedScores()
            .mapValues { (_, result) -> ExcitementState.Ready(result) }

        _uiState.update {
            it.copy(
                settings = savedSettings,
                watchedGameIds = watchedIds,
                excitementByGameId = cachedScores,
                cachedScoreCount = cachedScores.size,
                cachedVaultCount = preferencesManager.getCachedVaultCount()
            )
        }

        refreshDashboard(isPullRefresh = false)
        refreshTeamSchedule(teamAbbrev = savedSettings.favoriteTeamAbbrev, isPullRefresh = false)
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun selectDashboardWindow(window: DashboardWindow) {
        _uiState.update { it.copy(dashboardWindow = window) }
    }

    fun selectDashboardTeamFilter(filter: DashboardTeamFilter) {
        _uiState.update { it.copy(dashboardTeamFilter = filter) }
    }

    fun toggleDashboardMatineesOnly() {
        _uiState.update { it.copy(dashboardMatineesOnly = !it.dashboardMatineesOnly) }
    }

    fun selectTeamScheduleFilter(filter: TeamScheduleFilter) {
        _uiState.update { it.copy(teamScheduleFilter = filter) }
    }

    /**
     * Called when the app returns to the foreground (ON_RESUME).
     * Automatically refreshes Slate and/or My Team only when stale past the 06:00 UK cutoff
     * or when a tracked non-final game has likely finished (with cooldown protection).
     */
    fun onAppForegrounded(now: Instant = Instant.now()) {
        val state = _uiState.value

        if (!state.isDashboardLoading && !state.isDashboardRefreshing) {
            val shouldRefreshDashboard = RefreshPolicy.shouldRefreshSchedule(
                now = now,
                lastSuccessUtc = lastDashboardRefreshUtc,
                lastAttemptUtc = lastDashboardAttemptUtc,
                trackedGames = state.rollingGames
            )
            if (shouldRefreshDashboard) {
                refreshDashboard(isPullRefresh = state.rollingGames.isNotEmpty())
            }
        }

        if (!state.isTeamScheduleLoading && !state.isTeamScheduleRefreshing) {
            val shouldRefreshTeam = RefreshPolicy.shouldRefreshSchedule(
                now = now,
                lastSuccessUtc = lastTeamScheduleRefreshUtc,
                lastAttemptUtc = lastTeamScheduleAttemptUtc,
                trackedGames = state.teamScheduleGames
            )
            if (shouldRefreshTeam) {
                refreshTeamSchedule(
                    teamAbbrev = state.settings.favoriteTeamAbbrev,
                    isPullRefresh = state.teamScheduleGames.isNotEmpty()
                )
            }
        }
    }

    fun refreshDashboard(isPullRefresh: Boolean = true) {
        lastDashboardAttemptUtc = Instant.now()
        _uiState.update {
            it.copy(
                isDashboardLoading = !isPullRefresh && it.rollingGames.isEmpty(),
                isDashboardRefreshing = isPullRefresh,
                dashboardError = null
            )
        }
        viewModelScope.launch {
            try {
                val games = repository.fetchRolling14DaySchedule()
                lastDashboardRefreshUtc = Instant.now()
                _uiState.update {
                    it.copy(
                        rollingGames = games,
                        isDashboardLoading = false,
                        isDashboardRefreshing = false,
                        dashboardError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDashboardLoading = false,
                        isDashboardRefreshing = false,
                        dashboardError = e.message ?: "Unable to reach NHL API"
                    )
                }
            }
        }
    }

    fun refreshTeamSchedule(
        teamAbbrev: String = _uiState.value.settings.favoriteTeamAbbrev,
        isPullRefresh: Boolean = true
    ) {
        lastTeamScheduleAttemptUtc = Instant.now()
        _uiState.update {
            it.copy(
                isTeamScheduleLoading = !isPullRefresh && it.teamScheduleGames.isEmpty(),
                isTeamScheduleRefreshing = isPullRefresh,
                teamScheduleError = null
            )
        }
        viewModelScope.launch {
            try {
                val games = repository.fetchTeamSeasonSchedule(teamAbbrev)
                lastTeamScheduleRefreshUtc = Instant.now()
                _uiState.update {
                    it.copy(
                        teamScheduleGames = games,
                        isTeamScheduleLoading = false,
                        isTeamScheduleRefreshing = false,
                        teamScheduleError = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isTeamScheduleLoading = false,
                        isTeamScheduleRefreshing = false,
                        teamScheduleError = e.message ?: "Unable to load team schedule"
                    )
                }
            }
        }
    }

    /**
     * Lazily requests the Blind Excitement Score for a completed game card when it becomes visible.
     * Cached completed scores are never re-fetched; concurrent calls are bounded by the repository semaphore.
     */
    fun requestExcitementScore(gameId: Long) {
        val state = _uiState.value
        if (!state.settings.showExcitementScores) return

        val existing = state.excitementByGameId[gameId]
        if (existing is ExcitementState.Ready || existing is ExcitementState.Loading) return

        _uiState.update { current ->
            current.copy(
                excitementByGameId = current.excitementByGameId + (gameId to ExcitementState.Loading)
            )
        }

        val isSpecialEventHint = state.rollingGames.firstOrNull { it.id == gameId }?.isSpecialEvent
            ?: state.teamScheduleGames.firstOrNull { it.id == gameId }?.isSpecialEvent
            ?: false

        viewModelScope.launch {
            val result = repository.getOrCalculateExcitementScore(
                gameId = gameId,
                isSpecialEventHint = isSpecialEventHint
            )
            val newState = if (result != null) {
                ExcitementState.Ready(result)
            } else {
                ExcitementState.Unavailable
            }
            _uiState.update { current ->
                current.copy(
                    excitementByGameId = current.excitementByGameId + (gameId to newState),
                    cachedScoreCount = preferencesManager.getCachedScoreCount()
                )
            }
        }
    }

    /**
     * Toggles the watched flag for [gameId] and returns `true` if the game is now marked Watched.
     * Unmarking a game immediately closes its Spoiler Vault if it was open.
     */
    fun toggleWatched(gameId: Long): Boolean {
        val nowWatched = !_uiState.value.watchedGameIds.contains(gameId)
        val updated = preferencesManager.setGameWatched(gameId, nowWatched)
        _uiState.update { current ->
            val currentVault = current.spoilerVaultState
            val shouldCloseVault = !nowWatched && when (currentVault) {
                is SpoilerVaultUiState.Loading -> currentVault.game.id == gameId
                is SpoilerVaultUiState.Error -> currentVault.game.id == gameId
                is SpoilerVaultUiState.Loaded -> currentVault.game.id == gameId
                SpoilerVaultUiState.Closed -> false
            }
            current.copy(
                watchedGameIds = updated,
                spoilerVaultState = if (shouldCloseVault) SpoilerVaultUiState.Closed else currentVault
            )
        }
        return nowWatched
    }

    /**
     * Opens the Spoiler Vault for [game]. Strictly guarded so unwatched or incomplete games
     * can never trigger a vault fetch or leak post-game data into UI state.
     */
    fun openSpoilerVault(game: GameUiModel) {
        if (game.status != GameStatus.REPLAY_READY) return
        if (!_uiState.value.watchedGameIds.contains(game.id)) return

        _uiState.update { it.copy(spoilerVaultState = SpoilerVaultUiState.Loading(game)) }

        viewModelScope.launch {
            try {
                val vaultData = repository.fetchSpoilerVault(game.id)
                _uiState.update { current ->
                    // Ensure user didn't close the sheet or unwatch the game while loading
                    val stillLoadingThisGame =
                        (current.spoilerVaultState as? SpoilerVaultUiState.Loading)?.game?.id == game.id
                    if (!stillLoadingThisGame || !current.watchedGameIds.contains(game.id)) {
                        current.copy(cachedVaultCount = preferencesManager.getCachedVaultCount())
                    } else {
                        current.copy(
                            spoilerVaultState = SpoilerVaultUiState.Loaded(game, vaultData),
                            cachedVaultCount = preferencesManager.getCachedVaultCount()
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update { current ->
                    val stillLoadingThisGame =
                        (current.spoilerVaultState as? SpoilerVaultUiState.Loading)?.game?.id == game.id
                    if (!stillLoadingThisGame) {
                        current
                    } else {
                        current.copy(
                            spoilerVaultState = SpoilerVaultUiState.Error(
                                game = game,
                                message = e.message ?: "Unable to load post-game breakdown"
                            )
                        )
                    }
                }
            }
        }
    }

    fun closeSpoilerVault() {
        _uiState.update { it.copy(spoilerVaultState = SpoilerVaultUiState.Closed) }
    }

    fun openExcitementBreakdown(game: GameUiModel, result: ExcitementResult) {
        _uiState.update { current ->
            current.copy(
                selectedExcitementBreakdown = ExcitementBreakdownSelection(
                    game = game,
                    result = result,
                    isFavoriteTeamGame = game.involvesTeam(current.settings.favoriteTeamAbbrev)
                )
            )
        }
    }

    fun closeExcitementBreakdown() {
        _uiState.update { it.copy(selectedExcitementBreakdown = null) }
    }

    fun updateFavoriteTeam(teamAbbrev: String) {
        val code = teamAbbrev.uppercase()
        if (code == _uiState.value.settings.favoriteTeamAbbrev) return
        preferencesManager.setFavoriteTeam(code)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(favoriteTeamAbbrev = code),
                teamScheduleGames = emptyList(),
                isTeamScheduleLoading = true
            )
        }
        refreshTeamSchedule(teamAbbrev = code, isPullRefresh = false)
    }

    fun updateNextDayWatchTime(hour: Int, minute: Int) {
        preferencesManager.setNextDayWatchTime(hour, minute)
        _uiState.update {
            it.copy(
                settings = it.settings.copy(
                    nextDayWatchHour = hour.coerceIn(0, 23),
                    nextDayWatchMinute = minute.coerceIn(0, 59)
                )
            )
        }
    }

    fun updateShowExcitementScores(show: Boolean) {
        preferencesManager.setShowExcitementScores(show)
        _uiState.update {
            it.copy(settings = it.settings.copy(showExcitementScores = show))
        }
    }

    fun clearScoreCache() {
        preferencesManager.clearScoreCache()
        _uiState.update {
            it.copy(
                excitementByGameId = emptyMap(),
                cachedScoreCount = 0,
                cachedVaultCount = 0
            )
        }
    }
}
