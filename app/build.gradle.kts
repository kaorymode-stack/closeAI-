plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ai.close.mobile"

    compileSdk = 35

    defaultConfig {
        applicationId = "ai.close.mobile"

        minSdk = 29
        targetSdk = 35

        versionCode = 1
        versionName = "1.0.0"
    }

    flavorDimensions += "edition"

    productFlavors {
        create("client") {
            dimension = "edition"

            resValue(
                "string",
                "app_name",
                "closeAI"
            )

            buildConfigField(
                "boolean",
                "IS_CONSOLE",
                "false"
            )
        }

        create("console") {
            dimension = "edition"

            applicationIdSuffix = ".console"

            resValue(
                "string",
                "app_name",
                "closeAI Console"
            )

            buildConfigField(
                "boolean",
                "IS_CONSOLE",
                "true"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }

        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    val composeBom = platform(
        "androidx.compose:compose-bom:2024.12.01"
    )

    implementation(composeBom)

    implementation(
        "androidx.core:core-ktx:1.15.0"
    )

    implementation(
        "androidx.activity:activity-compose:1.10.0"
    )

    implementation(
        "androidx.compose.ui:ui"
    )

    implementation(
        "androidx.compose.foundation:foundation"
    )

    implementation(
        "androidx.compose.material3:material3"
    )

    implementation(
        "androidx.compose.material:material-icons-extended"
    )

    implementation(
        "androidx.compose.ui:ui-tooling-preview"
    )

    implementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0"
    )

    debugImplementation(
        "androidx.compose.ui:ui-tooling"
    )
}