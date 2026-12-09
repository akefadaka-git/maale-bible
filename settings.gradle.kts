pluginManagement {
    repositories {
        google()
        // Use the canonical alternate Maven Central endpoint before the
        // repo.maven.apache.org endpoint. This prevents a transient HTTP 429
        // from disabling the only repository that can supply Kotlin plugins.
        maven {
            name = "MavenCentralFallback"
            url = uri("https://repo1.maven.org/maven2")
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Keep dependency resolution resilient to Maven Central endpoint throttling.
        maven {
            name = "MavenCentralFallback"
            url = uri("https://repo1.maven.org/maven2")
        }
        mavenCentral()
    }
}
rootProject.name = "MaaleBible"
include(":app")
