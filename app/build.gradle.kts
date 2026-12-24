plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.perfcheck.pro"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.perfcheck.pro"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "3.1.0"

        // Optional: URL of your deployed backend (the Vercel project from the web version).
        // Leave empty to use the on-screen demo code for e-mail verification.
        // Set it with:  -PbackendUrl=https://your-app.vercel.app/api
        buildConfigField("String", "BACKEND_URL", "\"${(project.findProperty("backendUrl") as String?) ?: ""}\"")
        // Optional: public web address that the Share button should send.
        buildConfigField("String", "SITE_URL", "\"${(project.findProperty("siteUrl") as String?) ?: ""}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
        aidl = true
        buildConfig = true
    }
    lint {
        abortOnError = false
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.1")
    implementation("androidx.webkit:webkit:1.11.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
