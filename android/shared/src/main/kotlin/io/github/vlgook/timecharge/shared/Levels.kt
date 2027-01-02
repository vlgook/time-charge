package io.github.vlgook.timecharge.shared

/** Колір кільця заряду. */
enum class Tone { NONE, NORMAL, WARN, ALARM }

/** Пороги кольору й «порожнє кільце», спільні для телефона (віджет) і годинника (застосунок і плитка). */
object Levels {
    const val WARN = 30
    const val ALARM = 15
    /** Скільки пристрій може мовчати, поки його кільце ще показує заряд. */
    const val STALE_MS = 20 * 60_000L

    fun tone(level: Int?, charging: Boolean, stale: Boolean = false): Tone = when {
        level == null || stale -> Tone.NONE
        !charging && level <= ALARM -> Tone.ALARM
        !charging && level <= WARN -> Tone.WARN
        else -> Tone.NORMAL
    }

    fun stale(now: Long, at: Long): Boolean = at <= 0L || now - at > STALE_MS
}
