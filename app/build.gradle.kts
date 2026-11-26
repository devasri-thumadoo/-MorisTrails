import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.google.services)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use(::load)
    }
}

fun localValue(name: String): String =
    localProperties.getProperty(name, "")

android {
    namespace = "mu.moristrails"
    compileSdk = 36

    defaultConfig {
        applicationId = "mu.moristrails"
        minSdk = 23
        targetSdk = 36

        versionCode = 3
        versionName = "1.2.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables.useSupportLibrary = true

        buildConfigField(
            "String",
            "FIREBASE_API_KEY",
            "\"${localValue("FIREBASE_API_KEY")}\""
        )

        buildConfigField(
            "String",
            "FIREBASE_APP_ID",
            "\"${localValue("FIREBASE_APP_ID")}\""
        )

        buildConfigField(
            "String",
            "FIREBASE_PROJECT_ID",
            "\"${localValue("FIREBASE_PROJECT_ID")}\""
        )

        buildConfigField(
            "String",
            "GOOGLE_WEB_CLIENT_ID",
            "\"${localValue("GOOGLE_WEB_CLIENT_ID")}\""
        )

        /*
         * Google Maps is being kept temporarily while the existing
         * MorisTrails MapScreen is migrated to MapLibre.
         *
         * We will remove this after the MapLibre map works.
         */
        buildConfigField(
            "String",
            "MAPS_API_KEY",
            "\"${localValue("MAPS_API_KEY")}\""
        )

        buildConfigField(
            "String",
            "OPENWEATHER_API_KEY",
            "\"${localValue("OPENWEATHER_API_KEY")}\""
        )

        /*
         * Temporary Google Maps manifest placeholder.
         * Remove after Google Maps has been fully replaced.
         */
        manifestPlaceholders["mapsApiKey"] =
            localValue("MAPS_API_KEY")
    }

    buildTypes {

        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile(
                    "proguard-android-optimize.txt"
                ),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources.excludes +=
            "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kapt {
    correctErrorTypes = true
}

dependencies {

    // ---------------------------------------------------------
    // AndroidX
    // ---------------------------------------------------------

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)

    // ---------------------------------------------------------
    // Jetpack Compose
    // ---------------------------------------------------------

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // ---------------------------------------------------------
    // Hilt
    // ---------------------------------------------------------

    implementation(libs.hilt.android)
    kapt(libs.hilt.compiler)

    implementation(
        libs.androidx.hilt.navigation.compose
    )

    // ---------------------------------------------------------
    // Firebase
    // ---------------------------------------------------------

    implementation(platform(libs.firebase.bom))

    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.storage)

    implementation(
        libs.kotlinx.coroutines.play.services
    )

    // ---------------------------------------------------------
    // Google Authentication
    // ---------------------------------------------------------

    implementation(libs.androidx.credentials)

    implementation(
        libs.androidx.credentials.play.services.auth
    )

    implementation(libs.googleid)

    // ---------------------------------------------------------
    // Location / GPS
    // ---------------------------------------------------------

    /*
     * KEEP THIS.
     *
     * MorisTrails uses Google's Fused Location Provider for
     * GPS and live hike tracking. It does NOT require the
     * Google Maps SDK.
     */
    implementation(libs.play.services.location)

    // ---------------------------------------------------------
    // Existing Google Maps
    // TEMPORARY
    // ---------------------------------------------------------

    /*
     * Do not remove these yet.
     *
     * Existing MapScreen Kotlin files currently import Google
     * Maps classes. Removing these dependencies before converting
     * those files would break compilation.
     */
    implementation(libs.play.services.maps)
    implementation(libs.maps.compose)

    // ---------------------------------------------------------
    // MapLibre
    // ---------------------------------------------------------

    /*
     * Free/open-source map SDK.
     *
     * This will replace Google Maps in the next migration step.
     */
    implementation(libs.maplibre.android)

    // ---------------------------------------------------------
    // Networking
    // ---------------------------------------------------------

    implementation(libs.retrofit)

    implementation(
        libs.retrofit.kotlinx.serialization.converter
    )

    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.serialization.json)

    // ---------------------------------------------------------
    // Room
    // ---------------------------------------------------------

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)

    kapt(libs.androidx.room.compiler)

    // ---------------------------------------------------------
    // WorkManager
    // ---------------------------------------------------------

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)

    kapt(libs.androidx.hilt.compiler)

    // ---------------------------------------------------------
    // Images
    // ---------------------------------------------------------

    implementation(libs.coil.compose)

    // ---------------------------------------------------------
    // Per-app language (AndroidX backport of setApplicationLocales)
    // ---------------------------------------------------------

    implementation(libs.androidx.appcompat)

    // ---------------------------------------------------------
    // CameraX (in-app hike photo capture)
    // ---------------------------------------------------------

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.guava.listenablefuture)

    // ---------------------------------------------------------
    // Debug
    // ---------------------------------------------------------

    debugImplementation(
        libs.androidx.compose.ui.tooling
    )

    debugImplementation(
        libs.androidx.compose.ui.test.manifest
    )

    // ---------------------------------------------------------
    // Unit Tests
    // ---------------------------------------------------------

    testImplementation(libs.junit4)

    // ---------------------------------------------------------
    // Android Tests
    // ---------------------------------------------------------

    androidTestImplementation(
        libs.androidx.junit
    )

    androidTestImplementation(
        libs.androidx.espresso.core
    )

    androidTestImplementation(
        platform(libs.androidx.compose.bom)
    )

    androidTestImplementation(
        libs.androidx.compose.ui.test.junit4
    )
}