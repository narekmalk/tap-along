pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "TapAlong"
include(":app")
if (providers.gradleProperty("benchmark").isPresent) include(":benchmark")
if (providers.gradleProperty("probe").isPresent) include(":probe")
