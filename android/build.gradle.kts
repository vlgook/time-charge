plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.jvm") version "2.0.21" apply false
}

// versionCode з android/VERSION: 2.7.2 → 20702. Він росте разом з версією і не залежить від лічильника
// запусків GitHub Actions, який почнеться з 1, якщо workflow перейменувати чи створити заново.
val appVersion = file("VERSION").readText().trim()
val appVersionCode = appVersion.split(".").map { it.toInt() }.let { p ->
    require(p.size in 1..3) { "android/VERSION має бути у форматі X.Y.Z: $appVersion" }
    val (major, minor, patch) = (p + listOf(0, 0, 0)).take(3)
    require(minor < 100 && patch < 100) { "android/VERSION: друге й третє число мають бути до 99: $appVersion" }
    major * 10000 + minor * 100 + patch
}

extra["appVersion"] = appVersion
extra["appVersionCode"] = appVersionCode
