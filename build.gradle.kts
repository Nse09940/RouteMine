plugins {
    base
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.spring) apply false
    alias(libs.plugins.kotlin.jpa) apply false
    alias(libs.plugins.spring.boot) apply false
    alias(libs.plugins.spring.dependency.management) apply false
    alias(libs.plugins.protobuf) apply false
    alias(libs.plugins.ktlint)
}

val ktlintPluginId = libs.plugins.ktlint.get().pluginId
val ktlintVersion = libs.versions.ktlint

ktlint {
    version.set(ktlintVersion)
}

allprojects {
    repositories {
        mavenCentral()
    }
}

subprojects {
    group = "com.routemine"
    version = "0.2.0"

    apply(plugin = ktlintPluginId)
    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set(ktlintVersion)
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}
