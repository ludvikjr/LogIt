import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

val apiBaseUrl = providers.gradleProperty("logit.apiBaseUrl").getOrElse("http://localhost:8080")
// Host of the HTTPS password reset links (Cloudflare Tunnel hostname, research R16).
val appLinkHost = providers.gradleProperty("logit.appLinkHost").getOrElse("logit.example")
// Version of a release build, set from the tag by .github/workflows/release.yml.
val appVersionName = providers.gradleProperty("logit.versionName").getOrElse("0.1.0")
val appVersionCode = providers.gradleProperty("logit.versionCode").getOrElse("1").toInt()
// Release signing key; without it the release APK is built unsigned (deploy/README.md, Android app).
val releaseKeystore = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.runtime)
    implementation(libs.compose.ui)
}

android {
    namespace = "com.logit.app"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.logit.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = appVersionCode
        versionName = appVersionName
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        manifestPlaceholders["appLinkHost"] = appLinkHost
    }
    buildFeatures {
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("ANDROID_KEY_PASSWORD").get()
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (releaseKeystore != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
