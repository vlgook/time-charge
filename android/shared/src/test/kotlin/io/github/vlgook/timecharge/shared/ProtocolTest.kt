package io.github.vlgook.timecharge.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Спільний протокол між телефоном і годинником. Рядки записано буквально,
 * бо на одному з пристроїв може стояти старіша версія.
 */
class ProtocolTest {
    private fun parse(s: String) = Charge.parse(s.toByteArray())

    @Test fun serialize() {
        assertEquals("73|1", String(Charge(73, true).toBytes()))
        assertEquals("5|0", String(Charge(5, false).toBytes()))
    }

    @Test fun parseValid() {
        assertEquals(Charge(73, true), parse("73|1"))
        assertEquals(Charge(0, false), parse("0|0"))
        assertEquals(Charge(100, false), parse("100"))
    }

    @Test fun brokenAnswerIsIgnored() {
        for (s in listOf("", "|1", "abc|1", "-1|0", "101|0", "7.5|0")) assertNull(s, parse(s))
    }

    @Test fun batteryReadingClampsAndValidates() {
        assertEquals(Charge(50, false), Charge.fromBattery(50, 100, 0))
        assertEquals(Charge(100, true), Charge.fromBattery(105, 100, 1))
        assertEquals(Charge(0, false), Charge.fromBattery(0, 100, 0))
        assertNull(Charge.fromBattery(-1, 100, 0))
        assertNull(Charge.fromBattery(50, 0, 0))
        assertNull(Charge.fromBattery(50, -10, 0))
    }

    @Test fun addresses() {
        assertEquals(
            listOf("/charge/ask", "/charge/level", "/charge/phone-ask", "/charge/phone-level"),
            listOf(Protocol.ASK, Protocol.LEVEL, Protocol.ASK_PHONE, Protocol.PHONE)
        )
    }
}
