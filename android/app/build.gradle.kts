plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Підпис релізу: ключ android/release.p12, пароль – із секрету TIMECHARGE_KEY_PASS у GitHub Actions
val keyFile = rootProject.file("release.p12")
val keyPass: String? = System.getenv("TIMECHARGE_KEY_PASS")

// versionCode з android/VERSION: 2.7.2 → 20702. Він росте разом з версією і не залежить від лічильника
// запусків GitHub Actions, який почнеться з 1, якщо workflow перейменувати чи створити заново.
val appVersion = rootProject.file("VERSION").readText().trim()
val appVersionCode = appVersion.split(".").map { it.toInt() }.let { p ->
    require(p.size in 1..3) { "android/VERSION має бути у форматі X.Y.Z: $appVersion" }
    val (major, minor, patch) = (p + listOf(0, 0, 0)).take(3)
    require(minor < 100 && patch < 100) { "android/VERSION: друге й третє число мають бути до 99: $appVersion" }
    major * 10000 + minor * 100 + patch
}

android {
    namespace = "io.github.vlgook.timecharge"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.vlgook.timecharge"
        minSdk = 29
        targetSdk = 35
        versionCode = System.getenv("TC_VERSION_CODE")?.toInt() ?: appVersionCode
        versionName = System.getenv("TC_VERSION_NAME") ?: appVersion
    }

    signingConfigs {
        if (keyFile.exists() && !keyPass.isNullOrEmpty()) {
            create("release") {
                storeFile = keyFile
                storePassword = keyPass
                keyAlias = "timecharge"
                keyPassword = keyPass
                storeType = "PKCS12"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("com.google.android.gms:play-services-wearable:20.0.1")
    testImplementation("junit:junit:4.13.2")
}
