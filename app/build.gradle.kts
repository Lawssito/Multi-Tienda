plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)

    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    namespace = "com.bexai.multitienda"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.bexai.multitienda"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Mide la cobertura de las pruebas unitarias (informe: ./gradlew createDebugUnitTestCoverageReport)
            enableUnitTestCoverage = true
        }
        release {
            // Sin ofuscar ni reducir el código: con R8 activo el APK se cerraba al abrir
            // (Retrofit, Gson y Room usan reflexión y necesitan reglas de conservación)
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests {
            // android.util.Log y similares devuelven valores por defecto en las pruebas en la JVM
            isReturnDefaultValues = true
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit)
    testImplementation(libs.mockk)                    // mocks de repositorio, DAO y API
    testImplementation(libs.kotlinx.coroutines.test)  // runTest y dispatchers de prueba
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx) // Soporte para Corrutinas y Flow con Room
    ksp(libs.room.compiler)       // Procesador de anotaciones usando KSP
    // --- VIEWMODEL PARA COMPOSE ---
    implementation(libs.compose.viewmodel) // Permite usar 'viewModel()' en Compose
    // --- ICONOS EXTENDIDOS DE MATERIAL ---
    implementation(libs.compose.icons.extended)
    implementation(libs.androidx.compose.material.icons.extended)
    // --- CAMARA ---
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    // --- ML KIT: LECTURA DE CODIGOS ---
    implementation(libs.mlkit.barcode.scanning)
    // --- RETROFIT: CONSUMO DEL BACKEND ---
    implementation(libs.retrofit)       // Cliente HTTP
    implementation(libs.retrofit.gson)  // Convierte JSON <-> data class
}