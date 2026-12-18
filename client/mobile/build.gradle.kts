plugins {
    alias(libs.plugins.kmp)
    alias(libs.plugins.androidKmp)
    alias(libs.plugins.serialization)
    alias(libs.plugins.compose)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    android {
        namespace = "com.routemine.mobile"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.minSdk.get().toInt()
        withHostTest {}
    }
    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.mapcompose)
            implementation(libs.okhttp)
            implementation(libs.kotlinx.io)
            implementation(libs.runtime)
            implementation(libs.foundation)
            implementation(libs.ui)
            implementation(libs.backhandler)
            implementation(libs.material3)
            implementation(libs.navigation)
            implementation(libs.viewmodel)
            implementation(libs.lifecycle)
            implementation(libs.coroutines)
            implementation(libs.json)
            implementation(libs.ktor.core)
            implementation(libs.ktor.okhttp)
            implementation(libs.ktor.content)
            implementation(libs.ktor.json)
        }
        jvmMain.dependencies {
            implementation(libs.coroutines.swing)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.ktor.mock)
            implementation(libs.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(libs.ui.test)
        }
    }
}

tasks.named<Test>("jvmTest") {
    systemProperty("java.awt.headless", "true")
}

compose.desktop {
    application {
        mainClass = "com.routemine.mobile.MainKt"
        nativeDistributions {
            packageName = "RouteMine"
            packageVersion = "1.0.0"
        }
    }
}
