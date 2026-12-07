package com.smartalarm.interactivealarmpose.squatjump

import com.smartalarm.interactivealarmpose.squatjump.config.SquatJumpDetectionConfig
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpPhase
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SquatJumpStateMachineTest {
    private fun calibrated(machine: SquatJumpStateMachine, start: Long = 0) {
        repeat(3) { machine.process(evaluation(time = start + it * 100L)) }
        assertEquals(SquatJumpPhase.StandingReady, machine.phase)
    }

    private fun validCycle(machine: SquatJumpStateMachine, start: Long = 1_000): Boolean {
        machine.process(evaluation(legExtension = 95f, hip = 100f, bodyY = .62f, time = start))
        machine.process(evaluation(legExtension = 130f, hip = 140f, bodyY = .55f, time = start + 200))
        return machine.process(evaluation(legExtension = 160f, hip = 160f, bodyY = .50f, time = start + 600))
    }

    @Test fun `default config contains specified thresholds`() {
        assertEquals(SquatJumpDetectionConfig(
            calibrationFrames = 3,
            standingLegExtensionAngle = 140f,
            standingHipAngle = 140f,
            squatEnterAngle = 140f,
            squatExitAngle = 140f,
            minimumSquatAmplitude = 15f,
            minimumBodyDescent = 0f,
            recoveryLegExtensionAngle = 140f,
            recoveryStableFrames = 1,
            minimumRepDurationMs = 300,
            maximumRepDurationMs = 10_000,
            smoothingAlpha = .5f,
        ), SquatJumpDetectionConfig())
    }

    @Test fun `pilot baseline freezes evaluation thresholds`() {
        val baseline = SquatJumpDetectionConfig.pilotBaseline
        assertEquals(140f, baseline.standingLegExtensionAngle)
        assertEquals(140f, baseline.standingHipAngle)
        assertEquals(140f, baseline.squatExitAngle)
        assertEquals(15f, baseline.minimumSquatAmplitude)
        assertEquals(140f, baseline.recoveryLegExtensionAngle)
        assertEquals(300L, baseline.minimumRepDurationMs)
        assertEquals(10_000L, baseline.maximumRepDurationMs)
        assertEquals(.5f, baseline.smoothingAlpha)
    }

    @Test fun `standing deep squat and stable standing counts once`() {
        val machine = SquatJumpStateMachine()
        calibrated(machine)
        assertTrue(validCycle(machine))
        assertEquals(1, machine.count)
        assertEquals(SquatJumpPhase.StandingReady, machine.phase)
        assertFalse(machine.process(evaluation(legExtension = 165f, time = 2_100)))
        assertEquals(1, machine.count)
    }

    @Test fun `regular squat does not require a jump or landing`() {
        val machine = SquatJumpStateMachine()
        calibrated(machine)
        machine.process(evaluation(legExtension = 95f, bodyY = .62f, time = 1_000))
        assertTrue(machine.process(evaluation(legExtension = 160f, bodyY = .50f, time = 1_600)))
        assertEquals(1, machine.count)
    }

    @Test fun `straight knee with folded torso is not stable standing recovery`() {
        val machine = SquatJumpStateMachine()
        calibrated(machine)
        machine.process(evaluation(legExtension = 95f, hip = 95f, bodyY = .62f, time = 1_000))

        repeat(3) {
            assertFalse(machine.process(evaluation(legExtension = 165f, hip = 120f, bodyY = .50f, time = 1_600 + it * 100L)))
        }

        assertEquals(0, machine.count)
        assertEquals(SquatJumpPhase.SquatDown, machine.phase)
    }

    @Test fun `light wake up movement counts without deep squat`() {
        val machine = SquatJumpStateMachine()
        calibrated(machine)
        machine.process(evaluation(legExtension = 135f, bodyY = .50f, time = 1_000))
        assertTrue(machine.process(evaluation(legExtension = 155f, bodyY = .50f, time = 1_300)))
        assertEquals(1, machine.count)
    }

    @Test fun `tiny bend and standing still do not count`() {
        val machine = SquatJumpStateMachine()
        calibrated(machine)
        machine.process(evaluation(legExtension = 155f, time = 1_000))
        machine.process(evaluation(legExtension = 165f, time = 1_400))
        machine.process(evaluation(legExtension = 170f, time = 1_800))
        assertEquals(0, machine.count)
    }

    @Test fun `invalid duration and nonfinite frames do not count`() {
        val machine = SquatJumpStateMachine()
        calibrated(machine)
        machine.process(evaluation(legExtension = 95f, bodyY = .62f, time = 500))
        assertFalse(machine.process(evaluation(legExtension = 160f, bodyY = .50f, time = 700)))
        assertEquals("Ulangi gerakan dengan lebih tenang.", machine.rejectionReason)
        val phase = machine.phase
        assertFalse(machine.process(evaluation(legExtension = Float.NaN, time = 2_000)))
        assertEquals(phase, machine.phase)
        assertEquals("Data pose tidak valid.", machine.rejectionReason)
    }

    @Test fun `reset readiness preserves count and requires calibration again`() {
        val machine = SquatJumpStateMachine()
        calibrated(machine)
        validCycle(machine)
        machine.resetReadiness()
        assertEquals(1, machine.count)
        assertEquals(SquatJumpPhase.Calibrating, machine.phase)
        repeat(2) { machine.process(evaluation(time = 3_000 + it * 100L)) }
        assertEquals(SquatJumpPhase.Calibrating, machine.phase)
    }
}
