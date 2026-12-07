package com.smartalarm.interactivealarmpose.ui.screens.research

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smartalarm.interactivealarmpose.SmartAlarmApplication
import com.smartalarm.interactivealarmpose.research.ResearchConfig
import com.smartalarm.interactivealarmpose.research.ResearchCsvExporter
import com.smartalarm.interactivealarmpose.research.ResearchRepository
import com.smartalarm.interactivealarmpose.research.ResearchSessionSummary
import com.smartalarm.interactivealarmpose.squatjump.config.SquatJumpDetectionConfig
import com.smartalarm.interactivealarmpose.ui.theme.Coral
import com.smartalarm.interactivealarmpose.ui.theme.LocalAppPalette
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResearchScreen(
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as SmartAlarmApplication
    val palette = LocalAppPalette.current

    ResearchRepository.init(context)

    var participantCode by remember { mutableStateOf("P01") }
    var participantProfile by remember { mutableStateOf("") }
    var trialNumber by remember { mutableStateOf("1") }
    var cameraDistance by remember { mutableStateOf("") }
    var useBaseline by remember { mutableStateOf(false) }
    var targetReps by remember { mutableStateOf("5") }

    var refreshTrigger by remember { mutableIntStateOf(0) }
    val participants = remember(refreshTrigger) { ResearchRepository.getParticipants() }
    val isResearchActive = ResearchRepository.isActive

    var selectedParticipant by remember { mutableStateOf<String?>(null) }
    var selectedSessionId by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<ResearchSessionSummary?>(null) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isResearchActive) {
        if (!isResearchActive) refreshTrigger++
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Research Mode", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.surface,
                    titleContentColor = palette.primaryText,
                    navigationIconContentColor = palette.primaryText,
                ),
            )
        },
        containerColor = palette.backgroundBottom,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isResearchActive) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Coral.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Test in progress", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Coral)
                            Text("Complete squats or press END TEST on alarm screen", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Test Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.primaryText)

                        OutlinedTextField(value = participantCode, onValueChange = { participantCode = it.trim().uppercase() },
                            label = { Text("Participant Code") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        OutlinedTextField(value = participantProfile, onValueChange = { participantProfile = it },
                            label = { Text("Participant Profile") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = trialNumber, onValueChange = { trialNumber = it.filter { c -> c.isDigit() } },
                                label = { Text("Trial #") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                            OutlinedTextField(value = cameraDistance, onValueChange = { cameraDistance = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Camera (cm)") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                        }

                        Text("Algorithm Profile", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !useBaseline, onClick = { useBaseline = false },
                                label = { Text("SmartAlarm Developed") }, modifier = Modifier.weight(1f))
                            FilterChip(selected = useBaseline, onClick = { useBaseline = true },
                                label = { Text("HKA Baseline") }, modifier = Modifier.weight(1f))
                        }

                        OutlinedTextField(value = targetReps, onValueChange = { targetReps = it.filter { c -> c.isDigit() } },
                            label = { Text("Target Repetitions") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())

                        Button(onClick = {
                            val trial = trialNumber.toIntOrNull() ?: 1
                            val distance = cameraDistance.toFloatOrNull()
                            val label = if (useBaseline) "HKA Baseline" else "SmartAlarm Developed"
                            val config = ResearchConfig(
                                participantCode = participantCode.ifBlank { "P01" },
                                participantProfile = participantProfile,
                                trialNumber = trial,
                                cameraDistanceCm = distance,
                                algorithmLabel = label,
                            )
                            ResearchRepository.activeConfig = config
                            SquatJumpDetectionConfig.debugOverride = if (useBaseline)
                                SquatJumpDetectionConfig.priorStudyBaseline else SquatJumpDetectionConfig.smartAlarmDeveloped
                            val target = targetReps.toIntOrNull()?.coerceIn(1, 100) ?: 5
                            val testAlarm = com.smartalarm.interactivealarmpose.data.local.entity.AlarmEntity(
                                id = 9_000_001L, hour = 0, minute = 0, label = "Research Test",
                                repeatDays = emptyList(), targetSitUp = target, isVibrationEnabled = true,
                                isEnabled = true, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis(),
                            )
                            val result = app.alarmScheduler.scheduleTest(testAlarm, 2_000L)
                            if (result is com.smartalarm.interactivealarmpose.alarm.scheduler.ScheduleResult.Success) {
                                Toast.makeText(context, "Test akan dimulai dalam 2 detik", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Gagal: ${result}", Toast.LENGTH_SHORT).show()
                                ResearchRepository.activeConfig = null
                            }
                        }, modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Coral),
                        ) { Text("Start Test", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            if (participants.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = palette.surface),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Research History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.primaryText)

                        participants.forEach { code ->
                            val participantSessions = remember(refreshTrigger) { ResearchRepository.getSessionsByParticipant(code) }
                            val expanded = selectedParticipant == code
                            Card(
                                modifier = Modifier.fillMaxWidth().clickable { selectedParticipant = if (expanded) null else code; selectedSessionId = null },
                                colors = CardDefaults.cardColors(containerColor = palette.backgroundBottom.copy(alpha = 0.5f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(code, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.primaryText)
                                        Text("${participantSessions.size} Sessions", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                                    }
                                    Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = palette.secondaryText)
                                }
                            }
                            AnimatedVisibility(visible = expanded) {
                                Column(modifier = Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    participantSessions.reversed().forEach { session ->
                                        val sessExpanded = selectedSessionId == session.sessionId
                                        Card(
                                            modifier = Modifier.fillMaxWidth().clickable { selectedSessionId = if (sessExpanded) null else session.sessionId },
                                            colors = CardDefaults.cardColors(containerColor = palette.backgroundBottom.copy(alpha = 0.3f)),
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("Trial ${session.trialNumber} — ${session.status}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.primaryText)
                                                        Text("${session.activeAlgorithmProfile} | ${session.targetRepetitions}/${session.detectedRepetitions} reps", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                                                        session.cameraDistanceCm?.let { Text("${it} cm", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText) }
                                                    }
                                                    Row {
                                                        IconButton(onClick = { deleteTarget = session }) {
                                                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Coral, modifier = Modifier.size(20.dp))
                                                        }
                                                        Icon(if (sessExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = palette.secondaryText)
                                                    }
                                                }
                                            }
                                        }
                                        AnimatedVisibility(visible = sessExpanded) {
                                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                                val events = remember(session.sessionId, refreshTrigger) { ResearchRepository.getEvents(session.sessionId) }
                                                events.forEach { event ->
                                                    Text(
                                                        "${event.eventType}${if (event.eventType == "COUNT") " ${event.count}" else ""}${event.rejectionReason?.let { " — $it" } ?: ""}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (event.eventType == "COUNT") palette.primaryText else palette.secondaryText,
                                                        modifier = Modifier.padding(start = 12.dp, top = 2.dp, bottom = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        OutlinedButton(
                            onClick = { showDeleteAllDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Coral),
                            enabled = participants.isNotEmpty(),
                        ) { Text("Delete All Logs", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall) }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                try {
                                    val dir = File(context.getExternalFilesDir(null), "research_export")
                                    participants.forEach { code ->
                                        val pDir = File(dir, code)
                                        pDir.mkdirs()
                                        val pSessions = ResearchRepository.getSessionsByParticipant(code)
                                        val pEvents = pSessions.flatMap { ResearchRepository.getEvents(it.sessionId) }
                                        File(pDir, "sessions.csv").writeText(ResearchCsvExporter.exportSessions(pSessions))
                                        File(pDir, "events.csv").writeText(ResearchCsvExporter.exportEvents(pEvents))
                                    }
                                    Toast.makeText(context, "Exported to ${dir.absolutePath}", Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }, modifier = Modifier.weight(1f), enabled = participants.isNotEmpty()) {
                                Text("Export All", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                            Button(onClick = {
                                try {
                                    val allSessions = ResearchRepository.getSessions()
                                    val allEvents = allSessions.flatMap { ResearchRepository.getEvents(it.sessionId) }
                                    val dir = File(context.getExternalFilesDir(null), "research_export")
                                    dir.mkdirs()
                                    File(dir, "sessions_all.csv").writeText(ResearchCsvExporter.exportSessions(allSessions))
                                    File(dir, "events_all.csv").writeText(ResearchCsvExporter.exportEvents(allEvents))
                                    Toast.makeText(context, "Exported to ${dir.absolutePath}", Toast.LENGTH_LONG).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }, modifier = Modifier.weight(1f), enabled = participants.isNotEmpty()) {
                                Text("Export Flat", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }

        if (deleteTarget != null) {
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Hapus data penelitian?", fontWeight = FontWeight.Bold) },
                text = { Text("Peserta: ${deleteTarget!!.participantCode}\nPercobaan: ${deleteTarget!!.trialNumber}\n\nSeluruh data event pada sesi ini akan dihapus permanen.") },
                confirmButton = {
                    TextButton(onClick = {
                        val id = deleteTarget!!.sessionId
                        deleteTarget = null
                        ResearchRepository.deleteSession(id)
                        refreshTrigger++
                    }) { Text("Hapus", color = Coral) }
                },
                dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Batal") } },
            )
        }

        if (showDeleteAllDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteAllDialog = false },
                title = { Text("Hapus semua data penelitian?", fontWeight = FontWeight.Bold) },
                text = { Text("Semua research session dan event akan dihapus permanen.\nTindakan ini tidak dapat dibatalkan.") },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteAllDialog = false
                        ResearchRepository.deleteAllSessions()
                        refreshTrigger++
                    }) { Text("Hapus Semua", color = Coral) }
                },
                dismissButton = { TextButton(onClick = { showDeleteAllDialog = false }) { Text("Batal") } },
            )
        }
    }
}
