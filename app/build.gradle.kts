plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "com.alvarez.overhead"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.alvarez.overhead"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"

        // URLs base y contacto (RULES.md §Networking). No son secretos: ninguna API requiere clave.
        buildConfigField("String", "ADSBLOL_BASE_URL", "\"https://api.adsb.lol/v2/\"")
        buildConfigField("String", "ROUTES_BASE_URL", "\"https://vrs-standing-data.adsb.lol/\"")
        buildConfigField("String", "PLANESPOTTERS_BASE_URL", "\"https://api.planespotters.net/pub/\"")
        // planespotters exige un contacto en el User-Agent (SPEC-0002); se usa la URL pública del repo.
        buildConfigField("String", "CONTACT_URL", "\"https://github.com/Vierco/overHead\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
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

    testOptions {
        // android.util.Log (usado en data) devuelve valores por defecto en los tests JVM en vez de lanzar.
        unitTests.isReturnDefaultValues = true
    }
}

ktlint {
    // `ktlint` y `ktlint-gradle` comparten prefijo en el catálogo: asProvider() devuelve la versión `ktlint`.
    version.set(libs.versions.ktlint.asProvider())
    android.set(true)
}

dependencies {
    // AndroidX / Compose
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // Concurrencia y serialización
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    // Red
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)

    // Imágenes
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Ubicación
    implementation(libs.play.services.location)

    // Persistencia local (SPEC-0003)
    implementation(libs.androidx.datastore.preferences)

    // Tests JVM
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
}
