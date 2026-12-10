plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

import java.util.Properties

// FCM is optional: without this app's own google-services.json the app still
// rings while it is open, but cannot be woken by a push.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

val releaseSigningProperties = Properties()
val releaseSigningPropertiesFile = rootProject.file("keystore.properties")

if (releaseSigningPropertiesFile.exists()) {
    releaseSigningPropertiesFile.inputStream().use(releaseSigningProperties::load)
}

android {
    namespace = "org.veejr.simple"
    // Compose 1.13 needs the 37.1 platform or later.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        // WebRTC's native library is ~11 MB per processor type. Phones are
        // ARM; the x86 builds only serve emulators and Chromebooks and would
        // add ~25 MB to every download.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
        applicationId = "org.veejr.simpleveej"
        minSdk = 26
        targetSdk = 37
        versionCode = 12
        versionName = "0.2.10"
        buildConfigField("String", "DEFAULT_INSTANCE_URL", "\"https://veejr.dyndns-server.com\"")
        buildConfigField("boolean", "ALLOW_HTTP", "false")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        manifestPlaceholders["usesCleartextTraffic"] = "false"
    }

    signingConfigs {
        create("release") {
            if (releaseSigningPropertiesFile.exists()) {
                storeFile = rootProject.file(releaseSigningProperties.getProperty("storeFile"))
                storePassword = releaseSigningProperties.getProperty("storePassword")
                keyAlias = releaseSigningProperties.getProperty("keyAlias")
                keyPassword = releaseSigningProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Installs beside the release app, so trying a local server
            // never disturbs a phone's real setup.
            applicationIdSuffix = ".debug"
            buildConfigField("String", "DEFAULT_INSTANCE_URL", "\"http://127.0.0.1:4000\"")
            buildConfigField("boolean", "ALLOW_HTTP", "true")
            manifestPlaceholders["usesCleartextTraffic"] = "true"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // Compress native libraries in the APK: roughly halves the download.
        // Android extracts them once at install instead of mapping them
        // straight from the APK.
        jniLibs.useLegacyPackaging = true
    }
}

kotlin {
    jvmToolchain(17)
}

// google-services.json only names the release package; the debug app runs
// without push (it rings while open), so its Firebase config step is skipped.
tasks.matching { it.name == "processDebugGoogleServices" }.configureEach { enabled = false }

dependencies {
    implementation(project(":core:crypto"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    // Firebase pulls in an old fragment; activity-result APIs need >= 1.3.
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(platform(libs.okhttp.bom))
    implementation(libs.okhttp)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.firebase.messaging)
    implementation(libs.stream.webrtc)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
