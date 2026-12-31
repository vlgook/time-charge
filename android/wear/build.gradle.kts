plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Застосунок для годинника (Wear OS). Той самий applicationId і той самий ключ підпису,
// що й у телефонного застосунку, – інакше Data Layer не передасть дані між ними.
val keyFile = rootProject.file("release.p12")
val keyPass: String? = System.getenv("TIMECHARGE_KEY_PASS")

android {
    namespace = "io.github.vlgook.timecharge.wear"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.vlgook.timecharge"
        minSdk = 30
        targetSdk = 34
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
    implementation("androidx.wear.tiles:tiles:1.4.1")
    implementation("androidx.wear.protolayout:protolayout:1.2.1")
    implementation("androidx.wear.protolayout:protolayout-expression:1.2.1")
    implementation("com.google.guava:guava:33.3.1-android")
    implementation("com.google.android.gms:play-services-wearable:19.0.0")
    testImplementation("junit:junit:4.13.2")
}
