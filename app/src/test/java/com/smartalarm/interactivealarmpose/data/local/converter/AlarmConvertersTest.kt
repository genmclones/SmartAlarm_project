package com.smartalarm.interactivealarmpose.data.local.converter

import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmConvertersTest {
    private val converters = AlarmConverters()

    @Test
    fun `repeat days round trip is sorted and unique`() {
        val encoded = converters.fromRepeatDays(listOf(7, 1, 3, 1, 9))

        assertEquals("1,3,7", encoded)
        assertEquals(listOf(1, 3, 7), converters.toRepeatDays(encoded))
    }

    @Test
    fun `invalid stored values are ignored`() {
        assertEquals(listOf(2, 5), converters.toRepeatDays("2,broken,8,5"))
    }
}

