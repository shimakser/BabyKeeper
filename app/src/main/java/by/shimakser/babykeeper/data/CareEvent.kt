package by.shimakser.babykeeper.data

enum class CareKind {
    FEEDING,
    SLEEP,
}

data class CareEvent(
    val id: Long,
    val kind: CareKind,
    val startEpochMillis: Long,
    val endEpochMillis: Long?,
)

internal fun encodeCareEvents(events: List<CareEvent>): String =
    events.joinToString("\n") { event ->
        val end = event.endEpochMillis?.toString().orEmpty()
        "${event.id}|${event.kind.name}|${event.startEpochMillis}|$end"
    }

internal fun decodeCareEvents(stored: String?): List<CareEvent> {
    if (stored.isNullOrBlank()) return emptyList()
    return stored.lineSequence()
        .mapNotNull { line -> decodeCareEvent(line) }
        .sortedWith(compareBy({ it.startEpochMillis }, { it.id }))
        .toList()
}

internal fun nextEventId(events: List<CareEvent>, now: Long): Long {
    val maxId = events.maxOfOrNull { it.id } ?: 0L
    return maxOf(now, maxId + 1L)
}

private fun decodeCareEvent(line: String): CareEvent? {
    val parts = line.split('|')
    if (parts.size != 4) return null
    val id = parts[0].toLongOrNull() ?: return null
    val kind = CareKind.entries.firstOrNull { it.name == parts[1] } ?: return null
    val start = parts[2].toLongOrNull() ?: return null
    val end = parts[3].toLongOrNull()
    return CareEvent(id = id, kind = kind, startEpochMillis = start, endEpochMillis = end)
}
