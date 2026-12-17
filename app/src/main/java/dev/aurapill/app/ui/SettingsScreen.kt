package dev.aurapill.app.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.aurapill.app.R
import dev.aurapill.app.core.OemBatteryHelper
import dev.aurapill.app.core.PermissionChecker
import dev.aurapill.app.core.TestNotificationHelper
import dev.aurapill.app.data.AuraSettings
import dev.aurapill.app.data.EdgeColorPresets
import dev.aurapill.app.data.ThemeMode
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AuraSettings,
    permissions: PermissionStatus,
    currentLanguageTag: String,
    viewModel: MainViewModel,
    onOpenAppFilter: () -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val oemGuidance = OemBatteryHelper.getGuidance()

    var pickingQuietStart by remember { mutableStateOf(false) }
    var pickingQuietEnd by remember { mutableStateOf(false) }

    val postNotifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            postDelayedTest(context)
            Toast.makeText(context, context.getString(R.string.test_notification_sent), Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (permissions.allRequiredGranted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (permissions.allRequiredGranted) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.Warning
                                },
                                contentDescription = null
                            )
                            Text(
                                text = stringResource(
                                    if (permissions.allRequiredGranted) R.string.status_active
                                    else R.string.status_inactive
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Switch(
                            checked = settings.masterEnabled,
                            onCheckedChange = viewModel::setMasterEnabled
                        )
                    }

                    Button(
                        onClick = {
                            if (!permissions.allRequiredGranted) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.test_notification_need_listener),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else if (!PermissionChecker.hasPostNotificationsPermission(context)) {
                                postNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                postDelayedTest(context)
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.test_notification_sent),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.test_notification))
                    }
                }
            }

            SectionHeader(stringResource(R.string.section_pill))
            Card {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.pill_duration_label, settings.pillDurationSec),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = settings.pillDurationSec.toFloat(),
                        onValueChange = { viewModel.setPillDurationSec(it.roundToInt()) },
                        valueRange = 2f..10f,
                        steps = 7
                    )
                }
            }

            SectionHeader(stringResource(R.string.section_edge))
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ToggleRow(
                        label = stringResource(R.string.edge_enable),
                        checked = settings.edgeLightingEnabled,
                        onCheckedChange = viewModel::setEdgeLightingEnabled
                    )

                    if (settings.edgeLightingEnabled) {
                        HorizontalDivider()
                        ToggleRow(
                            label = stringResource(R.string.edge_auto_color),
                            checked = settings.edgeAutoColor,
                            onCheckedChange = viewModel::setEdgeAutoColor
                        )

                        if (!settings.edgeAutoColor) {
                            Text(
                                text = stringResource(R.string.edge_custom_color),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                EdgeColorPresets.swatches.forEach { argb ->
                                    val selected = settings.edgeCustomColorArgb == argb
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                },
                                                shape = CircleShape
                                            )
                                            .clickable { viewModel.setEdgeCustomColor(argb) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.edge_speed_label, settings.edgeSpeed),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.edgeSpeed,
                            onValueChange = { viewModel.setEdgeSpeed((it * 2f).roundToInt() / 2f) },
                            valueRange = 0.5f..3.0f,
                            steps = 4
                        )

                        Text(
                            text = stringResource(R.string.edge_thickness_label, settings.edgeThicknessDp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.edgeThicknessDp.toFloat(),
                            onValueChange = { viewModel.setEdgeThicknessDp(it.roundToInt()) },
                            valueRange = 3f..14f,
                            steps = 10
                        )

                        Text(
                            text = stringResource(R.string.edge_duration_label, settings.edgeDurationSec),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.edgeDurationSec.toFloat(),
                            onValueChange = { viewModel.setEdgeDurationSec(it.roundToInt()) },
                            valueRange = 2f..10f,
                            steps = 7
                        )
                    }
                }
            }

            SectionHeader(stringResource(R.string.section_rules))
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAppFilter)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.per_app_filter),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = stringResource(R.string.per_app_filter_sub, settings.disabledPackages.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null
                        )
                    }

                    HorizontalDivider()
                    ToggleRow(
                        label = stringResource(R.string.only_screen_off),
                        checked = settings.onlyWhenScreenOff,
                        onCheckedChange = viewModel::setOnlyWhenScreenOff
                    )
                    ToggleRow(
                        label = stringResource(R.string.pocket_mode),
                        checked = settings.pocketMode,
                        onCheckedChange = viewModel::setPocketMode
                    )
                    ToggleRow(
                        label = stringResource(R.string.respect_dnd),
                        checked = settings.respectDnd,
                        onCheckedChange = viewModel::setRespectDnd
                    )
                    ToggleRow(
                        label = stringResource(R.string.hide_fullscreen),
                        checked = settings.hideInFullscreen,
                        onCheckedChange = viewModel::setHideInFullscreen
                    )
                    ToggleRow(
                        label = stringResource(R.string.pause_battery_saver),
                        checked = settings.pauseInBatterySaver,
                        onCheckedChange = viewModel::setPauseInBatterySaver
                    )
                    ToggleRow(
                        label = stringResource(R.string.quiet_hours),
                        checked = settings.quietHoursEnabled,
                        onCheckedChange = viewModel::setQuietHoursEnabled
                    )

                    if (settings.quietHoursEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { pickingQuietStart = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.quiet_start, formatMinutes(settings.quietStartMinutes)))
                            }
                            OutlinedButton(
                                onClick = { pickingQuietEnd = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.quiet_end, formatMinutes(settings.quietEndMinutes)))
                            }
                        }
                    }
                }
            }

            SectionHeader(stringResource(R.string.section_appearance))
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.language_label),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = currentLanguageTag == "en",
                            onClick = { viewModel.setLanguage("en") },
                            label = { Text(stringResource(R.string.lang_english)) }
                        )
                        FilterChip(
                            selected = currentLanguageTag == "hi",
                            onClick = { viewModel.setLanguage("hi") },
                            label = { Text(stringResource(R.string.lang_hindi)) }
                        )
                    }

                    Text(
                        text = stringResource(R.string.theme_label),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                            label = { Text(stringResource(R.string.theme_system)) }
                        )
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                            label = { Text(stringResource(R.string.theme_light)) }
                        )
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.DARK,
                            onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                            label = { Text(stringResource(R.string.theme_dark)) }
                        )
                    }
                }
            }

            SectionHeader(stringResource(R.string.section_system))
            Card {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.oem_battery_title, oemGuidance.brandLabel),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (currentLanguageTag == "hi") {
                            oemGuidance.stepsHindi
                        } else {
                            oemGuidance.stepsEnglish
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { OemBatteryHelper.openOemBatterySettings(context) }
                        ) {
                            Text(stringResource(R.string.oem_open_settings))
                        }
                        OutlinedButton(onClick = onOpenOnboarding) {
                            Text(stringResource(R.string.setup_permissions_btn))
                        }
                    }
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.privacy_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.lockscreen_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (pickingQuietStart) {
        QuietTimePickerDialog(
            initialMinutes = settings.quietStartMinutes,
            onDismiss = { pickingQuietStart = false },
            onConfirm = { mins ->
                viewModel.setQuietHoursRange(mins, settings.quietEndMinutes)
                pickingQuietStart = false
            }
        )
    }

    if (pickingQuietEnd) {
        QuietTimePickerDialog(
            initialMinutes = settings.quietEndMinutes,
            onDismiss = { pickingQuietEnd = false },
            onConfirm = { mins ->
                viewModel.setQuietHoursRange(settings.quietStartMinutes, mins)
                pickingQuietEnd = false
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietTimePickerDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
        text = { TimePicker(state = state) }
    )
}

private fun postDelayedTest(context: android.content.Context) {
    val app = context.applicationContext
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
        { TestNotificationHelper.postTestNotification(app) },
        5_000L
    )
}

private fun formatMinutes(totalMinutes: Int): String {
    val h = (totalMinutes / 60).coerceIn(0, 23)
    val m = (totalMinutes % 60).coerceIn(0, 59)
    return String.format(Locale.US, "%02d:%02d", h, m)
}
