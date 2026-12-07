package com.smartalarm.interactivealarmpose.ui.screens.addalarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartalarm.interactivealarmpose.alarm.scheduler.AlarmScheduler
import com.smartalarm.interactivealarmpose.alarm.scheduler.ScheduleResult
import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity
import com.smartalarm.interactivealarmpose.data.mapper.toUiModel
import com.smartalarm.interactivealarmpose.data.model.AlarmDay
import com.smartalarm.interactivealarmpose.data.repository.AlarmRepository
import com.smartalarm.interactivealarmpose.domain.ValidateRepetitionTargetUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddAlarmUiState(
    val alarmId: Long? = null,
    val hour: Int = 6,
    val minute: Int = 0,
    val label: String = "",
    val targetRepetitions: String = "10",
    val selectedDays: Set<AlarmDay> = emptySet(),
    val isVibrationEnabled: Boolean = true,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String = "Nada alarm default",
    val isEnabled: Boolean = true,
    val createdAt: Long = 0,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isTargetError: Boolean = false,
    val errorMessage: String? = null,
    val saveCompleted: Boolean = false,
) {
    val isEditMode: Boolean get() = alarmId != null
}

class AddAlarmViewModel(
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val alarmId: Long?,
    private val validateRepetitionTarget: ValidateRepetitionTargetUseCase = ValidateRepetitionTargetUseCase(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(AddAlarmUiState(alarmId = alarmId))
    val uiState: StateFlow<AddAlarmUiState> = _uiState.asStateFlow()

    init {
        if (alarmId != null) loadAlarm(alarmId)
    }

    fun decreaseHour() = updateHour(_uiState.value.hour - 1)
    fun increaseHour() = updateHour(_uiState.value.hour + 1)
    fun decreaseMinute() = updateMinute(_uiState.value.minute - 1)
    fun increaseMinute() = updateMinute(_uiState.value.minute + 1)
    fun onLabelChange(label: String) = _uiState.update { it.copy(label = label) }

    fun onTargetRepetitionsChange(target: String) {
        if (target.all(Char::isDigit) && target.length <= 3) {
            _uiState.update { it.copy(targetRepetitions = target, isTargetError = false) }
        }
    }

    fun onDayToggle(day: AlarmDay) = _uiState.update { state ->
        state.copy(selectedDays = if (day in state.selectedDays) state.selectedDays - day else state.selectedDays + day)
    }

    fun onVibrationChange(enabled: Boolean) = _uiState.update { it.copy(isVibrationEnabled = enabled) }
    fun onRingtoneSelected(uri: String?, title: String) =
        _uiState.update { it.copy(ringtoneUri = uri, ringtoneTitle = title) }
    fun clearError() = _uiState.update { it.copy(errorMessage = null) }

    fun saveAlarm() {
        val state = _uiState.value
        if (state.isSaving) return
        if (!validateRepetitionTarget(state.targetRepetitions)) {
            _uiState.update { it.copy(isTargetError = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val now = System.currentTimeMillis()
            val disabledEntity = AlarmEntity(
                id = state.alarmId ?: 0,
                hour = state.hour,
                minute = state.minute,
                label = state.label.trim().ifEmpty { "Alarm" },
                repeatDays = state.selectedDays.map { it.ordinal + 1 }.sorted(),
                targetSitUp = state.targetRepetitions.toInt(),
                isVibrationEnabled = state.isVibrationEnabled,
                isEnabled = false,
                createdAt = state.createdAt.takeIf { it > 0 } ?: now,
                updatedAt = now,
                ringtoneUri = state.ringtoneUri,
            )
            runCatching {
                if (state.isEditMode) scheduler.cancel(disabledEntity.id)
                val stableId = if (state.isEditMode) {
                    repository.updateAlarm(disabledEntity)
                    disabledEntity.id
                } else {
                    repository.insertAlarm(disabledEntity)
                }
                _uiState.update { it.copy(alarmId = stableId) }
                val savedAlarm = disabledEntity.copy(id = stableId)
                if (!state.isEnabled) return@runCatching savedAlarm
                when (val result = scheduler.schedule(savedAlarm.copy(isEnabled = true))) {
                    is ScheduleResult.Success -> savedAlarm.copy(isEnabled = true).also { repository.updateAlarm(it) }
                    else -> error(result.userMessage())
                }
            }.onSuccess {
                _uiState.update { it.copy(alarmId = it.alarmId ?: state.alarmId, isSaving = false, saveCompleted = true) }
            }.onFailure { error ->
                val persistedId = if (state.isEditMode) state.alarmId else null
                _uiState.update {
                    it.copy(
                        alarmId = persistedId ?: it.alarmId,
                        isEnabled = false,
                        isSaving = false,
                        errorMessage = error.message ?: "Gagal menyimpan alarm.",
                    )
                }
            }
        }
    }

    private fun loadAlarm(id: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.getAlarmById(id) ?: error("Alarm tidak ditemukan.") }
                .onSuccess { entity ->
                    val alarm = entity.toUiModel()
                    _uiState.value = AddAlarmUiState(
                        alarmId = alarm.id,
                        hour = alarm.hour,
                        minute = alarm.minute,
                        label = alarm.label,
                        targetRepetitions = alarm.targetRepetitions.toString(),
                        selectedDays = alarm.repeatDays,
                        isVibrationEnabled = alarm.isVibrationEnabled,
                        isEnabled = alarm.isEnabled,
                        createdAt = alarm.createdAt,
                        ringtoneUri = alarm.ringtoneUri,
                        ringtoneTitle = if (alarm.ringtoneUri == null) "Nada alarm default" else "Nada alarm dipilih",
                    )
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message ?: "Gagal memuat alarm.") }
                }
        }
    }

    private fun updateHour(hour: Int) = _uiState.update { it.copy(hour = hour.mod(24)) }
    private fun updateMinute(minute: Int) = _uiState.update { it.copy(minute = minute.mod(60)) }

    class Factory(
        private val repository: AlarmRepository,
        private val scheduler: AlarmScheduler,
        private val alarmId: Long?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AddAlarmViewModel(repository, scheduler, alarmId) as T
    }
}

private fun ScheduleResult.userMessage(): String = when (this) {
    is ScheduleResult.Success -> "Alarm dijadwalkan."
    ScheduleResult.ExactAlarmPermissionRequired -> "Izin alarm presisi diperlukan. Alarm disimpan dalam keadaan nonaktif."
    ScheduleResult.InvalidSchedule -> "Jadwal alarm tidak valid."
    is ScheduleResult.Failure -> message
}

