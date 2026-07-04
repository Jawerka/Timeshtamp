pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Timeshtamp"

include(":app")
include(":core:domain")
include(":core:stamp")
include(":core:storage")
include(":core:ui")
include(":feature:camera")
include(":feature:gallery")
include(":feature:batch")
include(":feature:settings")
