plugins {
    application
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.routemine.planner.RoutingMainKt")
}

dependencies {
    implementation(project(":contracts"))
    implementation(libs.grpc.netty)

    testImplementation(libs.kotlin.test.junit5)
    testRuntimeOnly(libs.junit.standalone.launcher)
}
