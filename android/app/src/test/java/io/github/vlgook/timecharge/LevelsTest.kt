package io.github.vlgook.timecharge

import io.github.vlgook.timecharge.shared.Levels
import io.github.vlgook.timecharge.shared.Tone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Колір кільця у віджеті (спільні пороги з модуля :shared). */
class LevelsTest {
    @Test fun thresholds() {
        assertEquals(Tone.NORMAL, Levels.tone(31, false))
        assertEquals(Tone.WARN, Levels.tone(30, false))
        assertEquals(Tone.WARN, Levels.tone(16, false))
        assertEquals(Tone.ALARM, Levels.tone(15, false))
        assertEquals(Tone.ALARM, Levels.tone(0, false))
    }

    @Test fun chargingIsNeverWarning() {
        assertEquals(Tone.NORMAL, Levels.tone(5, true))
        assertEquals(Tone.NORMAL, Levels.tone(30, true))
    }

    @Test fun unknownOrStaleIsEmpty() {
        assertEquals(Tone.NONE, Levels.tone(null, false))
        assertEquals(Tone.NONE, Levels.tone(80, false, stale = true))
        assertEquals(Tone.NONE, Levels.tone(10, true, stale = true))
    }

    @Test fun emptyRingAfterTwentyMinutes() {
        val at = 1_000_000L
        assertFalse(Levels.stale(at + 20 * 60_000L, at))
        assertTrue(Levels.stale(at + 20 * 60_000L + 1, at))
        // годинник ще жодного разу не відповідав: час останньої відповіді 0
        assertTrue(Levels.stale(1_767_000_000_000L, 0))
    }
}
