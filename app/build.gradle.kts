import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.tejai"
    compileSdk = 35

    val localProperties = Properties()
    rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use(localProperties::load)
    val messageLimitOverride = providers.gradleProperty("messageLimit").orNull?.let {
        requireNotNull(it.toIntOrNull()?.takeIf { value -> value >= 0 }) {
            "messageLimit must be a non-negative integer"
        }
    }

    defaultConfig {
        applicationId = "com.example.tejai"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "1.1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GEMINI_API_KEY", "\"\"")
        buildConfigField("String", "GROQ_API_KEY", "\"\"")
    }

    buildTypes {
        debug {
            val geminiKey = localProperties.getProperty("GEMINI_API_KEY", "").trim()
            val groqKey = localProperties.getProperty("GROQ_API_KEY", "").trim()
            buildConfigField("String", "GEMINI_API_KEY", "\"$geminiKey\"")
            buildConfigField("String", "GROQ_API_KEY", "\"$groqKey\"")
            buildConfigField("int", "MESSAGE_LIMIT", "${messageLimitOverride ?: 0}")
        }
        release {
            buildConfigField("int", "MESSAGE_LIMIT", "${messageLimitOverride ?: 5}")
            // Signed with the standard Android debug key so the APK installs on any phone
            // when shared directly. (For the Play Store you would switch to your own release key.)
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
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
}

dependencies {
    testImplementation(libs.junit)
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // Gemini AI SDK
    implementation("com.google.ai.client.generativeai:generativeai:0.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.11.0")
}
