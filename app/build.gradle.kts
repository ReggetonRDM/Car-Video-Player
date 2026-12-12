plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.radioplayer.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.radioplayer.app"
        minSdk = 21          // radios Android antiguas (5.0+)
        targetSdk = 29       // 29: acceso clásico a archivos y USB (con 30+ Android bloquea listar carpetas en radios)
        versionCode = 10
        versionName = "1.5.3"
    }
    // Firma: GitHub Actions entrega el keystore por variables de entorno (ver README).
    // Sin ellas (compilación local) se firma con la clave de depuración para poder instalar igual.
    signingConfigs {
        create("release") {
            val ks = System.getenv("KEYSTORE_PATH")
            if (ks != null && file(ks).exists()) {
                storeFile = file(ks)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            signingConfig = if (System.getenv("KEYSTORE_PATH") != null) signingConfigs.getByName("release")
                            else signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    lint { checkReleaseBuilds = false; abortOnError = false }
}

dependencies {
    // Únicas dependencias: motor de video y utilidades mínimas (APK ligero)
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("androidx.media3:media3-ui:1.3.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
}
