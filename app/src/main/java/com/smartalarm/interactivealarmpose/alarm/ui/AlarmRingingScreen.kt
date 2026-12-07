package com.smartalarm.interactivealarmpose.alarm.ui

import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartalarm.interactivealarmpose.alarm.ringing.AlarmRingingSnapshot
import com.smartalarm.interactivealarmpose.camera.model.CameraLens
import com.smartalarm.interactivealarmpose.camera.model.CameraUiState
import com.smartalarm.interactivealarmpose.camera.ui.CameraPreview
import com.smartalarm.interactivealarmpose.pose.model.PoseDetectionState
import com.smartalarm.interactivealarmpose.pose.ui.PoseOverlay
import com.smartalarm.interactivealarmpose.squatjump.session.SquatJumpCounterState
import com.smartalarm.interactivealarmpose.ui.components.SmartAlarmLogo
import com.smartalarm.interactivealarmpose.ui.theme.Charcoal
import com.smartalarm.interactivealarmpose.ui.theme.Coral
import com.smartalarm.interactivealarmpose.ui.theme.LocalAppPalette

private val ReadyGreen = Color(0xFF83D4A6)
private val WarningAmber = Color(0xFFFFC978)

@Composable
fun AlarmRingingScreen(
    snapshot: AlarmRingingSnapshot?,
    cameraState: CameraUiState,
    poseState: PoseDetectionState,
    squatJumpState: SquatJumpCounterState,
    cameraEnabled: Boolean,
    onPreviewReady: (PreviewView) -> Unit,
    onRequestCameraPermission: () -> Unit,
    onOpenCameraSettings: () -> Unit,
    onSwitchCamera: () -> Unit,
    onRetryCamera: () -> Unit,
    isResearchActive: Boolean = false,
    onAbortResearch: () -> Unit = {},
) {
    val palette = LocalAppPalette.current
    val background = if (squatJumpState.targetCompleted) {
        Brush.verticalGradient(listOf(Color(0xFFEAF5EE), Color(0xFFD6E4DB)))
    } else {
        Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundMiddle, palette.backgroundBottom))
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (squatJumpState.targetCompleted) {
            CompletedContent()
        } else {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val compact = maxHeight < 680.dp
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
                ) {
                    AlarmHeader(snapshot, compact)
                    CameraPanel(
                        modifier = Modifier.weight(1f),
                        cameraState = cameraState,
                        poseState = poseState,
                        cameraEnabled = cameraEnabled,
                        onPreviewReady = onPreviewReady,
                        onRequestCameraPermission = onRequestCameraPermission,
                        onOpenCameraSettings = onOpenCameraSettings,
                        onSwitchCamera = onSwitchCamera,
                        onRetryCamera = onRetryCamera,
                    )
                    ChallengeProgress(squatJumpState, compact)
                    if (isResearchActive) {
                        TextButton(
                            onClick = onAbortResearch,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "END TEST (ABORT)",
                                color = Coral,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    if (!compact) {
                        Text(
                            text = "Pastikan bahu, pinggul, dan lutut terlihat. Berdiri tegak sebentar, lalu lakukan squat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedContent() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            SmartAlarmLogo(size = 88.dp, coreColor = Charcoal, arcColor = Charcoal.copy(alpha = 0.72f))
            Text(
                text = "KAMU SUDAH BANGUN",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = Charcoal,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Target squat selesai. Alarm akan berhenti.",
                style = MaterialTheme.typography.bodyLarge,
                color = Charcoal.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AlarmHeader(snapshot: AlarmRingingSnapshot?, compact: Boolean) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ALARM AKTIF",
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = snapshot?.formattedTime ?: "--:--",
                fontSize = if (compact) 38.sp else 48.sp,
                lineHeight = if (compact) 40.sp else 50.sp,
                fontWeight = FontWeight.Black,
                color = palette.primaryText,
            )
        }
        Text(
            text = snapshot?.label?.ifBlank { "Alarm" } ?: "Alarm",
            style = MaterialTheme.typography.titleMedium,
            color = palette.primaryText.copy(alpha = 0.88f),
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CameraPanel(
    modifier: Modifier,
    cameraState: CameraUiState,
    poseState: PoseDetectionState,
    cameraEnabled: Boolean,
    onPreviewReady: (PreviewView) -> Unit,
    onRequestCameraPermission: () -> Unit,
    onOpenCameraSettings: () -> Unit,
    onSwitchCamera: () -> Unit,
    onRetryCamera: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 180.dp)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Charcoal)
            .border(1.dp, Color.White.copy(alpha = 0.18f), MaterialTheme.shapes.extraLarge),
        contentAlignment = Alignment.Center,
    ) {
        if (cameraEnabled) CameraPreview(Modifier.fillMaxSize(), onPreviewReady)
        PoseOverlay(poseState, Modifier.fillMaxSize())
        CameraStateOverlay(cameraState, onRequestCameraPermission, onOpenCameraSettings, onRetryCamera)
        PoseStatusPill(poseState, Modifier.align(Alignment.TopStart).padding(12.dp))

        val active = cameraState as? CameraUiState.Active
        if (active?.canSwitch == true) {
            TextButton(
                onClick = onSwitchCamera,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .heightIn(min = 48.dp)
                    .background(Color.Black.copy(alpha = 0.62f), CircleShape),
            ) {
                Text(
                    text = if (active.activeLens == CameraLens.Back) "KAMERA DEPAN" else "KAMERA BELAKANG",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
    }
}

@Composable
private fun PoseStatusPill(state: PoseDetectionState, modifier: Modifier = Modifier) {
    val (label, color) = when (state) {
        PoseDetectionState.Initializing -> "MENYIAPKAN DETEKSI" to WarningAmber
        is PoseDetectionState.NoPose -> "TUBUH BELUM TERLIHAT" to WarningAmber
        is PoseDetectionState.PartialPose -> "ATUR POSISI KAMERA" to WarningAmber
        is PoseDetectionState.PoseDetected -> "TUBUH TERDETEKSI" to ReadyGreen
        is PoseDetectionState.Error -> "DETEKSI BERMASALAH" to Coral
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Black,
        color = color,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.7f), CircleShape)
            .border(1.dp, color.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun CameraStateOverlay(
    state: CameraUiState,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        is CameraUiState.Active -> Unit
        is CameraUiState.Loading -> StatusPanel("Menyiapkan kamera") { CircularProgressIndicator(color = Coral) }
        CameraUiState.Unavailable -> StatusPanel("Kamera tidak tersedia") {
            Text("Perangkat ini tidak menyediakan kamera yang dapat digunakan.", textAlign = TextAlign.Center)
        }
        is CameraUiState.Error -> StatusPanel("Kamera bermasalah") {
            Text(state.message, textAlign = TextAlign.Center)
            TextButton(onClick = onRetry, modifier = Modifier.heightIn(min = 48.dp)) { Text("COBA LAGI") }
        }
        is CameraUiState.PermissionRequired -> StatusPanel("Izin kamera diperlukan") {
            Text("Kamera hanya digunakan untuk menghitung squat dan tidak merekam video.", textAlign = TextAlign.Center)
            TextButton(onClick = onRequestPermission, modifier = Modifier.heightIn(min = 48.dp)) { Text("IZINKAN KAMERA") }
            if (state.permanentlyDenied) {
                TextButton(onClick = onOpenSettings, modifier = Modifier.heightIn(min = 48.dp)) { Text("BUKA PENGATURAN") }
            }
        }
    }
}

@Composable
private fun StatusPanel(title: String, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.78f))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun ChallengeProgress(state: SquatJumpCounterState, compact: Boolean) {
    val palette = LocalAppPalette.current
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(state.count) {
        if (state.count > 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(palette.surface.copy(alpha = 0.96f))
            .border(1.dp, palette.border, MaterialTheme.shapes.extraLarge)
            .padding(if (compact) 14.dp else 18.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GERAKAN SEKARANG",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = state.rejectionReason ?: state.guidance,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    color = if (state.rejectionReason == null) palette.primaryText else WarningAmber,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                AnimatedContent(
                    targetState = state.count,
                    transitionSpec = {
                        (slideInVertically { it } + fadeIn()) togetherWith
                            (slideOutVertically { -it } + fadeOut())
                    },
                    label = "rep-count",
                ) { count ->
                    Text(
                        text = count.toString(),
                        fontSize = if (compact) 34.sp else 42.sp,
                        lineHeight = if (compact) 36.sp else 44.sp,
                        fontWeight = FontWeight.Black,
                        color = palette.primaryText,
                    )
                }
                Text(
                    text = "/${state.target}",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.secondaryText,
                    modifier = Modifier.padding(bottom = 3.dp),
                )
            }
        }
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier.fillMaxWidth(),
            color = palette.accent,
            trackColor = palette.border.copy(alpha = 0.45f),
        )
    }
}
