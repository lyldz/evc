plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

// İmza bilgisi yalnız ortam değişkenlerinden okunur (CI secret'ları).
val keystorePath: String? = System.getenv("EVC_KEYSTORE_PATH")?.takeIf { it.isNotBlank() }

android {
    namespace = "com.lyldz.evc"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lyldz.evc"
        minSdk = 26
        targetSdk = 36
        // Tek sürüm kaynağı. Her sürümde versionName +0.01, versionCode +1.
        versionCode = 10002
        versionName = "100.02"
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("EVC_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("EVC_KEY_ALIAS")
                keyPassword = System.getenv("EVC_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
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
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.json) // Android'deki org.json JVM testlerinde boş taslaktır.
}
