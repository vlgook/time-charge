package io.github.vlgook.timecharge.shared

/** Спільні адреси й формат повідомлень між телефоном і годинником. */
object Protocol {
    const val ASK = "/charge/ask"
    const val LEVEL = "/charge/level"
    const val ASK_PHONE = "/charge/phone-ask"
    const val PHONE = "/charge/phone-level"
}

data class Charge(val level: Int, val charging: Boolean) {
    /** Повідомлення «рівень|заряджається». Формат спільний з уже встановленими версіями. */
    fun toBytes(): ByteArray = "$level|${if (charging) 1 else 0}".toByteArray(Charsets.UTF_8)

    companion object {
        /** Розбирає відповідь або повертає null, якщо вона зіпсована. */
        fun parse(data: ByteArray): Charge? {
            val parts = String(data, Charsets.UTF_8).split("|")
            val level = parts[0].toIntOrNull() ?: return null
            return if (level in 0..100) Charge(level, parts.getOrNull(1) == "1") else null
        }

        /** Обчислює заряд із системних параметрів ACTION_BATTERY_CHANGED із захистом від виходу за 0..100. */
        fun fromBattery(level: Int, scale: Int, plugged: Int): Charge? {
            if (level < 0 || scale <= 0) return null
            return Charge((level * 100 / scale).coerceIn(0, 100), plugged != 0)
        }
    }
}
