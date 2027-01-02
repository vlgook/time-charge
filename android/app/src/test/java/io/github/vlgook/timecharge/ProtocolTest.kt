package io.github.vlgook.timecharge

import io.github.vlgook.timecharge.shared.Charge
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Обмін із годинником. Рядки записано буквально, бо на годиннику може стояти старіша версія:
 * якщо тест впав, вона перестане розуміти телефон. Такий самий тест є в модулі wear.
 */
class ProtocolTest {
    private fun parse(s: String) = Charge.parse(s.toByteArray())

    @Test fun messageToWatch() {
        assertEquals("73|1", String(Charge(73, true).toBytes()))
        assertEquals("5|0", String(Charge(5, false).toBytes()))
    }

    @Test fun answerFromWatch() {
        assertEquals(Charge(73, true), parse("73|1"))
        assertEquals(Charge(0, false), parse("0|0"))
        assertEquals(Charge(100, false), parse("100"))
    }

    @Test fun brokenAnswerIsIgnored() {
        for (s in listOf("", "|1", "abc|1", "-1|0", "101|0", "7.5|0")) assertNull(s, parse(s))
    }

    @Test fun addresses() {
        assertEquals(listOf("/charge/ask", "/charge/level", "/charge/phone-ask", "/charge/phone-level"),
            listOf(WatchLink.ASK, WatchLink.LEVEL, WatchLink.ASK_PHONE, WatchLink.PHONE))
    }

    @Test fun manifestListensToWatch() {
        val m = File("src/main/AndroidManifest.xml").readText()
        for (p in listOf(WatchLink.LEVEL, WatchLink.ASK_PHONE)) assertTrue(p, m.contains("android:pathPrefix=\"$p\""))
    }
}
