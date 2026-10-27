package by.shimakser.babykeeper.data

private const val MIN_SLEEP_MILLIS = 60 * 1000L

internal fun openSleep(events: List<CareEvent>): CareEvent? =
    events.lastOrNull { it.kind == CareKind.SLEEP && it.endEpochMillis == null }

internal fun applyFed(events: List<CareEvent>, at: Long, id: Long): List<CareEvent> =
    events + CareEvent(id = id, kind = CareKind.FEEDING, startEpochMillis = at, endEpochMillis = null)

internal fun applyAsleep(events: List<CareEvent>, at: Long, id: Long): List<CareEvent> {
    if (openSleep(events) != null) return events
    return events + CareEvent(id = id, kind = CareKind.SLEEP, startEpochMillis = at, endEpochMillis = null)
}

internal fun applyAwake(events: List<CareEvent>, at: Long): List<CareEvent> {
    val open = openSleep(events) ?: return events
    val end = if (at > open.startEpochMillis) at else open.startEpochMillis + MIN_SLEEP_MILLIS
    return events.map { event ->
        if (event.id == open.id) event.copy(endEpochMillis = end) else event
    }
}

internal fun withoutEvent(events: List<CareEvent>, id: Long): List<CareEvent> =
    events.filterNot { it.id == id }

internal fun applyFeedingEdit(events: List<CareEvent>, id: Long?, at: Long, newId: Long): List<CareEvent> {
    if (id == null) return applyFed(events, at, newId)
    return events.map { event ->
        if (event.id == id && event.kind == CareKind.FEEDING) {
            event.copy(startEpochMillis = at)
        } else {
            event
        }
    }
}

internal fun applySleepEdit(
    events: List<CareEvent>,
    id: Long?,
    start: Long,
    end: Long?,
    newId: Long,
): List<CareEvent> {
    val anotherOpen = events.any { event ->
        event.kind == CareKind.SLEEP && event.endEpochMillis == null && event.id != id
    }
    val normalizedEnd = when {
        end == null && anotherOpen -> start + MIN_SLEEP_MILLIS
        end == null -> null
        end <= start -> start + MIN_SLEEP_MILLIS
        else -> end
    }
    if (id == null) {
        return events + CareEvent(
            id = newId,
            kind = CareKind.SLEEP,
            startEpochMillis = start,
            endEpochMillis = normalizedEnd,
        )
    }
    return events.map { event ->
        if (event.id == id && event.kind == CareKind.SLEEP) {
            event.copy(startEpochMillis = start, endEpochMillis = normalizedEnd)
        } else {
            event
        }
    }
}
