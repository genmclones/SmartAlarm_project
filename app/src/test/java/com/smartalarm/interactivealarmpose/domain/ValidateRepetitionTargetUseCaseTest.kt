package com.smartalarm.interactivealarmpose.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidateRepetitionTargetUseCaseTest {
    private val validate = ValidateRepetitionTargetUseCase()

    @Test
    fun `accepts repetition targets from one through one hundred`() {
        assertTrue(validate("1"))
        assertTrue(validate("50"))
        assertTrue(validate("100"))
    }

    @Test
    fun `rejects empty non numeric and out of range repetition targets`() {
        assertFalse(validate(""))
        assertFalse(validate("abc"))
        assertFalse(validate("0"))
        assertFalse(validate("101"))
        assertFalse(validate("-1"))
    }
}
