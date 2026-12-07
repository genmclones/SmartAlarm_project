package com.smartalarm.interactivealarmpose.squatjump

import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionResult
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import com.smartalarm.interactivealarmpose.pose.model.PoseLandmarkData
import com.smartalarm.interactivealarmpose.pose.model.PosePerformanceMetrics
import com.smartalarm.interactivealarmpose.squatjump.session.SquatJumpSessionManager
import com.smartalarm.interactivealarmpose.squatjump.side.BodySide
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SquatJumpSessionManagerTest {
    private fun pose(side: BodySide, timestamp: Long): PoseDetectionState {
        val indices = if (side == BodySide.Left) intArrayOf(11, 23, 25) else intArrayOf(12, 24, 26)
        val landmarks = indices.mapIndexed { position, index -> PoseLandmarkData(index, 0f, position.toFloat(), 0f, 1f, 1f) }
        return PoseDetectionState.PoseDetected(PoseDetectionResult(landmarks, emptyList(), 100, 100, false, PosePerformanceMetrics(timestampMs = timestamp)))
    }

    private fun calibrate(manager: SquatJumpSessionManager) {
        repeat(3) { manager.process(evaluation(time = it * 100L), it * 100L) }
    }

    private fun completeCycle(manager: SquatJumpSessionManager, start: Long = 1_000) {
        manager.process(evaluation(legExtension = 95f, bodyY = .62f, time = start), start)
        manager.process(evaluation(legExtension = 130f, bodyY = .55f, time = start + 200), start + 200)
        manager.process(evaluation(legExtension = 160f, bodyY = .50f, time = start + 600), start + 600)
    }

    @Test fun `brief pose loss preserves an in-progress wake up movement`() {
        val manager = SquatJumpSessionManager(2)
        calibrate(manager)
        manager.process(evaluation(legExtension = 135f, bodyY = .50f, time = 1_000), 1_000)

        manager.process(PoseDetectionState.NoPose(), 1_100)
        manager.process(evaluation(legExtension = 155f, bodyY = .50f, time = 1_300), 1_300)

        assertEquals(1, manager.state.value.count)
    }

    @Test fun `pose loss beyond grace period invalidates the movement`() {
        val manager = SquatJumpSessionManager(2)
        calibrate(manager)
        manager.process(evaluation(legExtension = 135f, time = 1_000), 1_000)
        manager.process(PoseDetectionState.NoPose(), 1_100)
        manager.process(PoseDetectionState.NoPose(), 1_900)
        manager.process(evaluation(legExtension = 155f, time = 2_000), 2_000)

        assertEquals(0, manager.state.value.count)
    }

    @Test fun `completed count survives brief pose loss`() {
        val manager = SquatJumpSessionManager(2)
        calibrate(manager)
        completeCycle(manager)
        assertEquals(1, manager.state.value.count)

        manager.process(PoseDetectionState.NoPose(), 2_100)

        assertEquals(1, manager.state.value.count)
        assertEquals(SquatJumpPhase.BodyNotReady, manager.state.value.phase)
    }

    @Test fun `state flow preserves count during body loss and recalibrates after three seconds`() {
        val manager = SquatJumpSessionManager(3)
        manager.process(evaluation(), 0)
        manager.process(evaluation(legExtension = 95f, time = 1_000), 1_000)
        manager.process(PoseDetectionState.NoPose(), 2_000)
        val count = manager.state.value.count
        assertEquals(SquatJumpPhase.BodyNotReady, manager.state.value.phase)
        assertEquals("Tetap di dalam kamera", manager.state.value.guidance)
        manager.process(PoseDetectionState.NoPose(), 5_000)
        assertEquals(count, manager.state.value.count)
        manager.process(pose(BodySide.Left, 5_100), 5_100)
        assertEquals(SquatJumpPhase.Calibrating, manager.state.value.phase)
    }

    @Test fun `side switch requires recalibration`() {
        val manager = SquatJumpSessionManager(2)
        repeat(5) { manager.process(pose(BodySide.Left, it * 100L + 1), it * 100L + 1) }
        assertEquals(SquatJumpPhase.StandingReady, manager.state.value.phase)
        repeat(5) { manager.process(pose(BodySide.Right, 1_100L + it * 100), 1_100L + it * 100) }
        assertEquals(BodySide.Right, manager.state.value.side)
        assertEquals(SquatJumpPhase.Calibrating, manager.state.value.phase)
    }

    @Test fun `target completion is emitted once`() {
        val manager = SquatJumpSessionManager(1)
        repeat(3) { manager.process(evaluation(time = it * 100L), it * 100L) }
        manager.process(evaluation(legExtension = 95f, bodyY = .62f, time = 1_000), 1_000)
        manager.process(evaluation(legExtension = 130f, bodyY = .55f, time = 1_200), 1_200)
        assertTrue(manager.process(evaluation(legExtension = 160f, bodyY = .50f, time = 1_600), 1_600))
        assertEquals("TARGET SELESAI", manager.state.value.guidance)
        assertFalse(manager.process(evaluation(time = 2_000), 2_000))
        assertEquals(1, manager.state.value.count)
    }

    @Test fun `restored count is retained and can complete the target`() {
        val manager = SquatJumpSessionManager(target = 2, initialCount = 1)
        assertEquals(1, manager.state.value.count)
        calibrate(manager)
        completeCycle(manager)
        assertEquals(2, manager.state.value.count)
        assertTrue(manager.state.value.targetCompleted)
    }

    @Test fun `restored final count starts completed`() {
        val manager = SquatJumpSessionManager(target = 2, initialCount = 2)

        assertEquals(2, manager.state.value.count)
        assertTrue(manager.state.value.targetCompleted)
        assertEquals(SquatJumpPhase.TargetCompleted, manager.state.value.phase)
    }
}
