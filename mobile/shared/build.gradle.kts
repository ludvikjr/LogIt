import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
}

// The common-password list lives once in the repository (shared/common-passwords.txt) and is
// turned into Kotlin source at build time, so the app can check passwords synchronously while the
// user types (research R4). Chunks stay below the JVM string constant limit.
val generateCommonPasswords by tasks.registering {
    val source = rootProject.layout.projectDirectory.file("../shared/common-passwords.txt")
    val outputDir = layout.buildDirectory.dir("generated/commonPasswords/kotlin")
    inputs.file(source)
    outputs.dir(outputDir)
    doLast {
        val words = source.asFile.readLines().map { it.trim() }.filter { it.isNotEmpty() }
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        for (word in words) {
            if (current.length + word.length + 1 > 20_000) {
                chunks += current.toString()
                current.clear()
            }
            if (current.isNotEmpty()) current.append('\n')
            current.append(word)
        }
        if (current.isNotEmpty()) chunks += current.toString()
        fun escape(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("$", "\\$")
        val file = outputDir.get().file("com/logit/app/domain/CommonPasswordList.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            buildString {
                appendLine("// Generated from shared/common-passwords.txt. Do not edit.")
                appendLine("package com.logit.app.domain")
                appendLine()
                appendLine("internal val COMMON_PASSWORD_CHUNKS: Array<String> = arrayOf(")
                chunks.forEach { appendLine("    \"${escape(it)}\",") }
                appendLine(")")
            },
        )
    }
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    androidLibrary {
        namespace = "com.logit.app.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {}
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateCommonPasswords)
            dependencies {
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.ui)
                implementation(libs.compose.ui.backhandler)
                implementation(libs.compose.components.resources)
                implementation(libs.compose.ui.tooling.preview)
                implementation(libs.navigation.compose)
                implementation(libs.androidx.lifecycle.runtime.compose)
                implementation(libs.androidx.lifecycle.viewmodel.compose)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.datetime)
                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.kotlinx.json)
            }
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.compose.ui.test)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.activity.compose)
            // Exercise videos (010 research R2, R5): playback and the reduction to 720p.
            implementation(libs.androidx.media3.exoplayer)
            implementation(libs.androidx.media3.ui)
            implementation(libs.androidx.media3.transformer)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

compose.resources {
    packageOfResClass = "com.logit.app.resources"
}

dependencies {
    "androidRuntimeClasspath"(libs.compose.ui.tooling)
}
