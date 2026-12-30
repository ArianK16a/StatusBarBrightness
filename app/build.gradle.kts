plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.ariank16a.statusbarbrightness"
    compileSdk = 35

    defaultConfig {
        minSdk = 35
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }

    buildTypes {
        release {
            signingConfig = signingConfigs["debug"]
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    compileOnly("io.github.libxposed:api:101.0.1")
}
