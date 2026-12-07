package com.smartalarm.interactivealarmpose.alarm.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.smartalarm.interactivealarmpose.SmartAlarmApplication
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingContract
import com.smartalarm.interactivealarmpose.squatjump.config.SquatJumpDetectionConfig
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingActivityResolver
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSnapshot
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSession
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSessionAuthorization
import com.smartalarm.interactivealarmpose.camera.controller.AndroidAlarmCameraController
import com.smartalarm.interactivealarmpose.camera.model.CameraUiState
import com.smartalarm.interactivealarmpose.pose.analyzer.PoseFrameAnalyzer
import com.smartalarm.interactivealarmpose.pose.engine.FailedPoseLandmarkerEngine
import com.smartalarm.interactivealarmpose.pose.engine.MediaPipePoseLandmarkerEngine
import com.smartalarm.interactivealarmpose.pose.engine.PoseLandmarkerEngine
import com.smartalarm.interactivealarmpose.research.ResearchRepository
import com.smartalarm.interactivealarmpose.squatjump.session.SquatJumpSessionManager
import com.smartalarm.interactivealarmpose.ui.theme.InteractiveAlarmPoseTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AlarmRingingActivity : ComponentActivity() {
    private var intentSnapshot by mutableStateOf<AlarmRingingSnapshot?>(null)
    private lateinit var cameraController: AndroidAlarmCameraController
    private lateinit var poseEngine: PoseLandmarkerEngine
    private lateinit var challengeSession: MutableStateFlow<SquatJumpSessionManager>
    private var cameraPermissionGranted by mutableStateOf(false)
    private var permissionRequested by mutableStateOf(false)
    private var completionHandled = false
    private var persistedCount = 0

    private val cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionRequested = true
        cameraPermissionGranted = granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        enableEdgeToEdge()
        val persisted = (application as SmartAlarmApplication).alarmRingingSessionStore.load()
        val resolved = AlarmRingingActivityResolver.resolve(AlarmRingingContract.readSnapshot(intent), persisted)
        intentSnapshot = resolved?.snapshot
        val restoredCount = resolved?.completedCount ?: 0
        persistedCount = restoredCount
        challengeSession = MutableStateFlow(
            SquatJumpSessionManager(
                target = intentSnapshot?.targetRepetitions ?: 1,
                config = SquatJumpDetectionConfig.resolveConfig(),
                initialCount = restoredCount,
            )
        )
        if (ResearchRepository.activeConfig != null) {
            ResearchRepository.startSession(
                ResearchRepository.activeConfig!!,
                intentSnapshot?.targetRepetitions ?: 1,
            )
        }
        poseEngine = runCatching { MediaPipePoseLandmarkerEngine(this) }
            .getOrElse { FailedPoseLandmarkerEngine(it.message ?: "Model pose tidak dapat dimuat.") }
        cameraController = AndroidAlarmCameraController(this, PoseFrameAnalyzer(poseEngine))
        cameraPermissionGranted = hasCameraPermission()
        observeChallenge()
        setContent {
            val active by (application as SmartAlarmApplication).alarmRingingStateHolder.state.collectAsStateWithLifecycle()
            val cameraState by cameraController.state.collectAsStateWithLifecycle()
            val poseState by poseEngine.state.collectAsStateWithLifecycle()
            val session by challengeSession.collectAsStateWithLifecycle()
            val squatJumpState by session.state.collectAsStateWithLifecycle()
            val visibleCameraState = if (cameraPermissionGranted) cameraState else CameraUiState.PermissionRequired(
                permanentlyDenied = permissionRequested && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA),
            )
            InteractiveAlarmPoseTheme {
                AlarmRingingScreen(
                    snapshot = active?.takeIf { it.id == intentSnapshot?.id } ?: intentSnapshot,
                    cameraState = visibleCameraState,
                    poseState = poseState,
                    squatJumpState = squatJumpState,
                    cameraEnabled = cameraPermissionGranted,
                    onPreviewReady = { preview -> if (cameraPermissionGranted) cameraController.bind(preview, this) },
                    onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                    onOpenCameraSettings = {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                    },
                    onSwitchCamera = cameraController::switchCamera,
                    onRetryCamera = cameraController::retry,
                    isResearchActive = ResearchRepository.isActive,
                    onAbortResearch = {
                        completionHandled = true
                        ResearchRepository.abortSession()
                        startService(AlarmRingingContract.completionIntent(this, intentSnapshot?.sessionId ?: return@AlarmRingingScreen))
                        lifecycleScope.launch {
                            delay(500)
                            finishAndRemoveTask()
                        }
                    },
                )
            }
        }
    }

    private fun observeChallenge() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    challengeSession.collectLatest { session ->
                        poseEngine.state.collect { session.process(it, SystemClock.uptimeMillis()) }
                    }
                }
                launch {
                    poseEngine.state.collect { poseState ->
                        ResearchRepository.activeLogger?.onPoseState(poseState)
                    }
                }
                launch {
                    challengeSession.collectLatest { session ->
                        session.state.collectLatest { state ->
                            val snapshot = intentSnapshot
                            val store = (application as SmartAlarmApplication).alarmRingingSessionStore
                            if (snapshot != null && state.count != persistedCount && AlarmRingingSessionAuthorization.matches(
                                    store.load()?.snapshot?.sessionId,
                                    snapshot.sessionId,
                                )) {
                                store.save(
                                    AlarmRingingSession(snapshot, state.count),
                                )
                                persistedCount = state.count
                            }
                            ResearchRepository.activeLogger?.onSessionState(state)
                            if (state.targetCompleted && !completionHandled) {
                                completionHandled = true
                                completeAlarm()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun completeAlarm() {
        ResearchRepository.completeSession()
        val sessionId = intentSnapshot?.sessionId ?: return
        startService(AlarmRingingContract.completionIntent(this, sessionId))
        lifecycleScope.launch {
            delay(1_000)
            finishAndRemoveTask()
        }
    }

    override fun onResume() {
        super.onResume()
        cameraPermissionGranted = hasCameraPermission()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!completionHandled) ResearchRepository.abortSession()
        val store = (application as SmartAlarmApplication).alarmRingingSessionStore
        val resolved = AlarmRingingActivityResolver.resolve(AlarmRingingContract.readSnapshot(intent), store.load()) ?: return
        val replacement = resolved.snapshot
        if (replacement.sessionId == intentSnapshot?.sessionId) return
        intentSnapshot = replacement
        completionHandled = false
        val restoredCount = resolved.completedCount
        persistedCount = restoredCount
        challengeSession.value = SquatJumpSessionManager(
            target = replacement.targetRepetitions,
            config = SquatJumpDetectionConfig.resolveConfig(),
            initialCount = restoredCount,
        )
        if (ResearchRepository.activeConfig != null) {
            ResearchRepository.startSession(
                ResearchRepository.activeConfig!!,
                replacement.targetRepetitions,
            )
        }
    }

    override fun onDestroy() {
        if (!completionHandled) ResearchRepository.abortSession()
        cameraController.close()
        poseEngine.close()
        super.onDestroy()
    }

    private fun hasCameraPermission() = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
}
