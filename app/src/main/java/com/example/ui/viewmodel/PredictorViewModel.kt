package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.EngineSoundPlayer
import com.example.data.model.HistoryFilter
import com.example.data.model.PredictionSize
import com.example.data.model.SettledPrediction
import com.example.data.model.StatsPeriod
import com.example.data.remote.WinGoDrawItem
import com.example.data.repository.PredictorRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PredictorUiState(
    val currentPeriod: String? = null,
    val lastProcessedPeriod: String? = null,
    val currentPrediction: PredictionSize? = null,
    val currentNumbers: List<Int> = emptyList(),
    val currentLevel: Int = 1,
    val predictionRevealed: Boolean = false,
    val isEngineRunning: Boolean = false,
    val syncNote: String = "SYNCING WITH ORIGINAL ENGINE...",
    val lastSyncTime: String = "WAITING",
    val responseTimeMs: Long? = null,
    val winsCount: Int = 0,
    val lossCount: Int = 0,
    val currentStreak: Int = 0,
    val settledHistory: List<SettledPrediction> = emptyList(),
    val activeFilter: HistoryFilter = HistoryFilter.ALL,
    val statsPeriod: StatsPeriod = StatsPeriod.DAYS_7,
    val notificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val toastMessage: String? = null
) {
    val accuracyPercent: Int?
        get() {
            val total = winsCount + lossCount
            return if (total > 0) ((winsCount * 100.0) / total).toInt() else null
        }

    val filteredHistory: List<SettledPrediction>
        get() = when (activeFilter) {
            HistoryFilter.ALL -> settledHistory
            HistoryFilter.WINS -> settledHistory.filter { it.isWin }
            HistoryFilter.LOSSES -> settledHistory.filter { !it.isWin }
        }
}

class PredictorViewModel(
    private val repository: PredictorRepository = PredictorRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PredictorUiState())
    val uiState: StateFlow<PredictorUiState> = _uiState.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        startPollingLoop()
    }

    private fun startPollingLoop() {
        viewModelScope.launch {
            while (isActive) {
                fetchOnce()
                delay(3000L)
            }
        }
    }

    private suspend fun fetchOnce() {
        val started = System.currentTimeMillis()
        val result = repository.fetchHistory()
        val elapsed = System.currentTimeMillis() - started

        result.onFailure {
            _uiState.update {
                it.copy(syncNote = "HISTORY CONNECTION WAITING")
            }
            return
        }

        val list = result.getOrThrow()
        val latest = list.first()
        val nextPeriod = repository.nextPeriodFrom(latest.issueNumber)
        val nowStr = "LIVE / ${timeFormat.format(Date())}"

        _uiState.update { state ->
            if (state.lastProcessedPeriod != latest.issueNumber) {
                val settledState = settlePreviousIfMatching(state, latest)
                val base = repository.calculateBasePrediction(list)
                val nextPred = if (settledState.currentLevel == 2 && settledState.currentPrediction != null) {
                    if (settledState.currentPrediction == PredictionSize.BIG) PredictionSize.SMALL else PredictionSize.BIG
                } else {
                    base
                }
                val numbers = repository.generateNumbers(nextPred)
                settledState.copy(
                    currentPrediction = nextPred,
                    currentNumbers = numbers,
                    currentPeriod = nextPeriod,
                    lastProcessedPeriod = latest.issueNumber,
                    predictionRevealed = false,
                    syncNote = "NEW PERIOD READY · PRESS RUN PREDICTION",
                    lastSyncTime = nowStr,
                    responseTimeMs = elapsed
                )
            } else {
                state.copy(
                    lastSyncTime = nowStr,
                    responseTimeMs = elapsed
                )
            }
        }
    }

    private fun settlePreviousIfMatching(state: PredictorUiState, latest: WinGoDrawItem): PredictorUiState {
        val prevPred = state.currentPrediction ?: return state
        val prevTargetPeriod = state.currentPeriod ?: return state
        if (state.lastProcessedPeriod == null || latest.issueNumber != prevTargetPeriod) return state
        if (state.settledHistory.any { it.period == latest.issueNumber }) return state

        val actualNum = latest.number.toIntOrNull() ?: 0
        val actualSize = if (actualNum >= 5) PredictionSize.BIG else PredictionSize.SMALL
        val isJackpot = state.currentNumbers.contains(actualNum)
        val isWin = prevPred == actualSize || isJackpot

        val row = SettledPrediction(
            period = latest.issueNumber,
            prediction = prevPred,
            number = actualNum,
            isWin = isWin,
            level = state.currentLevel,
            isJackpot = isJackpot
        )

        val nextWins = if (isWin) state.winsCount + 1 else state.winsCount
        val nextLoss = if (isWin) state.lossCount else state.lossCount + 1
        val nextStreak = if (isWin) state.currentStreak + 1 else 0
        val nextLevel = if (isWin) 1 else if (state.currentLevel == 1) 2 else 1

        return state.copy(
            settledHistory = listOf(row) + state.settledHistory,
            winsCount = nextWins,
            lossCount = nextLoss,
            currentStreak = nextStreak,
            currentLevel = nextLevel
        )
    }

    fun runPrediction() {
        val current = _uiState.value
        if (current.currentPrediction == null) {
            showToast("Original history is still syncing")
            return
        }
        if (current.isEngineRunning) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isEngineRunning = true,
                    syncNote = "ANALYZING ORIGINAL WEIGHTED HISTORY..."
                )
            }
            if (_uiState.value.soundEnabled) {
                launch { EngineSoundPlayer.playEngineRev() }
            }
            delay(1200L)
            _uiState.update {
                it.copy(
                    isEngineRunning = false,
                    predictionRevealed = true,
                    syncNote = "PREDICTION READY · ${timeFormat.format(Date())}"
                )
            }
        }
    }

    fun getFormattedCopyText(): String? {
        val state = _uiState.value
        val period = state.currentPeriod ?: return null
        val pred = state.currentPrediction ?: return null
        if (!state.predictionRevealed) return null
        return repository.formatCopyPrediction(period, pred, state.currentNumbers)
    }

    fun setFilter(filter: HistoryFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun cycleStatsPeriod() {
        val entries = StatsPeriod.entries
        _uiState.update { state ->
            val next = entries[(entries.indexOf(state.statsPeriod) + 1) % entries.size]
            state.copy(statsPeriod = next)
        }
    }

    fun toggleNotifications() {
        _uiState.update { it.copy(notificationsEnabled = !it.notificationsEnabled) }
    }

    fun toggleSound() {
        _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun resetSessionStats() {
        _uiState.update {
            it.copy(
                winsCount = 0,
                lossCount = 0,
                currentStreak = 0,
                settledHistory = emptyList(),
                toastMessage = "Local session stats cleared"
            )
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }
}
