package io.github.vlgook.timecharge.wear

import io.github.vlgook.timecharge.shared.Levels
import io.github.vlgook.timecharge.shared.Tone
import org.junit.Assert.assertEquals
import org.junit.Test

/** Колір кілець у застосунку годинника і плитці (спільні пороги з модуля :shared). */
class LevelsTest {
    @Test fun thresholds() {
        assertEquals(Tone.NORMAL, Levels.tone(31, false))
        assertEquals(Tone.WARN, Levels.tone(30, false))
        assertEquals(Tone.WARN, Levels.tone(16, false))
        assertEquals(Tone.ALARM, Levels.tone(15, false))
        assertEquals(Tone.ALARM, Levels.tone(0, false))
        assertEquals(Tone.NORMAL, Levels.tone(5, true))
        assertEquals(Tone.NONE, Levels.tone(null, false))
    }

    @Test fun sameThresholdsAsPhone() {
        assertEquals(30, Levels.WARN)
        assertEquals(15, Levels.ALARM)
    }
}
