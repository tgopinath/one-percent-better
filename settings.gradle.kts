pluginManagement {
    repositories {
        // Google's mirror of Maven Central (repo.maven.apache.org is blocked on some networks).
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        google()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        google()
        mavenCentral()
    }
}

rootProject.name = "one-percent-better"
include(":app", ":core:domain", ":core:designsystem")
