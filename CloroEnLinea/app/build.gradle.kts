import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)   // Procesador de anotaciones que genera el código de Room
    alias(libs.plugins.kover) // Reporte de cobertura de las pruebas unitarias
}

// ---------- Firma del APK ----------
// Los datos de la llave (.jks) se leen desde keystore.properties (en la raíz del proyecto).
val propiedadesFirma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

// Dirección de los microservicios (definida en gradle.properties)
val msHost: String = (findProperty("cloro.msHost") as String?) ?: "10.0.2.2"

android {
    namespace = "cl.duoc.cloroenlinea"
    compileSdk = 35

    defaultConfig {
        applicationId = "cl.duoc.cloroenlinea"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "3.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // URLs que el código lee como BuildConfig.MS_MONITOREO_URL, etc.
        buildConfigField("String", "MS_MONITOREO_URL", "\"http://$msHost:8081/\"")
        buildConfigField("String", "MS_ALERTAS_URL", "\"http://$msHost:8082/\"")
        buildConfigField("String", "MS_USUARIOS_URL", "\"http://$msHost:8083/\"")
        buildConfigField("String", "OPEN_METEO_URL", "\"https://api.open-meteo.com/\"")
    }

    signingConfigs {
        create("release") {
            if (propiedadesFirma.isNotEmpty()) {
                storeFile = rootProject.file(propiedadesFirma.getProperty("storeFile"))
                storePassword = propiedadesFirma.getProperty("storePassword")
                keyAlias = propiedadesFirma.getProperty("keyAlias")
                keyPassword = propiedadesFirma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release") // APK release firmado con el .jks
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Las clases de Android usadas en pruebas JVM devuelven valores por defecto en vez de fallar
        unitTests.isReturnDefaultValues = true
    }
}

// ---------- Cobertura de pruebas (Kover) ----------
// Se mide la LÓGICA de la app: ViewModels, Repositories, reglas de dominio y capa remota.
// La interfaz (Composables), la base de datos generada y las clases de Android quedan fuera.
// Reporte: ./gradlew koverHtmlReportDebug  →  app/build/reports/kover/htmlDebug/index.html
kover {
    reports {
        filters {
            includes {
                classes(
                    "cl.duoc.cloroenlinea.domain.*",
                    "cl.duoc.cloroenlinea.data.repository.*",
                    "cl.duoc.cloroenlinea.data.remote.ResultadoApi*",
                    "cl.duoc.cloroenlinea.data.remote.MapeosKt",
                    "cl.duoc.cloroenlinea.ui.screens.*ViewModel*",
                    "cl.duoc.cloroenlinea.ui.screens.*UiState*",
                    "cl.duoc.cloroenlinea.ui.navigation.NavegacionViewModel*"
                )
            }
        }
        verify {
            rule("Cobertura mínima de la lógica") {
                minBound(80)
            }
        }
    }
}

dependencies {
    // AndroidX base
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    // Ciclo de vida + ViewModel (MVVM) + StateFlow en Compose
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Jetpack Compose + Material Design 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    // Navegación entre pantallas
    implementation(libs.androidx.navigation.compose)

    // Persistencia local: Room (caché local) + DataStore (sesión)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    // Consumo de APIs REST: microservicios propios y API externa (Open-Meteo)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)

    // Carga de imágenes (fotos de evidencia)
    implementation(libs.coil.compose)

    // Pruebas unitarias: JUnit 4 + MockK + corrutinas de prueba + servidor HTTP simulado
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
