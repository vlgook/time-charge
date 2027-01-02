import java.io.File
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Застосунок для годинника (Wear OS). Той самий applicationId і той самий ключ підпису,
// що й у телефонного застосунку, – інакше Data Layer не передасть дані між ними.
val keyFile = System.getenv("TIMECHARGE_KEY_FILE")?.takeIf { it.isNotEmpty() }?.let(::File)
    ?: rootProject.file("release.p12")
val keyPass: String? = System.getenv("TIMECHARGE_KEY_PASS")
val appVersion: String by rootProject.extra
val appVersionCode: Int by rootProject.extra

android {
    namespace = "io.github.vlgook.timecharge.wear"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.vlgook.timecharge"
        minSdk = 30
        targetSdk = 34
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
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.wear.tiles:tiles:1.6.2")
    implementation("androidx.wear.protolayout:protolayout:1.4.2")
    implementation("androidx.wear.protolayout:protolayout-expression:1.4.2")
    implementation("androidx.concurrent:concurrent-futures:1.2.0")
    implementation("com.google.android.gms:play-services-wearable:20.0.1")
    testImplementation("junit:junit:4.13.2")
}
