package com.smartalarm.interactivealarmpose.data.mapper

import com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity
import com.smartalarm.interactivealarmpose.data.model.AlarmDay
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmMapperTest {
    @Test
    fun `entity round trip preserves alarm data`() {
        val entity = AlarmEntity(
            id = 42,
            hour = 5,
            minute = 30,
            label = "Pagi",
            repeatDays = listOf(1, 5, 7),
            targetSitUp = 20,
            isVibrationEnabled = false,
            isEnabled = true,
            createdAt = 100,
            updatedAt = 200,
            ringtoneUri = "content://media/internal/audio/media/42",
        )

        val uiModel = entity.toUiModel()

        assertEquals(setOf(AlarmDay.MONDAY, AlarmDay.FRIDAY, AlarmDay.SUNDAY), uiModel.repeatDays)
        assertEquals(20, uiModel.targetRepetitions)
        assertEquals("content://media/internal/audio/media/42", uiModel.ringtoneUri)
        assertEquals(entity, uiModel.toEntity())
    }
}

