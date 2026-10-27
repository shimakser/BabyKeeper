@file:OptIn(ExperimentalMaterial3Api::class)

package by.shimakser.babykeeper.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.CareEvent
import by.shimakser.babykeeper.data.CareKind
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightControl
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import java.util.Locale

private const val HOUR_MILLIS = 60 * 60 * 1000L

internal data class CareEditorState(
    val id: Long?,
    val kind: CareKind,
    val startEpochMillis: Long,
    val endEpochMillis: Long?,
    val kindLocked: Boolean,
) {
    companion object {
        fun from(event: CareEvent): CareEditorState = CareEditorState(
            id = event.id,
            kind = event.kind,
            startEpochMillis = event.startEpochMillis,
            endEpochMillis = event.endEpochMillis,
            kindLocked = true,
        )

        fun create(day: CivilDay, minuteOfDay: Int): CareEditorState = CareEditorState(
            id = null,
            kind = CareKind.FEEDING,
            startEpochMillis = epochAt(day, minuteOfDay),
            endEpochMillis = null,
            kindLocked = false,
        )
    }
}

private enum class ClockTarget {
    START,
    END,
}

@Composable
internal fun CareEditorDialog(
    state: CareEditorState,
    locale: Locale,
    anotherSleepOpen: Boolean,
    onChange: (CareEditorState) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var picking by remember { mutableStateOf<ClockTarget?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightControl,
        titleContentColor = NightOnBackground,
        textContentColor = NightOnBackground,
        title = {
            Text(
                text = stringResource(
                    if (state.kind == CareKind.FEEDING) R.string.calendar_fed else R.string.calendar_asleep,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!state.kindLocked) {
                    KindSwitch(kind = state.kind, onKind = { kind -> onChange(state.withKind(kind)) })
                }
                MomentField(
                    label = stringResource(
                        if (state.kind == CareKind.FEEDING) R.string.calendar_time else R.string.calendar_asleep,
                    ),
                    epochMillis = state.startEpochMillis,
                    locale = locale,
                    onShiftDay = { days ->
                        onChange(state.copy(startEpochMillis = shiftEpochDays(state.startEpochMillis, days)))
                    },
                    onPickTime = { picking = ClockTarget.START },
                )
                if (state.kind == CareKind.SLEEP) {
                    SleepEndField(
                        state = state,
                        locale = locale,
                        anotherSleepOpen = anotherSleepOpen,
                        onChange = onChange,
                        onPickTime = { picking = ClockTarget.END },
                    )
                }
                if (state.id != null) {
                    TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.calendar_delete), color = SleepMarkColor)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(stringResource(R.string.calendar_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.calendar_cancel))
            }
        },
    )
    val target = picking
    if (target != null) {
        val epoch = if (target == ClockTarget.START) {
            state.startEpochMillis
        } else {
            state.endEpochMillis ?: state.startEpochMillis
        }
        ClockDialog(
            epochMillis = epoch,
            onConfirm = { hour, minute ->
                onChange(state.withClock(target, hour, minute))
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

@Composable
private fun KindSwitch(
    kind: CareKind,
    onKind: (CareKind) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(NightOnBackground.copy(alpha = 0.08f))
            .padding(4.dp),
    ) {
        CareKind.entries.forEach { option ->
            val selected = option == kind
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) BottleMint else Color.Transparent)
                    .clickable(role = Role.Tab) { onKind(option) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        if (option == CareKind.FEEDING) R.string.calendar_fed else R.string.calendar_asleep,
                    ),
                    color = if (selected) BottleOnMint else NightOnBackground,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun SleepEndField(
    state: CareEditorState,
    locale: Locale,
    anotherSleepOpen: Boolean,
    onChange: (CareEditorState) -> Unit,
    onPickTime: () -> Unit,
) {
    val stillAsleep = state.endEpochMillis == null
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.calendar_still_asleep))
        Switch(
            checked = stillAsleep,
            enabled = !anotherSleepOpen || stillAsleep,
            onCheckedChange = { open ->
                onChange(
                    state.copy(
                        endEpochMillis = if (open) null else state.startEpochMillis + HOUR_MILLIS,
                    ),
                )
            },
        )
    }
    if (!stillAsleep) {
        MomentField(
            label = stringResource(R.string.calendar_awake),
            epochMillis = state.endEpochMillis ?: state.startEpochMillis,
            locale = locale,
            onShiftDay = { days ->
                val end = state.endEpochMillis ?: return@MomentField
                onChange(state.copy(endEpochMillis = shiftEpochDays(end, days)))
            },
            onPickTime = onPickTime,
        )
    }
}

@Composable
private fun MomentField(
    label: String,
    epochMillis: Long,
    locale: Locale,
    onShiftDay: (Int) -> Unit,
    onPickTime: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = { onShiftDay(-1) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.calendar_previous_day),
                    tint = NightOnBackground,
                )
            }
            Text(
                text = formatShortDay(epochMillis, locale),
                style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = { onShiftDay(1) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.calendar_next_day),
                    tint = NightOnBackground,
                )
            }
        }
        TextButton(onClick = onPickTime, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = formatClock(epochMillis),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
private fun ClockDialog(
    epochMillis: Long,
    onConfirm: (hour: Int, minute: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val minute = minuteOfDay(epochMillis)
    val state = rememberTimePickerState(
        initialHour = minute / 60,
        initialMinute = minute % 60,
        is24Hour = true,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightControl,
        titleContentColor = NightOnBackground,
        textContentColor = NightOnBackground,
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text(stringResource(R.string.calendar_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.calendar_cancel))
            }
        },
        text = { TimePicker(state = state) },
    )
}

private fun CareEditorState.withKind(kind: CareKind): CareEditorState {
    if (kind == CareKind.FEEDING) {
        return copy(kind = kind, endEpochMillis = null)
    }
    return copy(kind = kind, endEpochMillis = endEpochMillis ?: startEpochMillis + HOUR_MILLIS)
}

private fun CareEditorState.withClock(target: ClockTarget, hour: Int, minute: Int): CareEditorState =
    when (target) {
        ClockTarget.START -> copy(startEpochMillis = withClock(startEpochMillis, hour, minute))
        ClockTarget.END -> copy(
            endEpochMillis = withClock(endEpochMillis ?: startEpochMillis, hour, minute),
        )
    }

private val SleepMarkColor = androidx.compose.ui.graphics.Color(0xFFE15D55)
