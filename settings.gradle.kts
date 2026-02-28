pluginManagement {
    repositories {

        maven {
            url = uri("https://maven.aliyun.com/repository/public/")
        }
        maven {
            url = uri("https://maven.aliyun.com/repository/central")
        }
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "keytool"