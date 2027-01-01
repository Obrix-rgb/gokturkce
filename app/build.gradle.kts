plugins {
    id("com.android.application")
}

android {
    namespace = "dev.obrix.gokturk"
    compileSdk = 34

    defaultConfig {
        applicationId = "dev.obrix.gokturk"
        minSdk = 26
        targetSdk = 34
        versionCode = 2
        versionName = "1.0.1"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        create("kalici") {
            storeFile = file("../keys/gokturkce.jks")
            storePassword = "gokturkce2026"
            keyAlias = "gokturkce"
            keyPassword = "gokturkce2026"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            signingConfig = signingConfigs.getByName("kalici")
        }
        debug {
            signingConfig = signingConfigs.getByName("kalici")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
