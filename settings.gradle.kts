pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "viora"
include(":app")

// Build fuera de OneDrive: evita "Hilt failed to make parent directories"
gradle.beforeProject {
    if (project !== project.rootProject) {
        val localRoot = System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home")
        val externalBuildDir = java.io.File(localRoot, "viora-gradle-build/${project.name}")
        externalBuildDir.mkdirs()
        project.layout.buildDirectory.set(externalBuildDir)
    }
}
