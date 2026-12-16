dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("gradle/libs.spring.versions.toml"))
        }
    }
}

rootProject.name = "routemine"

include("contracts", "operations-service", "routing-service", "tracking-service")
