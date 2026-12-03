plugins {
    base
    id("org.jetbrains.kotlin.jvm") version "2.3.21" apply false
    id("org.jetbrains.kotlin.plugin.spring") version "2.3.21" apply false
    id("org.jetbrains.kotlin.plugin.jpa") version "2.3.21" apply false
    id("org.springframework.boot") version "4.1.1" apply false
    id("io.spring.dependency-management") version "1.1.7" apply false
    id("com.google.protobuf") version "0.9.5" apply false
    id("org.jlleitschuh.gradle.ktlint") version "14.0.1"
}

ktlint {
    version.set("1.7.1")
}

allprojects {
    repositories {
        mavenCentral()
    }
}

subprojects {
    group = "com.routemine"
    version = "0.2.0"

    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        version.set("1.7.1")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}
