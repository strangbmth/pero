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

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "InkNotebook"

include(":app")
include(":core:data")
include(":core:input")
include(":core:ink-rendering")
include(":core:pagecurl")
include(":core:pdf-export")
include(":feature:onboarding")
include(":feature:library")
include(":feature:notebook")
