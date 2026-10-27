package by.shimakser.babykeeper.ui.calendar

import by.shimakser.babykeeper.data.CareEvent
import by.shimakser.babykeeper.data.CareKind

internal const val FEEDING_MARK_MILLIS = 15 * 60 * 1000L
private const val MAX_SLICE_DAYS = 120

internal data class EventSlice(
    val id: Long,
    val kind: CareKind,
    val day: CivilDay,
    val startMinute: Int,
    val endMinute: Int,
)

internal fun eventSlices(event: CareEvent, nowEpochMillis: Long): List<EventSlice> {
    val start = event.startEpochMillis
    val end = when (event.kind) {
        CareKind.FEEDING -> start + FEEDING_MARK_MILLIS
        CareKind.SLEEP -> event.endEpochMillis ?: nowEpochMillis
    }
    if (end <= start) return emptyList()
    val slices = mutableListOf<EventSlice>()
    var day = civilDayOf(start)
    var guard = 0
    while (guard < MAX_SLICE_DAYS) {
        guard += 1
        val dayStart = epochAt(day, 0)
        val nextDay = shiftDays(day, 1)
        val nextStart = epochAt(nextDay, 0)
        if (dayStart >= end) break
        val sliceStart = maxOf(start, dayStart)
        val sliceEnd = minOf(end, nextStart)
        if (sliceEnd > sliceStart) {
            val startMinute = if (sliceStart <= dayStart) 0 else minuteOfDay(sliceStart)
            val endMinute = if (sliceEnd >= nextStart) 24 * 60 else minuteOfDay(sliceEnd)
            if (endMinute > startMinute) {
                slices += EventSlice(
                    id = event.id,
                    kind = event.kind,
                    day = day,
                    startMinute = startMinute,
                    endMinute = endMinute,
                )
            }
        }
        day = nextDay
    }
    return slices
}
