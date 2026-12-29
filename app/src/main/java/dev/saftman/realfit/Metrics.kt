package dev.saftman.realfit

import kotlin.math.*

data class Pulse(val bpm: Int, val rr: List<Double>)

fun parsePulse(data: ByteArray): Pulse? {
    if (data.size < 2) return null
    val flags = data[0].toInt()
    if (flags and 6 == 4) return null // Contact supported but lost
    var i = 1
    fun byte() = data[i++].toInt() and 255
    fun word() = byte() + 256 * byte()
    if (flags and 1 != 0 && data.size < 3) return null
    val bpm = if (flags and 1 == 0) byte() else word()
    if (flags and 8 != 0) i += 2
    val remaining = data.size - i
    val hasRR = flags and 16 != 0
    if (bpm !in 20..250 || remaining % 2 != 0 ||
        (if (hasRR) remaining < 2 else remaining != 0)) return null
    return Pulse(bpm, List(remaining / 2) { word() * 1000.0 / 1024 })
}

class RrWindow {
    private val samples = ArrayDeque<Double>()

    fun update(values: List<Double>): Int? {
        if (values.isEmpty()) samples.clear()
        for (ms in values) {
            val previous = samples.lastOrNull()
            if (ms !in 300.0..2000.0 ||
                (previous != null && abs(ms - previous) > previous * .2)) {
                samples.clear()
                continue
            }
            samples.addLast(ms)
            if (samples.size > 60) samples.removeFirst()
        }
        if (samples.size < 30) return null
        return sqrt(samples.zipWithNext { a, b -> (a-b).pow(2) }.average()).roundToInt()
    }
}

data class Level(val number: Int, val fraction: Float, val remaining: Long)

fun level(seconds: Long, minutes: Int = 300): Level {
    require(minutes in 1..10080)
    val bounds = listOf(0L, minutes * 6L, minutes * 24L, minutes * 60L)
    val index = bounds.indexOfLast { seconds >= it }.coerceAtLeast(0)
    val target = bounds.getOrNull(index + 1) ?: return Level(4, 1f, 0)
    return Level(index + 1, (seconds - bounds[index]).coerceAtLeast(0).toFloat() /
        (target - bounds[index]), target - seconds)
}

fun averageSpeed(meters: Double?, seconds: Long): Double? =
    if (meters == null || !meters.isFinite() || meters <= 0 || seconds <= 0) null
    else meters * 3.6 / seconds

fun historyAverageSpeed(workouts: List<Workout>): Double? {
    val recorded = workouts.filter { it.finished && averageSpeed(it.meters,it.seconds) != null }
    return averageSpeed(recorded.sumOf { it.meters ?: 0.0 },recorded.sumOf { it.seconds })
}

fun weeklySeconds(workouts: List<Workout>, kind: String, today: java.time.LocalDate,
                  zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long {
    val start = today.minusDays(6).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return workouts.filter { it.finished && it.kind == kind && it.start in start until end }
        .sumOf { it.seconds }
}

fun activeDays(workouts: List<Workout>, today: java.time.LocalDate,
               zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Int {
    val range = today.minusDays(6)..today
    return workouts.asSequence().filter { it.finished && it.seconds > 0 }
        .map { java.time.Instant.ofEpochMilli(it.start).atZone(zone).toLocalDate() }
        .filter { it in range }.distinct().count()
}
