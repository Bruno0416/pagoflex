plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)

    // --- base de datos ---
    alias(libs.plugins.androidx.room3)
    alias(libs.plugins.ksp)

    // --- cobertura de pruebas unitarias ---
    jacoco
}

import java.util.Properties

// claves de firma fuera del repo: keystore.properties en la raíz junto al .jks (no se sube a GitHub)
val firma = Properties().apply {
    val archivo = rootProject.file("keystore.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}

// url del backend: pagoflex.apiUrl en local.properties (ej. el puerto publico de vs code), si no 127.0.0.1 con adb reverse
val local = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
val apiUrl = (local.getProperty("pagoflex.apiUrl") ?: "http://127.0.0.1:8080/api/v1/")
    .trim()
    .let { if (it.endsWith("/")) it else "$it/" }

android {
    namespace = "com.pagoflex.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.pagoflex.app"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_URL", "\"$apiUrl\"")
    }

    // firma del apk/aab release con pagoflex-release.jks (alias pagoflex)
    signingConfigs {
        create("release") {
            if (!firma.isEmpty) {
                storeFile = rootProject.file(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (!firma.isEmpty) signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // en las pruebas unitarias android.util.Log es un stub: que devuelva valores por defecto en vez de fallar
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.annotation)
    // --- android base ---
    implementation(libs.androidx.core.ktx)

    // --- ciclo de vida y viewmodel ---
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    // --- compose ---
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)

    // --- material 3 ---
    implementation(libs.androidx.compose.material3)

    // --- navegación ---
    implementation(libs.androidx.navigation.compose)

    // --- room ---
    implementation(libs.androidx.room3.runtime)
    ksp(libs.androidx.room3.compiler)

    // --- SQLite ---
    implementation(libs.androidx.sqlite.bundled)

    // --- red (backend) ---
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    // --- mostrar foto servidor ---
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // --- herramientas de depuración compose ---
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // --- pruebas unitarias ---
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.org.json)

    // --- pruebas instrumentadas ---
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

// ---------- cobertura (jacoco) ----------
// ./gradlew.bat :app:jacocoTestReport -> app/build/reports/jacoco/jacocoTestReport/html/index.html

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

tasks.withType<Test>().configureEach {
    extensions.configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

// fuera del informe lo que no se prueba con pruebas unitarias en la jvm:
// - clases generadas por android, compose y room (R, BuildConfig, ComposableSingletons, *_Impl)
// - interfaz compose (pantallas, componentes, tema, navegación y MainActivity): van con pruebas instrumentadas
// - data/local y profiles: la base room antigua, los viewmodels ya no la usan (todo va al backend);
//   también sus filas de consulta (*Row, CompromisoReporteModel), que solo usan los dao de room
// - código atado al sistema android (SharedPreferences, permisos, Bitmap, Base64): necesita dispositivo
// - interfaces de retrofit (*Api): solo anotaciones, retrofit genera el código
val exclusionesCobertura = listOf(
    "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
    "**/*ComposableSingletons*", "**/*Preview*", "**/*_Impl*", "**/*Dao_Impl*",
    "**/*Screen*", "**/presentation/screens/**", "**/presentation/components/**", "**/core/ui/**", "**/core/navigation/**",
    "**/MainActivity*",
    "**/core/data/local/**", "**/core/profiles/**",
    "**/ReporteRow*", "**/CompromisoEmpresaRow*", "**/DetalleCompromisoRow*", "**/CompromisoHomeRow*",
    "**/CompromisoReporteModel*", "**/CompromisoPagoRow*",
    "**/core/network/auth/storage/**", "**/core/platform/**", "**/core/security/**",
    "**/ComprobanteImagen*",
    "**/*Api.class", "**/*Api$*.class",
)

tasks.register<JacocoReport>("jacocoTestReport") {
    group = "verification"
    description = "Informe de cobertura de las pruebas unitarias (debug)"
    dependsOn("testDebugUnitTest")

    reports {
        html.required.set(true)
        xml.required.set(true)
        csv.required.set(true)
    }

    val clases = layout.buildDirectory.dir("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes")
    classDirectories.setFrom(clases.map { fileTree(it) { exclude(exclusionesCobertura) } })
    sourceDirectories.setFrom(files("src/main/kotlin"))
    executionData.setFrom(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
}
