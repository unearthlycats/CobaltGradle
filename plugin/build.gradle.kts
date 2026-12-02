plugins {
    `kotlin-dsl`
    `java-gradle-plugin`
    `maven-publish`
    alias(libs.plugins.kotlinx.serialization)
}

group = "com.github.unearthlycats.CobaltGradle"
version = providers.environmentVariable("VERSION")
    .orElse(libs.versions.cobalt.gradle)
    .get()

repositories {
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    implementation(gradleApi())
    implementation(libs.kotlinx.serialization.json)
    testImplementation(gradleTestKit())
    testImplementation(kotlin("test-junit"))
}

gradlePlugin {
    plugins {
        create("cobaltGradlePlugin") {
            id = libs.plugins.cobalt.gradle.get().pluginId
            implementationClass = "com.unearthlycats.cobalt.gradle.plugin.CobaltGradlePlugin"
        }
    }
}

publishing {
    publications {
        withType<MavenPublication>().configureEach {
            if (name == "pluginMaven") {
                pom {
                    name.set("CobaltGradle")
                    description.set("A Gradle plugin for developing Cobalt and Allay server plugins.")
                    url.set("https://github.com/unearthlycats/CobaltGradle")

                    licenses {
                        license {
                            name.set("GNU Lesser General Public License, Version 3")
                            url.set("https://www.gnu.org/licenses/lgpl-3.0.html")
                        }
                    }

                    scm {
                        connection.set("scm:git:git://github.com/unearthlycats/CobaltGradle.git")
                        developerConnection.set("scm:git:ssh://github.com/unearthlycats/CobaltGradle.git")
                        url.set("https://github.com/unearthlycats/CobaltGradle")
                    }
                }

            }
        }
    }
}

tasks.test {
    useJUnit()
}
