package com.example.model

/**
 * Isolated post-game breakdown data for the Spoiler Vault.
 * Kept strictly separate from [GameUiModel] and only fetched/parsed after a user marks a game Watched
 * and explicitly opens the Vault.
 */
data class PeriodLineScore(
    val label: String,
    val awayGoals: Int,
    val homeGoals: Int
)

data class ThreeStarItem(
    val starNumber: Int,
    val playerName: String,
    val teamAbbrev: String,
    val position: String,
    val statLine: String
)

data class VaultGoalEvent(
    val timeInPeriod: String,
    val teamAbbrev: String,
    val scorerName: String,
    val assistsText: String,
    val situationTag: String?
)

data class VaultPeriodScoring(
    val periodTitle: String,
    val goals: List<VaultGoalEvent>
)

data class SpoilerVaultData(
    val gameId: Long,
    val awayAbbrev: String,
    val homeAbbrev: String,
    val awayScore: Int,
    val homeScore: Int,
    val awaySog: Int,
    val homeSog: Int,
    val finalBadge: String,
    val periodScores: List<PeriodLineScore>,
    val threeStars: List<ThreeStarItem>,
    val scoringByPeriod: List<VaultPeriodScoring>
)

sealed interface SpoilerVaultUiState {
    data object Closed : SpoilerVaultUiState
    data class Loading(val game: GameUiModel) : SpoilerVaultUiState
    data class Error(val game: GameUiModel, val message: String) : SpoilerVaultUiState
    data class Loaded(val game: GameUiModel, val data: SpoilerVaultData) : SpoilerVaultUiState
}
