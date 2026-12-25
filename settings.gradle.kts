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
rootProject.name = "Aethryon"
include(":app")
include(":features:shared", ":features:home", ":features:drawer", ":features:settings-ui", ":features:onboarding")
include(":core:common", ":core:database", ":core:settings", ":core:design", ":core:performance", ":core:platform")
