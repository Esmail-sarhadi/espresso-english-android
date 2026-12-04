pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
        // repo.maven.apache.org is blocked from Iranian networks; the Aliyun mirror serves the same
        // artifacts and is consulted last so plugin resolution is unchanged for everyone else.
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        maven { url = uri("https://maven.aliyun.com/repository/central") }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "EspressoEnglish"
include(":app")
