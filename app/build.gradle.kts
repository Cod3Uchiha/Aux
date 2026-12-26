plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.cod3uchiha.aux"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.cod3uchiha.aux"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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
    packaging {
        resources.excludes += setOf(
            "META-INF/LICENSE*",
            "META-INF/NOTICE*",
            "META-INF/DEPENDENCIES"
        )
    }
}

dependencies {
    implementation("com.github.MetrolistGroup.innertubex:innertubex:v0.14.0")
    implementation("com.github.MetrolistGroup.quackjs:quackjs:0.1.4")
    implementation("io.ktor:ktor-client-okhttp:3.6.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    implementation("androidx.media3:media3-exoplayer:1.12.0")
    implementation("androidx.media3:media3-exoplayer-hls:1.12.0")
    implementation("androidx.media3:media3-session:1.12.0")
}
