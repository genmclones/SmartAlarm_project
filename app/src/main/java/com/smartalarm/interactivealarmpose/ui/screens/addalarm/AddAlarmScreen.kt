package com.smartalarm.interactivealarmpose.ui.screens.addalarm

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartalarm.interactivealarmpose.R
import com.smartalarm.interactivealarmpose.data.model.AlarmDay
import com.smartalarm.interactivealarmpose.ui.components.MonochromeSwitch
import com.smartalarm.interactivealarmpose.ui.components.ThinDivider
import com.smartalarm.interactivealarmpose.ui.theme.LocalAppPalette
import kotlinx.coroutines.delay

@Composable
fun AddAlarmRoute(
    onNavigateBack: () -> Unit,
    viewModel: AddAlarmViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ringtonePicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        @Suppress("DEPRECATION")
        val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        val title = uri?.let { selected ->
            runCatching { RingtoneManager.getRingtone(context, selected)?.getTitle(context) }.getOrNull()
        }.orEmpty().ifBlank { "Nada alarm default" }
        viewModel.onRingtoneSelected(uri?.toString(), title)
    }

    LaunchedEffect(uiState.ringtoneUri) {
        val uri = uiState.ringtoneUri?.let(Uri::parse) ?: return@LaunchedEffect
        val title = runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()
        if (!title.isNullOrBlank() && title != uiState.ringtoneTitle) {
            viewModel.onRingtoneSelected(uri.toString(), title)
        }
    }

    LaunchedEffect(uiState.saveCompleted) {
        if (uiState.saveCompleted) onNavigateBack()
    }

    AddAlarmScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onDecreaseHour = viewModel::decreaseHour,
        onIncreaseHour = viewModel::increaseHour,
        onDecreaseMinute = viewModel::decreaseMinute,
        onIncreaseMinute = viewModel::increaseMinute,
        onLabelChange = viewModel::onLabelChange,
        onTargetRepetitionsChange = viewModel::onTargetRepetitionsChange,
        onDayToggle = viewModel::onDayToggle,
        onVibrationChange = viewModel::onVibrationChange,
        onChooseRingtone = {
            val existing = uiState.ringtoneUri?.let(Uri::parse)
                ?: RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
            ringtonePicker.launch(
                Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Pilih nada alarm")
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                },
            )
        },
        onSaveClick = viewModel::saveAlarm,
        onErrorShown = viewModel::clearError,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddAlarmScreen(
    uiState: AddAlarmUiState,
    onNavigateBack: () -> Unit,
    onDecreaseHour: () -> Unit,
    onIncreaseHour: () -> Unit,
    onDecreaseMinute: () -> Unit,
    onIncreaseMinute: () -> Unit,
    onLabelChange: (String) -> Unit,
    onTargetRepetitionsChange: (String) -> Unit,
    onDayToggle: (AlarmDay) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onChooseRingtone: () -> Unit,
    onSaveClick: () -> Unit,
    onErrorShown: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    
    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            onErrorShown()
        }
    }

    val palette = LocalAppPalette.current
    val bgOutside = palette.backgroundBottom
    val glassPanelSurface = palette.surface.copy(alpha = 0.96f)
    val borderIndigo = palette.border
    val textPrimary = palette.primaryText
    val textSecondary = palette.secondaryText
    val accentOrange = palette.accent
    val accentGreen = palette.accent
    val accentLime = palette.accent
    val controlSurface = palette.surfaceRaised.copy(alpha = 0.74f)

    // Scroll state
    val scrollState = rememberScrollState()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = Color.Transparent,
        modifier = Modifier.background(
            Brush.verticalGradient(listOf(palette.backgroundTop, palette.backgroundMiddle, palette.backgroundBottom)),
        ),
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = accentLime) }
            return@Scaffold
        }

        // Main modal sheet rising from bottom (using semi-transparent navy surface with top corners)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(glassPanelSurface, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .border(1.dp, borderIndigo, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .imePadding()
                    .padding(bottom = 96.dp) // Bottom padding to prevent overlap with floating save deck
            ) {
                // 1. Header (Centered title, close button on the right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(40.dp)) // Equalizer spacer to center the title

                    Text(
                        text = if (uiState.isEditMode) "Edit Alarm" else "Add Alarm",
                        color = textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )

                    // Close circular button on the right (Glass surface, off-white close icon)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(controlSurface, CircleShape)
                            .border(1.dp, borderIndigo, CircleShape)
                            .clickable { onNavigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Batal",
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                ThinDivider(color = borderIndigo)

                // 2. Time Picker Section (Centered rolling picker with glass focus band)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Glass focus band behind the active center digits
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(62.dp)
                                .background(controlSurface, RoundedCornerShape(12.dp))
                                .border(1.dp, borderIndigo, RoundedCornerShape(12.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(0.65f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Hour Column Selector
                            RollingUnitSelector(
                                value = uiState.hour,
                                limit = 24,
                                accentColor = accentOrange,
                                textSecondary = textSecondary,
                                onIncrease = onIncreaseHour,
                                onDecrease = onDecreaseHour
                            )

                            Text(
                                text = ":",
                                color = textSecondary,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Light,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            // Minute Column Selector
                            RollingUnitSelector(
                                value = uiState.minute,
                                limit = 60,
                                accentColor = accentOrange,
                                textSecondary = textSecondary,
                                onIncrease = onIncreaseMinute,
                                onDecrease = onDecreaseMinute
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Countdown text (Secondary text style, no background container)
                    Text(
                        text = "Alarm triggers in tomorrow morning",
                        color = textSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                ThinDivider(color = borderIndigo)

                // 3. Repeat Days Section (Segmented glass control)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Repeat", color = textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        
                        // Segmented glass presets control
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Weekdays", "Every day").forEach { preset ->
                                Box(
                                    modifier = Modifier
                                        .background(controlSurface, RoundedCornerShape(12.dp))
                                        .border(1.dp, borderIndigo, RoundedCornerShape(12.dp))
                                        .clickable {
                                            val targetDays = if (preset == "Weekdays") {
                                                setOf(AlarmDay.MONDAY, AlarmDay.TUESDAY, AlarmDay.WEDNESDAY, AlarmDay.THURSDAY, AlarmDay.FRIDAY)
                                            } else {
                                                AlarmDay.entries.toSet()
                                            }
                                            AlarmDay.entries.forEach { d ->
                                                val shouldBeOn = d in targetDays
                                                val isOn = d in uiState.selectedDays
                                                if (shouldBeOn != isOn) onDayToggle(d)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(preset, color = textSecondary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    // Days Selection
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AlarmDay.entries.forEach { day ->
                            val isSelected = day in uiState.selectedDays
                            val dayLabel = stringResource(day.shortLabelResource)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(if (isSelected) accentLime else controlSurface, CircleShape)
                                    .border(1.dp, if (isSelected) accentLime else borderIndigo, CircleShape)
                                    .semantics {
                                        selected = isSelected
                                        stateDescription = if (isSelected) "Dipilih" else "Tidak dipilih"
                                    }
                                    .clickable(role = Role.Checkbox) { onDayToggle(day) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayLabel.substring(0, 1).uppercase(),
                                    color = if (isSelected) palette.onAccent else textSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                ThinDivider(color = borderIndigo)

                // 4. Alarm Name Row (Inline borderless text field with glass background)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Alarm name", color = textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    
                    Box(
                        modifier = Modifier
                            .background(controlSurface, RoundedCornerShape(8.dp))
                            .border(1.dp, borderIndigo, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        BasicTextField(
                            value = uiState.label,
                            onValueChange = onLabelChange,
                            textStyle = TextStyle(
                                color = textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.End
                            ),
                            cursorBrush = SolidColor(accentLime),
                            decorationBox = { innerTextField ->
                                if (uiState.label.isEmpty()) {
                                    Text(
                                        text = "Morning Alarm",
                                        color = textSecondary.copy(alpha = 0.5f),
                                        fontSize = 16.sp,
                                        modifier = Modifier.width(140.dp),
                                        textAlign = TextAlign.End
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Modifier.width(140.dp)
                        )
                    }
                }

                ThinDivider(color = borderIndigo)

                // 5. Wake-up Challenge Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(controlSurface, RoundedCornerShape(12.dp))
                            .border(1.dp, borderIndigo, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Wake-up challenge", color = textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("The alarm stops after completion", color = textSecondary, style = MaterialTheme.typography.bodySmall)
                        }

                        Text("Squat", color = accentGreen, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }

                    // Repetitions Stepper
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(controlSurface, RoundedCornerShape(16.dp))
                            .border(1.dp, borderIndigo, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Repetitions", color = textPrimary, style = MaterialTheme.typography.bodyMedium)

                        val currentTarget = uiState.targetRepetitions.toIntOrNull() ?: 10
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Minus button
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(glassPanelSurface, CircleShape)
                                    .border(1.dp, borderIndigo, CircleShape)
                                    .clickable {
                                        val newTarget = (currentTarget - 1).coerceAtLeast(1)
                                        onTargetRepetitionsChange(newTarget.toString())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Kurang", tint = textPrimary, modifier = Modifier.size(16.dp))
                            }

                            Text(
                                text = currentTarget.toString(),
                                color = textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            // Plus button
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(glassPanelSurface, CircleShape)
                                    .border(1.dp, borderIndigo, CircleShape)
                                    .clickable {
                                        val newTarget = (currentTarget + 1).coerceAtMost(100)
                                        onTargetRepetitionsChange(newTarget.toString())
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Tambah", tint = textPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                ThinDivider(color = borderIndigo)

                // 6. System alarm ringtone picker
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nada alarm", color = textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                uiState.ringtoneTitle,
                                color = textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(max = 180.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(controlSurface, CircleShape)
                                    .border(1.dp, borderIndigo, CircleShape)
                                    .clickable(onClick = onChooseRingtone),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Pilih nada alarm",
                                    tint = textPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                ThinDivider(color = borderIndigo)

                // 7. Vibration & Snooze row switches (Custom glass switch styling)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Vibration", color = textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        
                        // Custom glass toggle (Track navy semi-translucent, Thumb solid)
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (uiState.isVibrationEnabled) accentLime else controlSurface)
                                .border(1.dp, borderIndigo, RoundedCornerShape(13.dp))
                                .semantics {
                                    stateDescription = if (uiState.isVibrationEnabled) "Aktif" else "Nonaktif"
                                }
                                .clickable(role = Role.Switch) { onVibrationChange(!uiState.isVibrationEnabled) }
                        ) {
                            val align = if (uiState.isVibrationEnabled) Alignment.CenterEnd else Alignment.CenterStart
                            Box(
                                modifier = Modifier
                                    .padding(3.dp)
                                    .size(20.dp)
                                    .background(if (uiState.isVibrationEnabled) palette.onAccent else textSecondary, CircleShape)
                                    .align(align)
                            )
                        }
                    }
                    
                    ThinDivider(color = borderIndigo)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Snooze", color = textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("5 minutes", color = textSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // 8. Bottom Glass Action Container (overlapping at the very bottom)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(glassPanelSurface)
                    .border(1.dp, borderIndigo, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(accentLime, RoundedCornerShape(16.dp))
                        .clickable { onSaveClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.isSaving) "Saving..." else "Create Alarm",
                        color = palette.onAccent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// Rolling selector component for hours & minutes
@Composable
private fun RollingUnitSelector(
    value: Int,
    limit: Int,
    accentColor: Color,
    textSecondary: Color,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Up Arrow
        IconButton(onClick = onIncrease, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Naik", tint = textSecondary)
        }

        // Prev value (dimmed)
        val prev = (value - 1 + limit) % limit
        Text(
            text = "%02d".format(prev),
            color = textSecondary.copy(alpha = 0.35f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Light
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Center Active Selected Value (Large, Bold, Orange Accent)
        Text(
            text = "%02d".format(value),
            color = accentColor,
            fontSize = 38.sp,
            fontWeight = FontWeight.Black
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Next value (dimmed)
        val next = (value + 1) % limit
        Text(
            text = "%02d".format(next),
            color = textSecondary.copy(alpha = 0.35f),
            fontSize = 20.sp,
            fontWeight = FontWeight.Light
        )

        // Down Arrow
        IconButton(onClick = onDecrease, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Turun", tint = textSecondary)
        }
    }
}

private val AlarmDay.shortLabelResource: Int
    get() = when (this) {
        AlarmDay.MONDAY -> R.string.day_monday_short
        AlarmDay.TUESDAY -> R.string.day_tuesday_short
        AlarmDay.WEDNESDAY -> R.string.day_wednesday_short
        AlarmDay.THURSDAY -> R.string.day_thursday_short
        AlarmDay.FRIDAY -> R.string.day_friday_short
        AlarmDay.SATURDAY -> R.string.day_saturday_short
        AlarmDay.SUNDAY -> R.string.day_sunday_short
    }
