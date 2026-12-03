plugins {
    application
    id("org.jetbrains.kotlin.jvm")
}

val grpcVersion = property("grpcVersion") as String

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.routemine.planner.RoutingMainKt")
}

dependencies {
    implementation(project(":contracts"))
    implementation("io.grpc:grpc-netty-shaded:$grpcVersion")

    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.14.2")
}
