package io.github.vlgook.timecharge

/** Колір кільця заряду. */
enum class Tone { NONE, NORMAL, WARN, ALARM }

/**
 * Пороги кольору й «порожнє кільце». Без імпортів Android, щоб їх перевіряли звичайні тести.
 * Ті самі пороги стоять у модулі wear (застосунок годинника і плитка): змінюй обидва файли разом.
 */
object Levels {
    const val WARN = 30
    const val ALARM = 15
    /** Скільки годинник може мовчати, поки його кільце у віджеті ще показує заряд. */
    const val STALE_MS = 20 * 60_000L

    fun tone(level: Int?, charging: Boolean, stale: Boolean = false): Tone = when {
        level == null || stale -> Tone.NONE
        !charging && level <= ALARM -> Tone.ALARM
        !charging && level <= WARN -> Tone.WARN
        else -> Tone.NORMAL
    }

    fun stale(now: Long, at: Long): Boolean = now - at > STALE_MS
}
