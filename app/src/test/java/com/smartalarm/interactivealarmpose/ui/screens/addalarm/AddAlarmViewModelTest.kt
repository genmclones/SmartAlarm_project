package com.smartalarm.interactivealarmpose.ui.screens.addalarm

import com.smartalarm.interactivealarmpose.alarm.scheduler.AlarmScheduler
import com.smartalarm.interactivealarmpose.alarm.scheduler.ScheduleResult
import com.smartalarm.interactivealarmpose.data.local.dao.AlarmDao
import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity
import com.smartalarm.interactivealarmpose.data.repository.AlarmRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddAlarmViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var dao: FakeAlarmDao
    private lateinit var viewModel: AddAlarmViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        dao = FakeAlarmDao()
        viewModel = AddAlarmViewModel(AlarmRepository(dao), FakeAlarmScheduler(), alarmId = null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `new alarm defaults to ten repetitions`() {
        assertEquals("10", viewModel.uiState.value.targetRepetitions)
    }

    @Test
    fun `save with out of range repetition target sets error`() {
        viewModel.onTargetRepetitionsChange("101")

        viewModel.saveAlarm()

        assertTrue(viewModel.uiState.value.isTargetError)
        assertTrue(dao.alarms.value.isEmpty())
    }

    @Test
    fun `save maps repetitions to legacy sit up target`() = runTest(dispatcher) {
        viewModel.onTargetRepetitionsChange("15")

        viewModel.saveAlarm()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isTargetError)
        assertTrue(viewModel.uiState.value.saveCompleted)
        assertEquals(15, dao.alarms.value.single().targetSitUp)
    }

    @Test
    fun `save preserves selected system ringtone`() = runTest(dispatcher) {
        viewModel.onRingtoneSelected("content://media/internal/audio/media/9", "Morning Bell")

        viewModel.saveAlarm()
        advanceUntilIdle()

        assertEquals("content://media/internal/audio/media/9", dao.alarms.value.single().ringtoneUri)
        assertEquals("Morning Bell", viewModel.uiState.value.ringtoneTitle)
    }

    @Test
    fun `edit loads legacy sit up target as repetitions`() = runTest(dispatcher) {
        dao.alarms.value = listOf(alarmEntity(id = 7, targetSitUp = 23))

        viewModel = AddAlarmViewModel(AlarmRepository(dao), FakeAlarmScheduler(), alarmId = 7)
        advanceUntilIdle()

        assertEquals("23", viewModel.uiState.value.targetRepetitions)
    }
}

private fun alarmEntity(id: Long, targetSitUp: Int) = AlarmEntity(
    id = id,
    hour = 6,
    minute = 30,
    label = "Morning",
    repeatDays = emptyList(),
    targetSitUp = targetSitUp,
    isVibrationEnabled = true,
    isEnabled = true,
    createdAt = 100,
    updatedAt = 200,
    ringtoneUri = "content://media/internal/audio/media/7",
)

private class FakeAlarmDao : AlarmDao {
    val alarms = MutableStateFlow<List<AlarmEntity>>(emptyList())

    override suspend fun insertAlarm(alarm: AlarmEntity): Long {
        val id = if (alarm.id == 0L) 1L else alarm.id
        alarms.value += alarm.copy(id = id)
        return id
    }

    override suspend fun updateAlarm(alarm: AlarmEntity) {
        alarms.value = alarms.value.map { if (it.id == alarm.id) alarm else it }
    }

    override suspend fun deleteAlarm(alarm: AlarmEntity) {
        alarms.value = alarms.value.filterNot { it.id == alarm.id }
    }

    override suspend fun getAlarmById(alarmId: Long): AlarmEntity? =
        alarms.value.firstOrNull { it.id == alarmId }

    override suspend fun getEnabledAlarms(): List<AlarmEntity> = alarms.value.filter(AlarmEntity::isEnabled)

    override fun observeAllAlarms(): Flow<List<AlarmEntity>> = alarms

    override suspend fun updateAlarmEnabled(alarmId: Long, enabled: Boolean, updatedAt: Long): Int {
        val alarm = getAlarmById(alarmId) ?: return 0
        updateAlarm(alarm.copy(isEnabled = enabled, updatedAt = updatedAt))
        return 1
    }
}


private class FakeAlarmScheduler : AlarmScheduler {
    override fun schedule(alarm: AlarmEntity): ScheduleResult = ScheduleResult.Success(1_000L)
    override fun scheduleTest(alarm: AlarmEntity, delayMillis: Long): ScheduleResult = ScheduleResult.Success(1_000L)
    override fun cancel(alarmId: Long) = Unit
}
