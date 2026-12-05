plugins {
    id("com.android.application")
}

android {
    namespace = "com.biriri.paints"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.biriri.paints"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
