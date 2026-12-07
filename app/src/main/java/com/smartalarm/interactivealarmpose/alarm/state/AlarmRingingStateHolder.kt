package com.smartalarm.interactivealarmpose.alarm.state

import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AlarmRingingStateHolder {
    private val mutableState = MutableStateFlow<AlarmRingingSnapshot?>(null)
    val state: StateFlow<AlarmRingingSnapshot?> = mutableState.asStateFlow()
    fun set(snapshot: AlarmRingingSnapshot) { mutableState.value = snapshot }
    fun clear() { mutableState.value = null }
}
