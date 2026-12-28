import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// O GitHub Actions passa o número da execução; é ele que faz cada versão ser maior que a anterior.
val numeroDaVersao = (System.getenv("NUMERO_VERSAO") ?: "1").toInt()

android {
    namespace = "com.gabrielrbro.brisa"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.gabrielrbro.brisa"
        minSdk = 33
        targetSdk = 36
        versionCode = numeroDaVersao
        versionName = "1.0.$numeroDaVersao"
        buildConfigField("String", "REPOSITORIO", "\"GabrielRbro/brisa\"")
    }

    signingConfigs {
        // Chave fixa: o Android só aceita atualizar o app se a assinatura for sempre a mesma.
        create("brisa") {
            storeFile = file("assinatura.jks")
            storePassword = "brisa-app"
            keyAlias = "brisa"
            keyPassword = "brisa-app"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("brisa")
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("brisa")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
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
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2026.12.00")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
