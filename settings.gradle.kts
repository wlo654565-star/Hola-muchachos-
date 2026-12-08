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
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "ShizukuAIOperator"
include(":app")
include(":core:data")
include(":core:domain")
include(":core:shizuku")
include(":core:ai")
include(":core:security")
include(":core:database")
include(":core:di")
include(":ui")
include(":feature:dashboard")
include(":feature:ai-operator")
include(":feature:app-analyzer")
include(":feature:system-monitor")
include(":feature:storage-analyzer")
include(":feature:shizuku-manager")
include(":feature:action-center")
include(":feature:command-center")
include(":feature:history")
include(":feature:settings")
include(":feature:report-generator")
include(":feature:system-inspector")
