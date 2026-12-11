pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
        // Onyx (Boox) SDK, used by :ink to drive the e-ink panel.
        maven {
            url = uri("https://repo.boox.com/repository/maven-public/")
            content { includeGroup("com.onyx.android.sdk") }
        }
    }
}

rootProject.name = "Reader"
include(":app")
include(":ink")
