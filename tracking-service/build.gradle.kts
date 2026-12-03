plugins {
    application
    id("org.jetbrains.kotlin.jvm")
    id("io.spring.dependency-management")
}

val grpcVersion = property("grpcVersion") as String
val kafkaVersion = property("kafkaVersion") as String
val coroutinesVersion = property("coroutinesVersion") as String

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.routemine.tracking.TrackingMainKt")
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.boot:spring-boot-dependencies:4.1.1")
    }
}

dependencies {
    implementation(project(":contracts"))
    implementation("io.grpc:grpc-netty-shaded:$grpcVersion")
    implementation("org.apache.kafka:kafka-clients:$kafkaVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:$coroutinesVersion")
    implementation("com.zaxxer:HikariCP")
    implementation("org.flywaydb:flyway-core")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")
    runtimeOnly("org.slf4j:slf4j-simple")

    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
