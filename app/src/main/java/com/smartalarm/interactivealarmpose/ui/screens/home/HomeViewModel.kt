package com.smartalarm.interactivealarmpose.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartalarm.interactivealarmpose.alarm.permission.FullScreenIntentPermissionManager
import com.smartalarm.interactivealarmpose.alarm.scheduler.AlarmPermissionManager
import com.smartalarm.interactivealarmpose.alarm.scheduler.AlarmScheduler
import com.smartalarm.interactivealarmpose.alarm.scheduler.AlarmTimeCalculator
import com.smartalarm.interactivealarmpose.alarm.scheduler.ScheduleResult
import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity
import com.smartalarm.interactivealarmpose.data.mapper.toEntity
import com.smartalarm.interactivealarmpose.data.mapper.toUiModel
import com.smartalarm.interactivealarmpose.data.model.AlarmUiModel
import com.smartalarm.interactivealarmpose.data.repository.AlarmRepository
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data object Empty : HomeUiState
    data class Success(val alarms: List<AlarmUiModel>) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

data class AlarmPermissionState(
    val canScheduleExactAlarms: Boolean,
    val hasNotificationPermission: Boolean,
    val canUseFullScreenIntent: Boolean,
)

data class NextAlarmInfo(val alarm: AlarmUiModel, val triggerAtMillis: Long)

class HomeViewModel(
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val permissionManager: AlarmPermissionManager,
    private val fullScreenPermissionManager: FullScreenIntentPermissionManager,
) : ViewModel() {
    private val alarms = repository.observeAllAlarms()

    val uiState: StateFlow<HomeUiState> = alarms
        .map { entities ->
            if (entities.isEmpty()) HomeUiState.Empty else HomeUiState.Success(entities.map { it.toUiModel() })
        }
        .catch { emit(HomeUiState.Error(it.message ?: "Gagal memuat alarm.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    private val _permissionState = MutableStateFlow(currentPermissionState())
    val permissionState: StateFlow<AlarmPermissionState> = _permissionState

    val nextAlarm: StateFlow<NextAlarmInfo?> = combine(alarms, _permissionState) { entities, permissions ->
        if (!permissions.canScheduleExactAlarms) return@combine null
        val now = ZonedDateTime.now()
        entities.asSequence()
            .filter { it.isEnabled }
            .mapNotNull { entity ->
                AlarmTimeCalculator.calculateNextTrigger(entity.hour, entity.minute, entity.repeatDays, now)
                    ?.let { NextAlarmInfo(entity.toUiModel(), it.toInstant().toEpochMilli()) }
            }
            .minByOrNull(NextAlarmInfo::triggerAtMillis)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _operationError = MutableStateFlow<String?>(null)
    val operationError: StateFlow<String?> = _operationError

    fun refreshPermissions() {
        val previous = _permissionState.value
        val current = currentPermissionState()
        _permissionState.value = current
        if (!previous.canScheduleExactAlarms && current.canScheduleExactAlarms) {
            viewModelScope.launch { repository.getEnabledAlarms().forEach(scheduler::schedule) }
        }
    }

    fun setAlarmEnabled(alarmId: Long, enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                val alarm = repository.getAlarmById(alarmId) ?: error("Alarm tidak ditemukan.")
                if (!enabled) {
                    scheduler.cancel(alarmId)
                    repository.setAlarmEnabled(alarmId, false)
                } else {
                    when (val result = scheduler.schedule(alarm.copy(isEnabled = true))) {
                        is ScheduleResult.Success -> repository.setAlarmEnabled(alarmId, true)
                        else -> error(result.userMessage())
                    }
                }
            }.onFailure { _operationError.value = it.message ?: "Gagal mengubah status alarm." }
        }
    }

    fun deleteAlarm(alarm: AlarmUiModel) {
        viewModelScope.launch {
            runCatching {
                scheduler.cancel(alarm.id)
                repository.deleteAlarm(alarm.toEntity())
            }.onFailure { _operationError.value = it.message ?: "Gagal menghapus alarm." }
        }
    }

    fun scheduleDebugTest() {
        viewModelScope.launch {
            val now = ZonedDateTime.now()
            val alarm = repository.getEnabledAlarms().firstOrNull() ?: AlarmEntity(
                id = DEBUG_ALARM_ID,
                hour = now.hour,
                minute = now.minute,
                label = "Uji Alarm",
                repeatDays = emptyList(),
                targetSitUp = 5,
                isVibrationEnabled = true,
                isEnabled = true,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            )
            val result = scheduler.scheduleTest(alarm)
            if (result !is ScheduleResult.Success) _operationError.value = result.userMessage()
        }
    }

    fun clearOperationError() { _operationError.value = null }

    private fun currentPermissionState() = AlarmPermissionState(
        permissionManager.canScheduleExactAlarms(),
        permissionManager.hasNotificationPermission(),
        fullScreenPermissionManager.canUseFullScreenIntent(),
    )

    private companion object {
        const val DEBUG_ALARM_ID = 9_000_001L
    }

    class Factory(
        private val repository: AlarmRepository,
        private val scheduler: AlarmScheduler,
        private val permissionManager: AlarmPermissionManager,
        private val fullScreenPermissionManager: FullScreenIntentPermissionManager,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HomeViewModel(repository, scheduler, permissionManager, fullScreenPermissionManager) as T
    }
}

private fun ScheduleResult.userMessage(): String = when (this) {
    is ScheduleResult.Success -> "Alarm dijadwalkan."
    ScheduleResult.ExactAlarmPermissionRequired -> "Izin alarm presisi diperlukan."
    ScheduleResult.InvalidSchedule -> "Jadwal alarm tidak valid."
    is ScheduleResult.Failure -> message
}



