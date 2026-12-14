import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        val desktopMain by getting
        val desktopTest by getting

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.ui)
            implementation(compose.components.resources)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.koin.core)
            implementation(libs.koin.compose)

            implementation(libs.sqldelight.coroutines)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)

            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.realtime)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.sqldelight.sqlite.driver)
            implementation(libs.ktor.client.cio)
        }

        desktopTest.dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }

        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.koin.android)
            implementation(libs.sqldelight.android.driver)
            implementation(libs.ktor.client.okhttp)
        }
    }
}

android {
    namespace = "com.app.focusflow"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.app.focusflow"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 3
        versionName = "0.1.2"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

sqldelight {
    databases {
        create("FocusFlowDatabase") {
            packageName.set("com.app.data.local")
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.app.MainKt"

        // Low-RAM JVM flags per PROJECT_SPEC.md section 6.1
        jvmArgs(
            "-XX:+UseSerialGC",
            "-Xmx256m",
            "-Xms32m",
        )

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Dmg, TargetFormat.Deb)
            packageName = "Tasks and Projects"
            packageVersion = "0.1.2"
            description = "Tasks and Projects — Personal Productivity & Project Management (Local-First KMP)"
            vendor = "Tasks and Projects"

            // Minimal jlink modules for compact ~45-65 MB installer
            modules(
                "java.sql",
                "java.naming",
                "java.net.http",
                "java.desktop",
                "jdk.unsupported",
            )

            windows {
                menuGroup = "Tasks and Projects"
                upgradeUuid = "8d3e4f9a-7c1b-4b2e-9a5d-6f8c2e1b3a4d"
                iconFile.set(project.file("icons/app_icon.ico"))
            }

            linux {
                iconFile.set(project.file("icons/app_icon.png"))
            }

            macOS {
                // macOS jpackage DMG requires MAJOR > 0
                packageVersion = "1.0.2"
                dmgPackageVersion = "1.0.2"
            }
        }
    }
}
