package io.github.vlgook.timecharge.wear

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Обмін із телефоном. Рядки записано буквально, бо на телефоні може стояти старіша версія:
 * якщо тест впав, вона перестане розуміти годинник. Такий самий тест є в модулі app.
 */
class ProtocolTest {
    private fun parse(s: String) = PhoneLink.parse(s.toByteArray())?.let { it.level to it.charging }

    @Test fun messageToPhone() {
        assertEquals("73|1", String(AskService.message(73, true)))
        assertEquals("5|0", String(AskService.message(5, false)))
    }

    @Test fun answerFromPhone() {
        assertEquals(73 to true, parse("73|1"))
        assertEquals(0 to false, parse("0|0"))
        assertEquals(100 to false, parse("100"))
    }

    @Test fun brokenAnswerIsIgnored() {
        for (s in listOf("", "|1", "abc|1", "-1|0", "101|0", "7.5|0")) assertNull(s, parse(s))
    }

    @Test fun addresses() {
        assertEquals(listOf("/charge/ask", "/charge/level", "/charge/phone-ask", "/charge/phone-level"),
            listOf(AskService.ASK, AskService.LEVEL, PhoneLink.ASK_PHONE, PhoneLink.PHONE))
    }

    @Test fun manifestListensToPhone() {
        val m = File("src/main/AndroidManifest.xml").readText()
        assertTrue(m.contains("android:pathPrefix=\"${AskService.ASK}\""))
    }
}
