plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// Assinatura de release via variáveis de ambiente (CI). Configure no GitHub Actions
// como secrets: QQ_SIGNING_KEYSTORE_PATH, QQ_SIGNING_STORE_PASSWORD,
// QQ_SIGNING_KEY_ALIAS, QQ_SIGNING_KEY_PASSWORD.
// Sem essas variáveis, cai no debug para não quebrar builds locais e o pipeline atual.
val hasReleaseSigning = listOf(
    "QQ_SIGNING_KEYSTORE_PATH",
    "QQ_SIGNING_STORE_PASSWORD",
    "QQ_SIGNING_KEY_ALIAS",
    "QQ_SIGNING_KEY_PASSWORD"
).all { !System.getenv(it).isNullOrEmpty() }

android {
    namespace = "br.com.qquadros"
    compileSdk = 36

    defaultConfig {
        applicationId = "br.com.qquadros"
        minSdk = 28
        targetSdk = 36
        versionCode = 31
        versionName = "0.1.41"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("upload") {
                storeFile = file(System.getenv("QQ_SIGNING_KEYSTORE_PATH")!!)
                storePassword = System.getenv("QQ_SIGNING_STORE_PASSWORD")
                keyAlias = System.getenv("QQ_SIGNING_KEY_ALIAS")
                keyPassword = System.getenv("QQ_SIGNING_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("upload")
            } else {
                signingConfigs.getByName("debug")
            }
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug { applicationIdSuffix = ".debug" }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.10.00")
    implementation(composeBom)

    // Compose
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.material:material")
    implementation("androidx.compose.foundation:foundation")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Lifecycle + ViewModel
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")

    // Core
    implementation("androidx.core:core-ktx:1.17.0")
    // Aplicação de idioma por AppCompatDelegate, sem trocar ComponentActivity.
    implementation("androidx.appcompat:appcompat:1.7.1")

    // Navigation Compose
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // Room — 2.8.x suporta Kotlin 2.x e KSP2; 2.6.1 causava falha no processamento
    val roomVersion = "2.8.5"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // CameraX
    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")

    // ZXing (QR scanning + generation)
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")

    // Coil (image loading)
    implementation("io.coil-kt:coil-compose:2.7.0")

    // ExifInterface
    implementation("androidx.exifinterface:exifinterface:1.3.7")

    // Renderização real de modelos GLB com Filament.
    implementation("com.google.android.filament:filament-utils-android:1.69.2")

    // Testes JVM do domínio (cálculos sem dependência Android)
    testImplementation("junit:junit:4.13.2")
}
