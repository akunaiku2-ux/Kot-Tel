pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "TG-Cloud"

include(":app", ":benchmark")

val coreModules = listOf(
    "model", "common", "testing", "database", "telegram", "botpool", "chunk",
    "security", "index", "sync", "transfer", "stream", "torrent", "fetch",
    "backup", "cache", "designsystem",
)
coreModules.forEach { include(":core:$it") }

val featureModules = listOf(
    "onboarding", "accounts", "drive", "filedetail", "transfers", "backup",
    "torrent", "player", "channels", "cache", "sync", "settings",
)
featureModules.forEach { include(":feature:$it") }
