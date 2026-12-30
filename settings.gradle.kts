pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "CircleTextPilot"
include(":app")
include(":OCR-translation")
project(":OCR-translation").projectDir = file("vendor/AKS-CircleToSearch/OCR-translation")
