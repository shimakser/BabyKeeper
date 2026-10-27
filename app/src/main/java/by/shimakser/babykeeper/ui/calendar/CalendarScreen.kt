package by.shimakser.babykeeper.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import by.shimakser.babykeeper.R
import by.shimakser.babykeeper.data.BabyKeeperRepository
import by.shimakser.babykeeper.data.CareKind
import by.shimakser.babykeeper.ui.RoundIconButton
import by.shimakser.babykeeper.ui.theme.BabyKeeperTheme
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightBackground
import by.shimakser.babykeeper.ui.theme.NightControl
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

private val SleepButton = Color(0xFF7A3336)

@Composable
fun CalendarRoute(
    repository: BabyKeeperRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: CalendarViewModel = viewModel(
        factory = viewModelFactory {
            initializer { CalendarViewModel(repository) }
        },
    )
    val events by viewModel.events.collectAsStateWithLifecycle()
    var mode by remember { mutableStateOf(CalendarMode.WEEK) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var editor by remember { mutableStateOf<CareEditorState?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    val locale = currentLocale()
    val reading = remember(now, locale) { clockReading(now, locale) }
    val slices = remember(events, now) { events.flatMap { eventSlices(it, now) } }
    CalendarScreen(
        mode = mode,
        onMode = { mode = it },
        today = reading.today,
        minutesOfDay = reading.minutesOfDay,
        firstDayOfWeek = reading.firstDayOfWeek,
        slices = slices,
        sleepOpen = events.any { it.kind == CareKind.SLEEP && it.endEpochMillis == null },
        locale = locale,
        onFed = viewModel::fed,
        onAsleep = viewModel::asleep,
        onAwake = viewModel::awake,
        onEdit = { id ->
            events.firstOrNull { it.id == id }?.let { editor = CareEditorState.from(it) }
        },
        onCreate = { day, minute -> editor = CareEditorState.create(day, minute) },
        onBack = onBack,
        modifier = modifier,
    )
    val draft = editor
    if (draft != null) {
        CareEditorDialog(
            state = draft,
            locale = locale,
            anotherSleepOpen = events.any { event ->
                event.kind == CareKind.SLEEP && event.endEpochMillis == null && event.id != draft.id
            },
            onChange = { editor = it },
            onSave = {
                viewModel.save(draft)
                editor = null
            },
            onDelete = {
                draft.id?.let(viewModel::delete)
                editor = null
            },
            onDismiss = { editor = null },
        )
    }
}

@Composable
internal fun CalendarScreen(
    mode: CalendarMode,
    onMode: (CalendarMode) -> Unit,
    today: CivilDay,
    minutesOfDay: Int,
    firstDayOfWeek: Int,
    slices: List<EventSlice>,
    sleepOpen: Boolean,
    locale: Locale,
    onFed: () -> Unit,
    onAsleep: () -> Unit,
    onAwake: () -> Unit,
    onEdit: (Long) -> Unit,
    onCreate: (CivilDay, Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focus by remember { mutableStateOf(today) }
    val centerPage = remember { Int.MAX_VALUE / 2 }
    val pagerState = key(mode) {
        rememberPagerState(initialPage = centerPage, pageCount = { Int.MAX_VALUE })
    }
    val visibleDay = shiftPeriod(focus, mode, pagerState.currentPage - centerPage)
    Scaffold(
        modifier = modifier,
        containerColor = NightBackground,
        contentColor = NightOnBackground,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                )
                Text(
                    text = stringResource(R.string.screen_calendar),
                    modifier = Modifier.padding(start = 16.dp),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            ModeSwitch(
                mode = mode,
                onMode = { next ->
                    if (next == mode) return@ModeSwitch
                    focus = shiftPeriod(focus, mode, pagerState.currentPage - centerPage)
                    onMode(next)
                },
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = periodTitle(mode, visibleDay, firstDayOfWeek, locale),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                beyondViewportPageCount = 1,
            ) { page ->
                val day = shiftPeriod(focus, mode, page - centerPage)
                when (mode) {
                    CalendarMode.DAY -> TimeGrid(
                        days = listOf(day),
                        today = today,
                        minutesOfDay = minutesOfDay,
                        slices = slices,
                        locale = locale,
                        onEdit = onEdit,
                        onCreate = onCreate,
                    )
                    CalendarMode.WEEK -> TimeGrid(
                        days = weekContaining(day, firstDayOfWeek),
                        today = today,
                        minutesOfDay = minutesOfDay,
                        slices = slices,
                        locale = locale,
                        onEdit = onEdit,
                        onCreate = onCreate,
                    )
                    CalendarMode.MONTH -> MonthGrid(
                        month = day,
                        today = today,
                        firstDayOfWeek = firstDayOfWeek,
                        slices = slices,
                        locale = locale,
                        onEdit = onEdit,
                        onCreate = onCreate,
                    )
                }
            }
            MarkButtons(
                sleepOpen = sleepOpen,
                onFed = onFed,
                onAsleep = onAsleep,
                onAwake = onAwake,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun ModeSwitch(
    mode: CalendarMode,
    onMode: (CalendarMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(NightControl)
            .padding(4.dp),
    ) {
        CalendarMode.entries.forEach { option ->
            val selected = option == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) BottleMint else Color.Transparent)
                    .clickable(role = Role.Tab) { onMode(option) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(option.labelRes()),
                    color = if (selected) BottleOnMint else NightOnBackground,
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
    }
}

@Composable
private fun MarkButtons(
    sleepOpen: Boolean,
    onFed: () -> Unit,
    onAsleep: () -> Unit,
    onAwake: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MarkButton(
            label = stringResource(R.string.calendar_fed),
            container = BottleMint,
            content = BottleOnMint,
            onClick = onFed,
            modifier = Modifier.weight(1f),
        )
        MarkButton(
            label = stringResource(R.string.calendar_asleep),
            container = SleepButton,
            content = NightOnBackground,
            enabled = !sleepOpen,
            onClick = onAsleep,
            modifier = Modifier.weight(1f),
        )
        MarkButton(
            label = stringResource(R.string.calendar_awake),
            container = SleepButton,
            content = NightOnBackground,
            enabled = sleepOpen,
            onClick = onAwake,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MarkButton(
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(container)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
            Text(
            text = label,
            color = content.copy(alpha = if (enabled) 1f else 0.45f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

private fun CalendarMode.labelRes(): Int = when (this) {
    CalendarMode.DAY -> R.string.calendar_mode_day
    CalendarMode.WEEK -> R.string.calendar_mode_week
    CalendarMode.MONTH -> R.string.calendar_mode_month
}

@Composable
private fun currentLocale(): Locale {
    val locales = LocalConfiguration.current.locales
    return if (locales.isEmpty) Locale.getDefault() else locales.get(0)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun CalendarScreenPreview() {
    BabyKeeperTheme {
        CalendarScreen(
            mode = CalendarMode.WEEK,
            onMode = {},
            today = CivilDay(2026, 10, 27),
            minutesOfDay = 14 * 60 + 5,
            firstDayOfWeek = Calendar.MONDAY,
            slices = emptyList(),
            sleepOpen = false,
            locale = Locale.forLanguageTag("ru"),
            onFed = {},
            onAsleep = {},
            onAwake = {},
            onEdit = {},
            onCreate = { _, _ -> },
            onBack = {},
        )
    }
}
