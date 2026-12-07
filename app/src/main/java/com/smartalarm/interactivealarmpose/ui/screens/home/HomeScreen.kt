package com.smartalarm.interactivealarmpose.ui.screens.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartalarm.interactivealarmpose.BuildConfig
import com.smartalarm.interactivealarmpose.R
import com.smartalarm.interactivealarmpose.SmartAlarmApplication
import com.smartalarm.interactivealarmpose.data.model.AlarmDay
import com.smartalarm.interactivealarmpose.data.model.AlarmUiModel
import com.smartalarm.interactivealarmpose.ui.components.MonochromeSwitch
import com.smartalarm.interactivealarmpose.ui.components.ThinDivider
import com.smartalarm.interactivealarmpose.ui.theme.DayPhase
import com.smartalarm.interactivealarmpose.ui.theme.LocalAppPalette
import com.smartalarm.interactivealarmpose.ui.theme.LocalDayPhase
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun HomeRoute(
    onAddAlarmClick: () -> Unit,
    onEditAlarmClick: (Long) -> Unit,
    onResearchClick: () -> Unit,
    viewModel: HomeViewModel,
) {
    val context = LocalContext.current
    val application = context.applicationContext as SmartAlarmApplication
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val operationError by viewModel.operationError.collectAsStateWithLifecycle()
    val permissionState by viewModel.permissionState.collectAsStateWithLifecycle()
    val nextAlarm by viewModel.nextAlarm.collectAsStateWithLifecycle()
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshPermissions() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    HomeScreen(
        uiState = uiState,
        permissionState = permissionState,
        nextAlarm = nextAlarm,
        operationError = operationError,
        onErrorShown = viewModel::clearOperationError,
        onAddAlarmClick = onAddAlarmClick,
        onEditAlarmClick = onEditAlarmClick,
        onEnabledChange = viewModel::setAlarmEnabled,
        onDeleteAlarm = viewModel::deleteAlarm,
        onOpenExactAlarmSettings = {
            context.startActivity(application.alarmPermissionManager.exactAlarmSettingsIntent())
        },
        onOpenFullScreenSettings = {
            context.startActivity(application.fullScreenIntentPermissionManager.settingsIntent())
        },
        onEnableNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else viewModel.refreshPermissions()
        },
        onScheduleDebugTest = viewModel::scheduleDebugTest,
        onResearchClick = onResearchClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    permissionState: AlarmPermissionState,
    nextAlarm: NextAlarmInfo?,
    operationError: String?,
    onErrorShown: () -> Unit,
    onAddAlarmClick: () -> Unit,
    onEditAlarmClick: (Long) -> Unit,
    onEnabledChange: (Long, Boolean) -> Unit,
    onDeleteAlarm: (AlarmUiModel) -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenFullScreenSettings: () -> Unit,
    onEnableNotifications: () -> Unit,
    onScheduleDebugTest: () -> Unit,
    onResearchClick: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var alarmPendingDeletion by remember { mutableStateOf<AlarmUiModel?>(null) }
    var showAlarmsSheet by remember { mutableStateOf(false) }

    // Dynamic countdown timer ticker
    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(nextAlarm) {
        while (true) {
            delay(15000L) // Recompose every 15s to keep countdown up-to-date
            currentTime = System.currentTimeMillis()
        }
    }

    LaunchedEffect(operationError) {
        operationError?.let {
            snackbarHostState.showSnackbar(it)
            onErrorShown()
        }
    }

    val localDateTime = Instant.ofEpochMilli(currentTime).atZone(ZoneId.systemDefault())
    val dayPhase = LocalDayPhase.current
    val skyPalette = LocalAppPalette.current
    val bgTop = skyPalette.skyTop
    val cardSurface = skyPalette.surface
    val borderSubtle = skyPalette.border
    val accentOrange = skyPalette.accent
    val accentGreen = skyPalette.accent
    val textPrimary = skyPalette.primaryText
    val textSecondary = skyPalette.secondaryText

    val backgroundBrush = Brush.verticalGradient(
        listOf(skyPalette.backgroundTop, skyPalette.backgroundMiddle, skyPalette.backgroundBottom),
    )

    // Handle Delete confirmation dialog
    alarmPendingDeletion?.let { alarm ->
        AlertDialog(
            onDismissRequest = { alarmPendingDeletion = null },
            shape = RoundedCornerShape(16.dp),
            containerColor = cardSurface,
            titleContentColor = textPrimary,
            textContentColor = textSecondary,
            title = { Text(stringResource(R.string.delete_alarm_title).uppercase(), style = MaterialTheme.typography.titleLarge) },
            text = { Text(stringResource(R.string.delete_alarm_message, alarm.label)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAlarm(alarm)
                    alarmPendingDeletion = null
                }) {
                    Text(stringResource(R.string.delete_action).uppercase(), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { alarmPendingDeletion = null }) {
                    Text(stringResource(R.string.cancel_action).uppercase(), color = textSecondary)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent,
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                // 1. Top bar: Centered Date Header & Side List Menu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(40.dp)) // Spacer to keep title centered

                    // Centered Date Header
                    val headerStr = localDateTime.format(DateTimeFormatter.ofPattern("EEEE · d MMMM", Locale.ENGLISH)).uppercase()
                    Text(
                        text = headerStr,
                        color = textSecondary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )

                    // Right list button to view all alarms
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(cardSurface.copy(alpha = 0.6f), CircleShape)
                            .border(1.dp, borderSubtle, CircleShape)
                            .clickable { showAlarmsSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = "Daftar Alarm",
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 2. Next Alarm Countdown Text
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    Text(
                        text = dayPhase.greeting().uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val countdownStr = if (nextAlarm != null) {
                        val diffMillis = nextAlarm.triggerAtMillis - currentTime
                        val diffMinutes = (diffMillis / (60 * 1000)).coerceAtLeast(0)
                        val h = diffMinutes / 60
                        val m = diffMinutes % 60
                        when {
                            h > 0 -> "$h hour${if (h>1) "s" else ""}, $m minute${if (m!=1L) "s" else ""}"
                            else -> "$m minute${if (m!=1L) "s" else ""}"
                        }
                    } else {
                        "No Active Alarm"
                    }
                    
                    Text(
                        text = countdownStr,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary,
                        letterSpacing = 0.5.sp
                    )
                }

                // 3. Time-aware celestial focal scene
                CelestialAlarmScene(
                    phase = dayPhase,
                    time = localDateTime.toLocalTime(),
                    palette = skyPalette,
                    alarmTime = nextAlarm?.let { "%02d:%02d".format(it.alarm.hour, it.alarm.minute) } ?: "--:--",
                    alarmLabel = nextAlarm?.alarm?.label?.ifBlank { "Alarm berikutnya" } ?: "Belum ada alarm aktif",
                    alarmDetail = nextAlarm?.let { "${it.alarm.targetRepetitions} squat · ${it.alarm.repeatDays.toDisplayText()}" }
                        ?: "Ketuk untuk membuat alarm",
                    onClick = { nextAlarm?.alarm?.id?.let(onEditAlarmClick) ?: onAddAlarmClick() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                )

                // 4. Concise Alarm Info Label
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val activeLabel = nextAlarm?.alarm?.label?.ifEmpty { "Morning Alarm" } ?: "No Active Alarm"
                    val activeTimeAndChallenge = if (nextAlarm != null) {
                        val hourMinStr = "%02d:%02d".format(nextAlarm.alarm.hour, nextAlarm.alarm.minute)
                        "$hourMinStr · ${nextAlarm.alarm.targetRepetitions} Squat"
                    } else {
                        "--:-- · No Challenge"
                    }

                    Text(
                        text = activeLabel,
                        color = textPrimary,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = activeTimeAndChallenge,
                        color = textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // 5. Asymmetrical Grid Cards (Ramping info panel)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Card: Alarm Schedule Days
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .background(cardSurface, RoundedCornerShape(16.dp))
                            .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text("SCHEDULE", color = textSecondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = nextAlarm?.alarm?.repeatDays?.toDisplayText() ?: "No Schedule",
                            color = textPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Right Card: Challenge Target State
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .background(cardSurface, RoundedCornerShape(16.dp))
                            .border(1.dp, borderSubtle, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text("TARGET STATUS", color = textSecondary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (nextAlarm != null) "Pending Setup" else "Ready",
                            color = accentGreen,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Research Mode entry
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onResearchClick() }
                        .background(cardSurface, RoundedCornerShape(12.dp))
                        .border(1.dp, borderSubtle, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Research Mode",
                        color = textPrimary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(
                        "BUKA",
                        color = accentOrange,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                // 6. Integrated Bottom Control Deck
                val alarmNameLabel = nextAlarm?.alarm?.label?.ifEmpty { "Morning Alarm" } ?: "No Active Alarm"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardSurface, RoundedCornerShape(28.dp))
                        .border(1.dp, borderSubtle, RoundedCornerShape(28.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Repeat Pill Button
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(bgTop, CircleShape)
                            .border(1.dp, borderSubtle, CircleShape)
                            .clickable { /* edit active state */ },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("∞", color = textSecondary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }

                    // Center Active Alarm Label button (Click to edit)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                            .clickable {
                                nextAlarm?.alarm?.id?.let { onEditAlarmClick(it) } ?: onAddAlarmClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = alarmNameLabel,
                            color = textPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Right Add Button
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(bgTop, CircleShape)
                            .border(1.dp, borderSubtle, CircleShape)
                            .clickable { onAddAlarmClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tambah Alarm",
                            tint = textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // 7. Modal Bottom Sheet for managing all alarms
    if (showAlarmsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAlarmsSheet = false },
            containerColor = bgTop,
            dragHandle = { BottomSheetDefaults.DragHandle(color = borderSubtle) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Daftar Alarm",
                        color = textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = {
                        showAlarmsSheet = false
                        onAddAlarmClick()
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah Alarm", tint = accentOrange)
                    }
                }

                // Render missing permissions warning inside sheet if any is required
                if (!permissionState.canScheduleExactAlarms || !permissionState.canUseFullScreenIntent || !permissionState.hasNotificationPermission) {
                    Column(
                        modifier = Modifier.padding(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!permissionState.canScheduleExactAlarms) {
                            PermissionSheetBanner("Izin Alarm Presisi", onOpenExactAlarmSettings)
                        }
                        if (!permissionState.canUseFullScreenIntent) {
                            PermissionSheetBanner("Izin Layar Penuh", onOpenFullScreenSettings)
                        }
                        if (!permissionState.hasNotificationPermission) {
                            PermissionSheetBanner("Izin Notifikasi", onEnableNotifications)
                        }
                    }
                }

                when (uiState) {
                    HomeUiState.Loading -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = accentOrange) }
                    HomeUiState.Empty -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { Text("Belum ada alarm", color = textSecondary) }
                    is HomeUiState.Error -> Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { Text(uiState.message, color = MaterialTheme.colorScheme.error) }
                    is HomeUiState.Success -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            itemsIndexed(uiState.alarms, key = { _, alarm -> alarm.id }) { index, alarm ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showAlarmsSheet = false
                                            onEditAlarmClick(alarm.id)
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "%02d:%02d".format(alarm.hour, alarm.minute),
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (alarm.isEnabled) textPrimary else textSecondary.copy(alpha = 0.5f)
                                        )
                                        Text(
                                            text = alarm.label.ifEmpty { "Morning Alarm" } + " · " + alarm.repeatDays.toDisplayText(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = textSecondary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        MonochromeSwitch(
                                            checked = alarm.isEnabled,
                                            onCheckedChange = { onEnabledChange(alarm.id, it) },
                                            checkedDescription = "Aktif",
                                            uncheckedDescription = "Mati"
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        IconButton(onClick = { alarmPendingDeletion = alarm }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = textSecondary)
                                        }
                                    }
                                }
                                if (index < uiState.alarms.lastIndex) ThinDivider(color = borderSubtle)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DayPhase.greeting() = when (this) {
    DayPhase.Morning -> "Selamat pagi"
    DayPhase.Day -> "Selamat siang"
    DayPhase.Dusk -> "Selamat sore"
    DayPhase.Night -> "Selamat malam"
}

@Composable
private fun PermissionSheetBanner(
    label: String,
    onClick: () -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surfaceRaised, RoundedCornerShape(12.dp))
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = palette.primaryText, style = MaterialTheme.typography.labelMedium)
        Text(
            "AKTIFKAN",
            color = palette.accent,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.clickable { onClick() }
        )
    }
}

@Composable
private fun Set<AlarmDay>.toDisplayText(): String {
    if (isEmpty()) return stringResource(R.string.repeat_once)
    if (size == AlarmDay.entries.size) return stringResource(R.string.repeat_daily)
    val weekdays = AlarmDay.entries.take(5).toSet()
    if (this == weekdays) return stringResource(R.string.weekday_range)
    val labels = mapOf(
        AlarmDay.MONDAY to stringResource(R.string.day_monday_short),
        AlarmDay.TUESDAY to stringResource(R.string.day_tuesday_short),
        AlarmDay.WEDNESDAY to stringResource(R.string.day_wednesday_short),
        AlarmDay.THURSDAY to stringResource(R.string.day_thursday_short),
        AlarmDay.FRIDAY to stringResource(R.string.day_friday_short),
        AlarmDay.SATURDAY to stringResource(R.string.day_saturday_short),
        AlarmDay.SUNDAY to stringResource(R.string.day_sunday_short),
    )
    return sortedBy(AlarmDay::ordinal).joinToString(" ") { labels.getValue(it) }
}
