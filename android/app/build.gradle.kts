plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Підпис релізу: ключ android/release.p12, пароль – із секрету TIMECHARGE_KEY_PASS у GitHub Actions
val keyFile = rootProject.file("release.p12")
val keyPass: String? = System.getenv("TIMECHARGE_KEY_PASS")

android {
    namespace = "io.github.vlgook.timecharge"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.vlgook.timecharge"
        minSdk = 29
        targetSdk = 35
        versionCode = (System.getenv("TC_VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("TC_VERSION_NAME") ?: "1.0.0"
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
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
    testImplementation("junit:junit:4.13.2")
}
