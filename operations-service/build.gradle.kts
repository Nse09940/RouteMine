plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.kotlin.jpa)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

dependencies {
    implementation(project(":contracts"))
    implementation(libs.grpc.netty)
    implementation(libs.kafka.clients)
    implementation(libs.kotlinx.coroutines)
    implementation(libs.spring.starter.jpa)
    implementation(libs.spring.starter.flyway)
    implementation(libs.spring.starter.oauth2)
    implementation(libs.spring.starter.security)
    implementation(libs.spring.starter.validation)
    implementation(libs.spring.starter.webmvc)
    implementation(libs.flyway.postgresql)
    implementation(libs.kotlin.reflect)
    implementation(libs.jackson.kotlin)
    implementation(libs.springdoc.webmvc)

    runtimeOnly(libs.postgresql)

    testImplementation(project(":routing-service"))
    testImplementation(libs.spring.test.jpa)
    testImplementation(libs.spring.test.flyway)
    testImplementation(libs.spring.test.security)
    testImplementation(libs.spring.test.validation)
    testImplementation(libs.spring.test.webmvc)
    testImplementation(libs.spring.test.containers)
    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.testcontainers.junit)
    testImplementation(libs.testcontainers.postgresql)
    testRuntimeOnly(libs.junit.launcher)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict", "-Xannotation-default-target=param-property")
    }
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

tasks.bootJar {
    archiveFileName.set("operations-service.jar")
}
