package io.github.vlgook.timecharge.wear

/** Колір кільця заряду. */
enum class Tone { NONE, NORMAL, WARN, ALARM }

/**
 * Пороги кольору для застосунку годинника і плитки. Без імпортів Android, щоб їх перевіряли звичайні тести.
 * Ті самі пороги стоять у модулі app (віджет): змінюй обидва файли разом.
 */
object Levels {
    const val WARN = 30
    const val ALARM = 15

    fun tone(level: Int?, charging: Boolean): Tone = when {
        level == null -> Tone.NONE
        !charging && level <= ALARM -> Tone.ALARM
        !charging && level <= WARN -> Tone.WARN
        else -> Tone.NORMAL
    }
}
