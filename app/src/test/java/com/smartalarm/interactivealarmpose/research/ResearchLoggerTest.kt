package com.smartalarm.interactivealarmpose.research

import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionResult
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import com.smartalarm.interactivealarmpose.pose.model.PoseLandmarkData
import com.smartalarm.interactivealarmpose.pose.model.PosePerformanceMetrics
import com.smartalarm.interactivealarmpose.squatjump.feature.BodyPoint
import com.smartalarm.interactivealarmpose.squatjump.feature.SquatJumpFrameEvaluation
import com.smartalarm.interactivealarmpose.squatjump.session.SquatJumpCounterState
import com.smartalarm.interactivealarmpose.squatjump.side.BodySide
import com.smartalarm.interactivealarmpose.squatjump.state.SquatJumpPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResearchLoggerTest {

    private fun mockPoseState(fps: Float = 30f, latencyMs: Long = 45L): PoseDetectionState {
        val metrics = PosePerformanceMetrics(
            inferenceLatencyMs = latencyMs,
            analysisFps = fps,
            timestampMs = System.currentTimeMillis(),
        )
        val landmark = PoseLandmarkData(index = 0, x = 0f, y = 0f, z = 0f, visibility = 1f, presence = 1f)
        val result = PoseDetectionResult(
            landmarks = listOf(landmark),
            worldLandmarks = emptyList(),
            imageWidth = 640,
            imageHeight = 480,
            mirrored = false,
            metrics = metrics,
        )
        return PoseDetectionState.PoseDetected(result)
    }

    private fun mockSessionState(
        phase: SquatJumpPhase,
        count: Int = 0,
        legExtension: Float? = null,
        hip: Float? = null,
        knee: Float? = null,
        rejection: String? = null,
    ): SquatJumpCounterState {
        val feature = if (legExtension != null || knee != null) {
            SquatJumpFrameEvaluation(
                side = BodySide.Left,
                legExtensionAngle = legExtension ?: 170f,
                hipAngle = hip ?: 160f,
                bodyY = 0.5f,
                verticalVelocity = 0f,
                bodyScale = 1f,
                timestampMs = System.currentTimeMillis(),
                quality = 1f,
                debugPoints = listOf(BodyPoint(0f, 0f)),
                kneeAngle = knee,
            )
        } else null
        return SquatJumpCounterState(
            target = 5,
            count = count,
            phase = phase,
            latestFeature = feature,
            rejectionReason = rejection,
        )
    }

    @Test
    fun `logger records session start and calibration`() {
        val config = ResearchConfig(
            participantCode = "P99",
            participantProfile = "Test Profile",
            trialNumber = 1,
            cameraDistanceCm = 100f,
            algorithmLabel = "SmartAlarm Developed",
        )
        val logger = ResearchLogger(config, targetRepetitions = 5)

        logger.onSessionState(mockSessionState(SquatJumpPhase.Calibrating, count = 0, legExtension = 170f))

        val events = logger.getEvents()
        assertEquals(1, events.size)
        assertEquals("CALIBRATING", events[0].eventType)
        assertEquals("P99", events[0].sessionId.substringBefore("_"))
        assertEquals("P99_T1", events[0].sessionId.substringBeforeLast("_"))
    }

    @Test
    fun `logger tracks full squat cycle with HKA baseline angles`() {
        val config = ResearchConfig("P02", "Adult Male", 2, 80f, "HKA Baseline")
        val logger = ResearchLogger(config, targetRepetitions = 5)

        logger.onPoseState(mockPoseState(30f, 50L))
        logger.onPoseState(mockPoseState(28f, 55L))

        logger.onSessionState(mockSessionState(SquatJumpPhase.Calibrating, 0, knee = 170f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.Calibrating, 0, knee = 175f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.StandingReady, 0, knee = 172f))

        logger.onSessionState(mockSessionState(SquatJumpPhase.SquatDown, 0, knee = 110f))

        logger.onSessionState(mockSessionState(SquatJumpPhase.StandingReady, 1, knee = 155f))

        logger.onSessionState(mockSessionState(SquatJumpPhase.TargetCompleted, 1, knee = 155f))

        val events = logger.getEvents()
        val eventTypes = events.map { it.eventType }
        assertEquals(listOf("CALIBRATING", "STANDING", "SQUAT_DOWN", "RECOVERY", "COUNT", "SESSION_END"), eventTypes)

        val squatEvent = events.find { it.eventType == "SQUAT_DOWN" }
        assertNotNull(squatEvent)
        assertEquals(110f, squatEvent!!.kneeAngle!!, 0.01f)

        val countEvent = events.find { it.eventType == "COUNT" }
        assertNotNull(countEvent)
        assertEquals(1, countEvent!!.count)

        val session = logger.finalize(1, "COMPLETED")
        assertEquals("COMPLETED", session.status)
        assertEquals(5, session.targetRepetitions)
        assertEquals(1, session.detectedRepetitions)
        assertTrue(session.averageFps!! > 0)
        assertTrue(session.averageInferenceLatencyMs!! > 0)
        assertTrue(session.durationMs!! >= 0)
        assertEquals("P02", session.participantCode)
        assertEquals("HKA Baseline", session.activeAlgorithmProfile)
        assertEquals(80f, session.cameraDistanceCm!!, 0.01f)
    }

    @Test
    fun `logger tracks developed mode with legExtension and hip angles`() {
        val config = ResearchConfig("P03", "Adult Female", 1, 120f, "SmartAlarm Developed")
        val logger = ResearchLogger(config, targetRepetitions = 3)

        logger.onPoseState(mockPoseState(25f, 60L))
        logger.onSessionState(mockSessionState(SquatJumpPhase.Calibrating, 0, legExtension = 170f, hip = 160f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.StandingReady, 0, legExtension = 168f, hip = 165f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.SquatDown, 0, legExtension = 110f, hip = 100f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.SquatDown, 0, legExtension = 95f, hip = 90f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.StandingReady, 1, legExtension = 165f, hip = 155f))

        val events = logger.getEvents()
        val squatDownEvent = events.find { it.eventType == "SQUAT_DOWN" }
        assertNotNull(squatDownEvent)
        assertEquals(110f, squatDownEvent!!.legExtensionAngle!!, 0.01f)
        assertEquals(100f, squatDownEvent.hipAngle!!, 0.01f)
        assertEquals(null, squatDownEvent.kneeAngle)
    }

    @Test
    fun `logger records rejection events`() {
        val config = ResearchConfig("P04", "Child", 1, 60f, "SmartAlarm Developed")
        val logger = ResearchLogger(config, targetRepetitions = 3)

        logger.onSessionState(mockSessionState(SquatJumpPhase.Calibrating, 0, legExtension = 170f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.StandingReady, 0, legExtension = 170f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.SquatDown, 0, legExtension = 110f))
        logger.onSessionState(mockSessionState(
            SquatJumpPhase.StandingReady, 0, legExtension = 165f,
            rejection = "Turun sedikit lalu berdiri kembali.",
        ))

        val events = logger.getEvents()
        val rejected = events.find { it.eventType == "FRAME_REJECTED" }
        assertNotNull(rejected)
        assertEquals("Turun sedikit lalu berdiri kembali.", rejected!!.rejectionReason)
        assertEquals(0, rejected.count)
    }

    @Test
    fun `logger records pose loss events`() {
        val config = ResearchConfig("P05", "Adult", 1, null, "HKA Baseline")
        val logger = ResearchLogger(config, targetRepetitions = 5)

        logger.onSessionState(mockSessionState(SquatJumpPhase.Calibrating, 0, knee = 170f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.StandingReady, 0, knee = 168f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.BodyNotReady, 0, knee = null))

        val events = logger.getEvents()
        val lostEvents = events.filter { it.eventType == "POSE_LOST" }
        assertEquals(1, lostEvents.size)
    }

    @Test
    fun `csv exporter produces valid sessions csv`() {
        val sessions = listOf(
            ResearchSessionSummary(
                sessionId = "P01_T1_1000", participantCode = "P01", participantProfile = "Adult Male",
                trialNumber = 1, cameraDistanceCm = 100f, activeAlgorithmProfile = "HKA Baseline",
                targetRepetitions = 5, detectedRepetitions = 4,
                startTimeEpochMs = 1000, endTimeEpochMs = 5000, durationMs = 4000,
                averageFps = 28.5f, averageInferenceLatencyMs = 45.2f, status = "COMPLETED",
            ),
            ResearchSessionSummary(
                sessionId = "P01_T2_2000", participantCode = "P01", participantProfile = "Adult Male",
                trialNumber = 2, cameraDistanceCm = null, activeAlgorithmProfile = "SmartAlarm Developed",
                targetRepetitions = 3, detectedRepetitions = 3,
                startTimeEpochMs = 2000, endTimeEpochMs = 3500, durationMs = 1500,
                averageFps = null, averageInferenceLatencyMs = null, status = "ABORTED",
            ),
        )
        val csv = ResearchCsvExporter.exportSessions(sessions)
        val lines = csv.trim().split("\n")
        assertEquals(3, lines.size)
        assertEquals(
            "session_id,participant_code,participant_profile,trial_number,camera_distance_cm,algorithm_profile,target_repetitions,detected_repetitions,start_time_ms,end_time_ms,duration_ms,avg_fps,avg_inference_latency_ms,status",
            lines[0],
        )
        assertTrue(lines[1].startsWith("P01_T1_1000,P01,Adult Male,1,100.0,HKA Baseline,5,4,1000,5000,4000,28.5,45.2,COMPLETED"))
        assertTrue(lines[2].contains("ABORTED"))
        assertTrue(lines[2].contains("P01_T2_2000"))
    }

    @Test
    fun `csv exporter produces valid events csv with null values`() {
        val events = listOf(
            ResearchEvent("S1", 1000L, "CALIBRATING", 170f, 160f, 175f, 0, "Calibrating", null),
            ResearchEvent("S1", 2000L, "SQUAT_DOWN", 110f, 95f, null, 0, "SquatDown", null),
            ResearchEvent("S1", 3000L, "COUNT", 160f, 150f, 160f, 1, "StandingReady", null),
            ResearchEvent("S1", 4000L, "FRAME_REJECTED", 165f, 140f, 165f, 1, "StandingReady", "Turun sedikit lalu berdiri kembali."),
        )
        val csv = ResearchCsvExporter.exportEvents(events)
        val lines = csv.trim().split("\n")
        assertEquals(5, lines.size)
        assertEquals(
            "session_id,timestamp_ms,event_type,leg_extension_angle,hip_angle,knee_angle,count,phase,rejection_reason",
            lines[0],
        )
        val countLine = lines[3]
        assertTrue(countLine.contains("COUNT"))
        assertTrue(countLine.contains("160.0,150.0,160.0,1,StandingReady"))
        val rejectedLine = lines[4]
        assertTrue(rejectedLine.contains("Turun sedikit lalu berdiri kembali."))
    }

    @Test
    fun `research repository lifecycle works correctly`() {
        ResearchRepository.clearAll()
        val config = ResearchConfig("P10", "Test", 1, 50f, "HKA Baseline")
        ResearchRepository.activeConfig = config
        val logger = ResearchRepository.startSession(config, 5)

        logger.onSessionState(mockSessionState(SquatJumpPhase.Calibrating, 0, knee = 170f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.SquatDown, 0, knee = 110f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.StandingReady, 1, knee = 160f))

        assertTrue(ResearchRepository.isActive)

        ResearchRepository.completeSession()
        assertEquals(1, ResearchRepository.getSessions().size)
        val session = ResearchRepository.getSessions().first()
        assertEquals("P10", session.participantCode)
        assertEquals("COMPLETED", session.status)
        assertEquals(1, session.detectedRepetitions)

        val sessionEvents = ResearchRepository.getEvents(session.sessionId)
        assertTrue(sessionEvents.isNotEmpty())

        ResearchRepository.clearAll()
        assertEquals(0, ResearchRepository.getSessions().size)
    }

    @Test
    fun `logger finalize with aborted status preserves detected count`() {
        val config = ResearchConfig("P06", "Adult", 1, null, "SmartAlarm Developed")
        val logger = ResearchLogger(config, targetRepetitions = 5)

        logger.onSessionState(mockSessionState(SquatJumpPhase.Calibrating, 0, legExtension = 170f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.SquatDown, 0, legExtension = 110f))
        logger.onSessionState(mockSessionState(SquatJumpPhase.StandingReady, 2, legExtension = 165f))

        val session = logger.finalize(2, "ABORTED")
        assertEquals("ABORTED", session.status)
        assertEquals(2, session.detectedRepetitions)
    }
}
