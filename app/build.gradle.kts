plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.countmydays.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.countmydays.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"
    }

    signingConfigs {
        create("release") {
            val defaultKeystore = if (System.getProperty("os.name").lowercase().contains("win")) {
                "C:\\Users\\Nisha\\AppData\\Local\\Temp\\opencode\\countmydays.keystore"
            } else {
                "${System.getProperty("user.home")}/.countmydays/countmydays.keystore"
            }
            storeFile = file(System.getenv("COUNTMYDAYS_KEYSTORE") ?: defaultKeystore)
            storePassword = System.getenv("COUNTMYDAYS_STORE_PASSWORD") ?: "countmydays123"
            keyAlias = System.getenv("COUNTMYDAYS_KEY_ALIAS") ?: "countmydays"
            keyPassword = System.getenv("COUNTMYDAYS_KEY_PASSWORD") ?: "countmydays123"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
}
