package com.challenge20h.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.challenge20h.app.Timer20hApplication
import com.challenge20h.app.data.local.ChallengeEntity
import com.challenge20h.app.data.local.ChallengeStatus
import com.challenge20h.app.data.local.SessionLogEntity
import com.challenge20h.app.data.repository.SyncResult
import com.challenge20h.app.service.TimerForegroundService
import com.challenge20h.app.widget.ChallengeWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ChallengeUiState(
    val challenges: List<ChallengeEntity> = emptyList(),
    val activeChallenge: ChallengeEntity? = null,
    val sessions: List<SessionLogEntity> = emptyList(),
    val nowMs: Long = System.currentTimeMillis(),
    val showRemainingMode: Boolean = false,
    val pendingSyncCount: Int = 0,
    val backendUrl: String = "",
    val lastSyncMs: Long? = null,
    val statusBanner: String? = null,
    val exportedBackupJson: String? = null
)

class ChallengeViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as Timer20hApplication).repository

    private val nowMsFlow = MutableStateFlow(System.currentTimeMillis())
    private val showRemainingFlow = MutableStateFlow(false)
    private val statusBannerFlow = MutableStateFlow<String?>(null)
    private val exportedJsonFlow = MutableStateFlow<String?>(null)

    private val coreDataFlow = combine(
        repo.challengesFlow,
        repo.activeChallengeIdFlow,
        repo.sessionsFlow,
        nowMsFlow,
        showRemainingFlow
    ) { challenges, activeId, sessions, nowMs, showRemaining ->
        val active = challenges.firstOrNull { it.id == activeId } ?: challenges.firstOrNull()
        ChallengeUiState(
            challenges = challenges,
            activeChallenge = active,
            sessions = sessions,
            nowMs = nowMs,
            showRemainingMode = showRemaining
        )
    }

    val uiState: StateFlow<ChallengeUiState> = combine(
        coreDataFlow,
        repo.pendingSyncCountFlow,
        repo.backendUrlFlow,
        repo.lastSyncMsFlow,
        combine(statusBannerFlow, exportedJsonFlow) { b, j -> b to j }
    ) { base, pendingCount, backendUrl, lastSyncMs, (banner, exported) ->
        base.copy(
            pendingSyncCount = pendingCount,
            backendUrl = backendUrl,
            lastSyncMs = lastSyncMs,
            statusBanner = banner,
            exportedBackupJson = exported
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChallengeUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureDefaultChallenge()
            if (repo.getRunningChallenge() != null) {
                TimerForegroundService.start(getApplication())
                ChallengeWidgetProvider.requestUpdate(getApplication())
            }
        }
        viewModelScope.launch {
            while (isActive) {
                nowMsFlow.value = System.currentTimeMillis()
                val active = uiState.value.activeChallenge
                if (active != null && active.status == ChallengeStatus.RUNNING) {
                    if (active.currentElapsedMs(nowMsFlow.value) >= active.targetDurationMs) {
                        repo.completeIfFinished(active.id)
                    }
                }
                delay(200L)
            }
        }
    }

    fun toggleDisplayMode() {
        showRemainingFlow.value = !showRemainingFlow.value
    }

    fun startOrPauseActive(note: String = "") {
        val active = uiState.value.activeChallenge ?: return
        viewModelScope.launch {
            if (active.status == ChallengeStatus.RUNNING) {
                repo.pause(active.id, note)
                TimerForegroundService.stop(getApplication())
                ChallengeWidgetProvider.requestUpdate(getApplication())
            } else if (active.status != ChallengeStatus.COMPLETED) {
                repo.startOrResume(active.id)
                TimerForegroundService.start(getApplication())
                ChallengeWidgetProvider.requestUpdate(getApplication())
            }
        }
    }

    fun resetActive() {
        val active = uiState.value.activeChallenge ?: return
        viewModelScope.launch {
            repo.resetChallenge(active.id)
            TimerForegroundService.stop(getApplication())
                ChallengeWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun selectChallenge(id: String) {
        viewModelScope.launch {
            repo.selectChallenge(id)
            ChallengeWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun createChallenge(title: String, category: String) {
        viewModelScope.launch {
            repo.createChallenge(title, category)
            ChallengeWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun deleteChallenge(id: String) {
        viewModelScope.launch {
            repo.deleteChallenge(id)
            repo.ensureDefaultChallenge()
        }
    }

    fun saveBackendUrl(url: String) {
        viewModelScope.launch {
            repo.setBackendUrl(url)
            statusBannerFlow.value = if (url.isBlank()) {
                "Offline-only mode enabled."
            } else {
                "Backend URL saved."
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            statusBannerFlow.value = "Syncing..."
            statusBannerFlow.value = when (val res = repo.syncWithBackend()) {
                is SyncResult.OfflineNoServer -> "No backend URL set. Data stays safely stored offline."
                is SyncResult.Success -> "Synced ${res.syncedCount} local record(s) with server."
                is SyncResult.Failure -> "Offline: ${res.message}"
            }
        }
    }

    fun generateLocalBackup() {
        viewModelScope.launch {
            exportedJsonFlow.value = repo.exportOfflineJsonBackup()
            statusBannerFlow.value = "Offline JSON backup generated."
        }
    }

    fun clearBanner() {
        statusBannerFlow.value = null
    }
}
