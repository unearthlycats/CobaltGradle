plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.cobalt.gradle)
}

group = "com.unearthlycats.cobalt.gradle.sample"
version = libs.versions.cobalt.gradle.get()
description = "CobaltGradle API integration sample"

allay {
    api = "0.30.0"
    cobaltApiVersion = "0.1.0"
    plugin {
        name = "TestPlugin"
        entrance = ".TestPlugin"
        apiVersion = ">=0.30.0"
        authors = listOf("unearthlycats")
        website = "https://github.com/unearthlycats/CobaltGradle"
    }
}
