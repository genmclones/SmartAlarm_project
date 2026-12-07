package com.smartalarm.interactivealarmpose.squatjump

import com.smartalarm.interactivealarmpose.squatjump.angle.AngleCalculator
import com.smartalarm.interactivealarmpose.squatjump.config.SquatJumpDetectionConfig
import com.smartalarm.interactivealarmpose.squatjump.feature.BodyPoint
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpPhase
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SquatJumpBaselineTest {

    private fun calibrated(machine: SquatJumpStateMachine, start: Long = 0) {
        repeat(3) { machine.process(evaluation(knee = 170f, time = start + it * 100L)) }
        assertEquals(SquatJumpPhase.StandingReady, machine.phase)
    }

    private fun developedCalibrated(machine: SquatJumpStateMachine, start: Long = 0) {
        repeat(3) {
            machine.process(evaluation(legExtension = 170f, hip = 165f, time = start + it * 100L))
        }
        assertEquals(SquatJumpPhase.StandingReady, machine.phase)
    }

    // ── PriorStudyBaseline menggunakan HKA; SmartAlarmDeveloped menggunakan legExtensionAngle ──

    @Test
    fun `priorStudyBaseline uses knee angle HKA as primary feature`() {
        assertTrue(SquatJumpDetectionConfig.priorStudyBaseline.useKneeAngle)
    }

    @Test
    fun `smartAlarmDeveloped uses legExtensionAngle not HKA`() {
        assertFalse(SquatJumpDetectionConfig.smartAlarmDeveloped.useKneeAngle)
    }

    @Test
    fun `baseline rejects frame without knee angle when ankle unavailable`() {
        val baseline = SquatJumpStateMachine(config = SquatJumpDetectionConfig.priorStudyBaseline)
        assertFalse(baseline.process(evaluation(knee = null, time = 100)))
        assertEquals("Data pose tidak valid.", baseline.rejectionReason)
    }

    @Test
    fun `developed accepts frame without knee angle when ankle unavailable`() {
        val developed = SquatJumpStateMachine(config = SquatJumpDetectionConfig.smartAlarmDeveloped)
        val result = developed.process(evaluation(legExtension = 170f, hip = 165f, knee = null, time = 100))
        assertTrue("developed should accept frame without ankle", result || developed.phase != SquatJumpPhase.BodyNotReady)
        assertEquals(SquatJumpPhase.Calibrating, developed.phase)
    }

    @Test
    fun `HKA computed from hip knee ankle with knee as vertex`() {
        assertEquals(180f, AngleCalculator.angleDegrees(
            BodyPoint(0f, 0f), BodyPoint(0f, 1f), BodyPoint(0f, 2f))!!, .01f)
    }

    @Test
    fun `HKA drops when knee is bent`() {
        val angle = AngleCalculator.angleDegrees(
            BodyPoint(0f, 1f), BodyPoint(1f, 0f), BodyPoint(2f, 1f))!!
        assertEquals(90f, angle, 1f)
    }

    // ── Threshold 140° berlaku pada kedua profil ──

    @Test
    fun `standing when HKA 140 or above on both profiles`() {
        for (cfg in listOf(SquatJumpDetectionConfig.priorStudyBaseline, SquatJumpDetectionConfig.smartAlarmDeveloped)) {
            assertEquals(140f, cfg.standingKneeAngle, 0.01f)
            assertEquals(140f, cfg.squatKneeAngle, 0.01f)
            assertEquals(140f, cfg.recoveryKneeAngle, 0.01f)
        }
    }

    @Test
    fun `standingLegExtension 140 or above on smartAlarmDeveloped`() {
        val cfg = SquatJumpDetectionConfig.smartAlarmDeveloped
        assertEquals(140f, cfg.standingLegExtensionAngle, 0.01f)
        assertEquals(140f, cfg.squatEnterAngle, 0.01f)
        assertEquals(140f, cfg.recoveryLegExtensionAngle, 0.01f)
    }

    // ── Baseline: standing >= 140°, down < 140°, recovery >= 140° ──

    @Test
    fun `baseline calibrates when HKA 140 or above`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.priorStudyBaseline)
        calibrated(machine)
    }

    @Test
    fun `baseline enters squat when HKA drops below 140`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.priorStudyBaseline)
        calibrated(machine)
        machine.process(evaluation(knee = 139.9f, time = 1_000))
        assertEquals(SquatJumpPhase.SquatDown, machine.phase)
        machine.process(evaluation(knee = 120f, time = 1_200))
        assertEquals(SquatJumpPhase.SquatDown, machine.phase)
    }

    @Test
    fun `baseline recovery at HKA 140 or above completes valid cycle`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.priorStudyBaseline)
        calibrated(machine)
        machine.process(evaluation(knee = 110f, time = 1_000))
        val counted = machine.process(evaluation(knee = 140f, time = 1_600))
        assertTrue("baseline should count when HKA recovers to 140", counted)
        assertEquals(1, machine.count)
    }

    @Test
    fun `baseline does not enter squat at exact 140`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.priorStudyBaseline)
        calibrated(machine)
        machine.process(evaluation(knee = 140f, time = 1_000))
        assertEquals("HKA exactly 140 should remain standing, not enter squat",
            SquatJumpPhase.StandingReady, machine.phase)
    }

    @Test
    fun `baseline does not count without descent`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.priorStudyBaseline)
        calibrated(machine)
        machine.process(evaluation(knee = 150f, time = 1_000))
        assertEquals(SquatJumpPhase.StandingReady, machine.phase)
        assertEquals(0, machine.count)
    }

    // ── Perbedaan baseline vs developed: validasi tambahan ──

    @Test
    fun `developed requires hip angle for calibration unlike baseline`() {
        // Baseline calibrates without hip angle (standingHipAngle = 0)
        val baseline = SquatJumpStateMachine(config = SquatJumpDetectionConfig.priorStudyBaseline)
        repeat(3) { baseline.process(evaluation(knee = 170f, hip = 30f, time = it * 100L)) }
        assertEquals(SquatJumpPhase.StandingReady, baseline.phase)

        // Developed requires hip >= 140 during calibration
        val developed = SquatJumpStateMachine(config = SquatJumpDetectionConfig.smartAlarmDeveloped)
        repeat(10) { developed.process(evaluation(legExtension = 170f, hip = 130f, time = it * 100L)) }
        assertEquals("Developed should not calibrate when hip < 140",
            SquatJumpPhase.Calibrating, developed.phase)
    }

    @Test
    fun `developed applies 15 degree amplitude guard unlike baseline`() {
        // Baseline: amplitude 0 → any depth passes
        val baseline = SquatJumpStateMachine(config = SquatJumpDetectionConfig.priorStudyBaseline)
        calibrated(baseline)
        baseline.process(evaluation(knee = 138f, time = 1_000))
        val baseCounted = baseline.process(evaluation(knee = 170f, time = 1_600))
        assertTrue("Baseline should count even shallow squat", baseCounted)
        assertEquals(1, baseline.count)

        // Developed: requires amplitude >= 15 via legExtensionAngle
        val developed = SquatJumpStateMachine(config = SquatJumpDetectionConfig.smartAlarmDeveloped)
        // Kalibrasi ulang pada legExtension 150 agar baselineAngle = 150
        // squat ke 139 memberi amplitude 11 < 15
        developed.resetReadiness()
        repeat(3) { developed.process(evaluation(legExtension = 150f, hip = 165f, time = 3000L + it * 100L)) }
        assertEquals(SquatJumpPhase.StandingReady, developed.phase)
        developed.process(evaluation(legExtension = 139f, hip = 165f, time = 4_000))
        assertEquals(SquatJumpPhase.SquatDown, developed.phase)
        val devCounted = developed.process(evaluation(legExtension = 150f, hip = 165f, time = 4_600))
        assertFalse("Developed should reject squat with amplitude 11° < 15°", devCounted)
        assertEquals(0, developed.count)
    }

    // ── SmartAlarm Developed: dapat diproses tanpa ankle ──

    @Test
    fun `developed calibrates and enters squat without ankle via legExtensionAngle`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.smartAlarmDeveloped)
        // Kalibrasi dengan legExtensionAngle, tanpa kneeAngle (null)
        repeat(3) {
            machine.process(evaluation(legExtension = 170f, hip = 165f, knee = null, time = it * 100L))
        }
        assertEquals(SquatJumpPhase.StandingReady, machine.phase)

        // Masuk squat: legExtension < 140
        machine.process(evaluation(legExtension = 120f, hip = 165f, knee = null, time = 1_000))
        assertEquals(SquatJumpPhase.SquatDown, machine.phase)
    }

    @Test
    fun `developed recovers and counts without ankle via legExtensionAngle`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.smartAlarmDeveloped)
        developedCalibrated(machine)
        machine.process(evaluation(legExtension = 110f, hip = 165f, knee = null, time = 1_000))
        val counted = machine.process(evaluation(legExtension = 170f, hip = 165f, knee = null, time = 1_600))
        assertTrue("developed should count recovery without ankle", counted)
        assertEquals(1, machine.count)
    }

    @Test
    fun `developed rejects frame with invalid legExtension even without ankle`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.smartAlarmDeveloped)
        val result = machine.process(evaluation(legExtension = Float.NaN, hip = 165f, knee = null, time = 100))
        assertFalse("developed should reject NaN legExtension", result)
        assertEquals("Data pose tidak valid.", machine.rejectionReason)
    }

    @Test
    fun `developed rejects frame with low hip angle even with valid legExtension`() {
        val machine = SquatJumpStateMachine(config = SquatJumpDetectionConfig.smartAlarmDeveloped)
        repeat(3) {
            machine.process(evaluation(legExtension = 170f, hip = 130f, knee = null, time = it * 100L))
        }
        assertEquals("Developed should not calibrate with hip < 140",
            SquatJumpPhase.Calibrating, machine.phase)
    }

    // ── Production default ──

    @Test
    fun `developed is production default`() {
        assertNull(SquatJumpDetectionConfig.debugOverride)
        val default = SquatJumpDetectionConfig.debugOverride ?: SquatJumpDetectionConfig.smartAlarmDeveloped
        assertFalse("production default should use legExtensionAngle", default.useKneeAngle)
        assertEquals("SmartAlarm Developed", default.profileName)
        assertEquals(140f, default.standingHipAngle, 0.01f)
        assertEquals(15f, default.minimumSquatAmplitude, 0.01f)
    }

    @Test
    fun `debug override works and resets`() {
        SquatJumpDetectionConfig.debugOverride = SquatJumpDetectionConfig.priorStudyBaseline
        try {
            assertTrue(SquatJumpDetectionConfig.debugOverride!!.useKneeAngle)
            assertEquals(0f, SquatJumpDetectionConfig.debugOverride!!.minimumKneeAmplitude, 0.01f)
        } finally {
            SquatJumpDetectionConfig.debugOverride = null
        }
        assertNull(SquatJumpDetectionConfig.debugOverride)
    }

    // ── Profile integrity ──

    @Test
    fun `prior study baseline profile uses Figueiredo knee thresholds`() {
        val config = SquatJumpDetectionConfig.priorStudyBaseline
        assertEquals(140f, config.standingKneeAngle, 0.01f)
        assertEquals(140f, config.squatKneeAngle, 0.01f)
        assertEquals(140f, config.recoveryKneeAngle, 0.01f)
        assertEquals(0f, config.minimumKneeAmplitude, 0.01f)
        assertEquals(0f, config.standingHipAngle, 0.01f)
        assertTrue(config.useKneeAngle)
        assertEquals("Figueiredo (2024) Prior Study Baseline", config.profileName)
    }

    @Test
    fun `smartAlarmDeveloped profile uses legExtensionAngle with hip angle and amplitude guard`() {
        val config = SquatJumpDetectionConfig.smartAlarmDeveloped
        assertFalse("developed should use legExtensionAngle", config.useKneeAngle)
        assertEquals(140f, config.standingLegExtensionAngle, 0.01f)
        assertEquals(140f, config.standingHipAngle, 0.01f)
        assertEquals(15f, config.minimumSquatAmplitude, 0.01f)
    }
}