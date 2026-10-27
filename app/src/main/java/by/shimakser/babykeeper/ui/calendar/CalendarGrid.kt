package by.shimakser.babykeeper.ui.calendar

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.shimakser.babykeeper.data.CareKind
import by.shimakser.babykeeper.ui.theme.BottleMint
import by.shimakser.babykeeper.ui.theme.BottleOnMint
import by.shimakser.babykeeper.ui.theme.NightOnBackground
import by.shimakser.babykeeper.ui.theme.SleepMark
import java.util.Locale

internal val HourHeight = 48.dp
private val HourGutter = 44.dp
private val GridLine = NightOnBackground.copy(alpha = 0.14f)
private val HalfHourLine = NightOnBackground.copy(alpha = 0.07f)
private val TodayWash = BottleMint.copy(alpha = 0.08f)
private val MonthNumberSize = 16.dp
private val MonthChipRow = 14.dp

@Composable
internal fun TimeGrid(
    days: List<CivilDay>,
    today: CivilDay,
    minutesOfDay: Int,
    slices: List<EventSlice>,
    locale: Locale,
    onEdit: (Long) -> Unit,
    onCreate: (CivilDay, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    var aligned by remember(days) { mutableStateOf(false) }
    LaunchedEffect(days, scrollState.maxValue) {
        if (aligned || scrollState.maxValue == 0) return@LaunchedEffect
        val hourPx = with(density) { HourHeight.toPx() }
        val target = ((minutesOfDay / 60f) - 1.5f) * hourPx
        scrollState.scrollTo(target.toInt().coerceIn(0, scrollState.maxValue))
        aligned = true
    }
    Column(modifier = modifier.fillMaxSize()) {
        DayHeaderRow(days = days, today = today, locale = locale)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
        ) {
            Row(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 24.dp)
                    .height(HourHeight * 24)
                    .fillMaxWidth(),
            ) {
                HourLabels()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    TimeCanvas(
                        days = days,
                        today = today,
                        minutesOfDay = minutesOfDay,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Row(modifier = Modifier.fillMaxSize()) {
                        days.forEach { day ->
                            DayColumn(
                                day = day,
                                slices = slices.filter { it.day == day },
                                onEdit = onEdit,
                                onCreate = onCreate,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MonthGrid(
    month: CivilDay,
    today: CivilDay,
    firstDayOfWeek: Int,
    slices: List<EventSlice>,
    locale: Locale,
    onEdit: (Long) -> Unit,
    onCreate: (CivilDay, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cells = monthCells(month, firstDayOfWeek)
    val weeks = cells.chunked(7)
    val labels = weekdayLabels(firstDayOfWeek, locale)
    Column(modifier = modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            labels.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    color = NightOnBackground.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        weeks.forEach { week ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                week.forEach { day ->
                    MonthCell(
                        day = day,
                        inMonth = day.year == month.year && day.month == month.month,
                        today = day == today,
                        slices = slices.filter { it.day == day },
                        onEdit = onEdit,
                        onCreate = onCreate,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayHeaderRow(
    days: List<CivilDay>,
    today: CivilDay,
    locale: Locale,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(HourGutter))
        days.forEach { day ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = shortWeekday(day, locale),
                    color = NightOnBackground.copy(alpha = if (day == today) 1f else 0.6f),
                    style = MaterialTheme.typography.labelMedium,
                )
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (day == today) BottleMint else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = day.dayOfMonth.toString(),
                        color = if (day == today) BottleOnMint else NightOnBackground,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    )
                }
            }
        }
    }
}

@Composable
private fun HourLabels() {
    Column(modifier = Modifier.width(HourGutter)) {
        repeat(24) { hour ->
            Box(
                modifier = Modifier
                    .height(HourHeight)
                    .fillMaxWidth(),
            ) {
                Text(
                    text = "%02d".format(hour),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = (-7).dp)
                        .padding(end = 8.dp),
                    color = NightOnBackground.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

@Composable
private fun TimeCanvas(
    days: List<CivilDay>,
    today: CivilDay,
    minutesOfDay: Int,
    modifier: Modifier = Modifier,
) {
    val todayIndex = days.indexOf(today)
    Canvas(modifier = modifier) {
        val hourPx = size.height / 24f
        val columnWidth = size.width / days.size
        if (days.size > 1 && todayIndex >= 0) {
            drawRect(
                color = TodayWash,
                topLeft = Offset(todayIndex * columnWidth, 0f),
                size = Size(columnWidth, size.height),
            )
        }
        for (hour in 0..24) {
            val y = hour * hourPx
            drawLine(
                color = GridLine,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
            if (hour < 24) {
                drawLine(
                    color = HalfHourLine,
                    start = Offset(0f, y + hourPx / 2f),
                    end = Offset(size.width, y + hourPx / 2f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }
        for (index in 1 until days.size) {
            val x = index * columnWidth
            drawLine(
                color = GridLine,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1.dp.toPx(),
            )
        }
        if (todayIndex >= 0) {
            val y = size.height * (minutesOfDay / (24f * 60f))
            val left = todayIndex * columnWidth
            drawLine(
                color = BottleMint,
                start = Offset(left, y),
                end = Offset(left + columnWidth, y),
                strokeWidth = 2.dp.toPx(),
            )
            drawCircle(
                color = BottleMint,
                radius = 4.dp.toPx(),
                center = Offset(left + 4.dp.toPx(), y),
            )
        }
    }
}

@Composable
private fun MonthCell(
    day: CivilDay,
    inMonth: Boolean,
    today: Boolean,
    slices: List<EventSlice>,
    onEdit: (Long) -> Unit,
    onCreate: (CivilDay, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ordered = slices.sortedBy { it.startMinute }
    BoxWithConstraints(
        modifier = modifier
            .padding(horizontal = 1.dp, vertical = 1.dp)
            .pointerInput(day, ordered) {
                detectPlainTap { offset ->
                    val numberPx = MonthNumberSize.toPx()
                    val rowPx = MonthChipRow.toPx()
                    val placed = monthChipPlacement(ordered, monthSlots(size.height.toDp()))
                    if (offset.y < numberPx) {
                        onCreate(day, 12 * 60)
                        return@detectPlainTap
                    }
                    val index = ((offset.y - numberPx) / rowPx).toInt()
                    if (index in placed.indices) {
                        onEdit(placed[index].id)
                    } else if (index != placed.size) {
                        onCreate(day, 12 * 60)
                    }
                }
            },
    ) {
        val placed = monthChipPlacement(ordered, monthSlots(maxHeight))
        val overflow = placed.size < ordered.size
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (today) BottleMint else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = day.dayOfMonth.toString(),
                    color = when {
                        today -> BottleOnMint
                        inMonth -> NightOnBackground
                        else -> NightOnBackground.copy(alpha = 0.35f)
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                )
            }
            placed.forEach { slice ->
                MonthChip(
                    slice = slice,
                    inMonth = inMonth,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            if (overflow) {
                Text(
                    text = "···",
                    color = NightOnBackground.copy(alpha = if (inMonth) 0.6f else 0.3f),
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                )
            }
        }
    }
}

@Composable
private fun MonthChip(
    slice: EventSlice,
    inMonth: Boolean,
    modifier: Modifier = Modifier,
) {
    val feeding = slice.kind == CareKind.FEEDING
    Text(
        text = "%02d:%02d".format(slice.startMinute / 60, slice.startMinute % 60),
        modifier = modifier
            .fillMaxWidth()
            .height(13.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (feeding) BottleMint else SleepMark)
            .padding(horizontal = 2.dp),
        color = (if (feeding) BottleOnMint else NightOnBackground).copy(alpha = if (inMonth) 1f else 0.45f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontFeatureSettings = "tnum",
        ),
    )
}

@Composable
private fun DayColumn(
    day: CivilDay,
    slices: List<EventSlice>,
    onEdit: (Long) -> Unit,
    onCreate: (CivilDay, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier.pointerInput(day, slices) {
            detectPlainTap { offset ->
                val minute = ((offset.y / size.height) * 24 * 60).toInt().coerceIn(0, 24 * 60 - 1)
                val hit = slices
                    .sortedBy { if (it.kind == CareKind.SLEEP) 0 else 1 }
                    .lastOrNull { minute >= it.startMinute && minute < it.endMinute }
                if (hit != null) onEdit(hit.id) else onCreate(day, minute)
            }
        },
    ) {
        val ordered = slices.sortedBy { if (it.kind == CareKind.SLEEP) 0 else 1 }
        ordered.forEach { slice ->
            val top = maxHeight * (slice.startMinute / (24f * 60f))
            val markHeight = (maxHeight * ((slice.endMinute - slice.startMinute) / (24f * 60f)))
                .coerceAtLeast(8.dp)
            val feeding = slice.kind == CareKind.FEEDING
            Box(
                modifier = Modifier
                    .offset(y = top)
                    .fillMaxWidth()
                    .padding(horizontal = if (feeding) 8.dp else 3.dp)
                    .height(markHeight)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (feeding) BottleMint else SleepMark),
            )
        }
    }
}

private fun monthSlots(height: androidx.compose.ui.unit.Dp): Int =
    ((height - MonthNumberSize) / MonthChipRow).toInt().coerceAtLeast(0)

private fun monthChipPlacement(events: List<EventSlice>, slots: Int): List<EventSlice> {
    if (slots <= 0 || events.isEmpty()) return emptyList()
    return if (events.size > slots) events.take((slots - 1).coerceAtLeast(0)) else events
}

private suspend fun PointerInputScope.detectPlainTap(onTap: (Offset) -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val start = down.position
        val pointerId = down.id
        var exceeded = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == pointerId } ?: return@awaitEachGesture
            val dx = change.position.x - start.x
            val dy = change.position.y - start.y
            val slop = viewConfiguration.touchSlop
            if (!exceeded && dx * dx + dy * dy > slop * slop) {
                exceeded = true
            }
            if (!change.pressed && change.previousPressed) {
                if (!exceeded) onTap(change.position)
                return@awaitEachGesture
            }
        }
    }
}
