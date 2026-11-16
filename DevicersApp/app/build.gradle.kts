import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.ksp)
    alias(libs.plugins.dagger.hilt)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

// Configuración local de cada integrante; local.properties está en .gitignore.
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "com.example.devicersapp"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.devicersapp"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "com.example.devicersapp.HiltTestRunner"

        buildConfigField(
            "String",
            "DEVICERS_API_BASE_URL",
            "\"${providers.gradleProperty("devicersApiBaseUrl").orElse("http://10.0.2.2:3000/").get()}\""
        )
        // Clave de Gemini para el resumen de reseñas. Se lee de local.properties (gemini.apiKey), que no se
        // sube al repositorio. Sin clave el resumen simplemente no se muestra.
        buildConfigField(
            "String",
            "GEMINI_API_KEY",
            "\"${localProperties.getProperty("gemini.apiKey", "")}\""
        )

        // Cada integrante configura la clave en local.properties; BuildConfig la incorpora a la app.
        // Puede extraerse del APK, por lo que no debe confundirse con una credencial administrativa.
        buildConfigField(
            "String",
            "MAPTILER_API_KEY",
            "\"${localProperties.getProperty("MAPTILER_API_KEY", "").trim()}\""
        )

        // El Client Token de Meta se lee de local.properties (facebook.clientToken), ignorado por Git.
        // Se empaqueta como recurso del cliente: no es el App Secret ni una credencial administrativa.
        // El manifiesto consume este recurso; el App ID y el esquema de retorno están en strings.xml.
        resValue(
            "string",
            "facebook_client_token",
            localProperties.getProperty("facebook.clientToken", "").trim()
        )

    }

    buildTypes {
        debug {
            isDebuggable = true
        }
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(platform(libs.androidx.compose.bom))
    // Meta usa su SDK de Login; Google usa Credential Manager y Google Identity Services.
    // GitHub utiliza OAuth a través de Firebase Auth y no necesita un SDK de GitHub adicional.
    implementation("com.facebook.android:facebook-login:18.1.3")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    // Ubicación puntual del dispositivo y SDK que dibuja y controla el mapa, respectivamente.
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("com.maptiler:maptiler-sdk-kotlin:2.0.0")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.foundation.layout)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.dagger.hilt)
    implementation(libs.firebase.storage)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.retrofit.converter.scalars)
    implementation(libs.okhttp)
    ksp(libs.dagger.ksp)
    implementation(libs.hilt.compose.navigation)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.functions)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    // Pruebas de integración instrumentadas contra los emuladores locales de Firebase.
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.truth)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    // Reglas de Compose e infraestructura de inyección para las pruebas e2e.
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.dagger.hilt.testing)
    kspAndroidTest(libs.dagger.ksp)
    // Pruebas unitarias locales.
    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test"))
    // Pruebas unitarias de repositorios con mocks; corren en la JVM, sin emulador.
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)
    // Para iconos graficos de compose
    implementation(libs.androidx.compose.material.icons.extended)
    // Para traducciones
    implementation("androidx.appcompat:appcompat:1.8.0")
}
