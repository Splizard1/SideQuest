import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

val localSettings = Properties().apply {
    val settingsFile = rootProject.file("local.properties")
    if (settingsFile.exists()) settingsFile.inputStream().use { load(it) }
}
val ticketmasterKey = localSettings.getProperty("TICKETMASTER_API_KEY", "").trim()
val escapedTicketmasterKey = ticketmasterKey.replace("\\", "\\\\").replace("\"", "\\\"")
val moderatorUid = localSettings.getProperty("MODERATOR_UID", "").trim()
val escapedModeratorUid = moderatorUid.replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.example.sidequest"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.sidequest"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "TICKETMASTER_API_KEY", "\"$escapedTicketmasterKey\"")
        buildConfigField("String", "MODERATOR_UID", "\"$escapedModeratorUid\"")
        manifestPlaceholders["MAPS_API_KEY"] = localSettings.getProperty("MAPS_API_KEY", "").trim()

    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.ion)
    implementation(libs.play.services.location)
    implementation(libs.play.services.maps)
    implementation(libs.androidx.appcompat)
    implementation(libs.firebase.auth)
    implementation(libs.material)
    implementation(libs.androidx.recyclerview)
    testImplementation(libs.junit)
    implementation(platform("com.google.firebase:firebase-bom:35.1.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-firestore")
}
