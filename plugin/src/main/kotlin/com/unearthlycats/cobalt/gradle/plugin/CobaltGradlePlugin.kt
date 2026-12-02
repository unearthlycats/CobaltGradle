package com.unearthlycats.cobalt.gradle.plugin

import com.unearthlycats.cobalt.gradle.plugin.dsl.AllayDslExtension
import com.unearthlycats.cobalt.gradle.plugin.dsl.CobaltDslExtension
import com.unearthlycats.cobalt.gradle.plugin.tasks.GeneratePluginDescriptorTask
import com.unearthlycats.cobalt.gradle.plugin.tasks.RunServerTask
import com.unearthlycats.cobalt.gradle.plugin.tasks.ShadowJarTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.jvm.tasks.Jar
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.maven
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.repositories

class CobaltGradlePlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val allay = project.extensions.create("allay", AllayDslExtension::class.java, project.objects)
        val cobalt = project.extensions.create("cobalt", CobaltDslExtension::class.java, project.objects)

        project.repositories {
            mavenCentral()
            maven("https://www.jetbrains.com/intellij-repository/releases/")
            maven("https://repo.opencollab.dev/maven-releases/")
            maven("https://repo.opencollab.dev/maven-snapshots/")
            maven("https://storehouse.okaeri.eu/repository/maven-public/") {
                content {
                    // Storehouse's repository returns http status code 500 instead of 404 for non-existent
                    // dependencies, which will cause the build to fail when using a dynamic version. To solve
                    // this problem, we explicitly indicate that there is no allay-api in this repository as
                    // well as allay-server
                    excludeGroup("org.allaymc.allay")
                }
            }
        }

        project.afterEvaluate { afterEvaluate(project, allay, cobalt) }
    }

    private fun afterEvaluate(
        project: Project,
        allay: AllayDslExtension,
        cobalt: CobaltDslExtension,
    ) {
        val api = allay.api.orNull
        val server = allay.server.orNull
        val cobaltApiVersion = cobalt.api.orNull
        val cobaltServerVersion = cobalt.server.orNull ?: cobaltApiVersion
        val cobaltConfigured = cobalt.api.isPresent || cobalt.server.isPresent || !cobalt.apiOnly.get()
        val hasAllayTarget = allay.api.isPresent || server != "+" || !allay.apiOnly.get()

        if (cobaltApiVersion != null && cobaltApiVersion.isBlank()) {
            throw GradleException("cobalt.api must not be blank.")
        }
        if (cobalt.server.orNull?.isBlank() == true) {
            throw GradleException("cobalt.server must not be blank.")
        }
        if (cobaltConfigured && hasAllayTarget) {
            throw GradleException("Configure either allay or cobalt dependencies, not both.")
        }
        if (cobaltConfigured && cobalt.apiOnly.get() && cobaltApiVersion.isNullOrBlank()) {
            throw GradleException("cobalt.api is required when cobalt.apiOnly is enabled.")
        }
        if (cobaltConfigured && !cobalt.apiOnly.get() && cobaltServerVersion.isNullOrBlank()) {
            throw GradleException("cobalt.server or cobalt.api is required when apiOnly is disabled.")
        }
        if (!cobaltConfigured && allay.apiOnly.get() && api.isNullOrBlank()) {
            throw GradleException("allay.api is required when allay.apiOnly is enabled.")
        }
        if (
            !cobaltConfigured &&
            (api?.contains("SNAPSHOT", ignoreCase = true) == true ||
                server?.contains("SNAPSHOT", ignoreCase = true) == true)
        ) {
            project.repositories.maven("https://central.sonatype.com/repository/maven-snapshots/")
        }

        val dependency = if (cobaltConfigured) {
            project.repositories.maven(Constants.JITPACK_REPOSITORY) {
                metadataSources {
                    mavenPom()
                    artifact()
                }
            }
            if (cobalt.apiOnly.get()) {
                "${Constants.COBALT_DEPENDENCY_GROUP}:api:${cobaltApiVersion}"
            } else {
                "${Constants.COBALT_DEPENDENCY_GROUP}:server:$cobaltServerVersion"
            }
        } else if (!allay.apiOnly.get()) {
            "${Constants.ALLAY_DEPENDENCY_GROUP}:server:${server}"
        } else {
            "${Constants.ALLAY_DEPENDENCY_GROUP}:api:${api}"
        }
        project.dependencies {
            add("compileOnly", dependency)
        }

        val shadowJarTask = if (
            project.plugins.hasPlugin("com.gradleup.shadow") ||
            project.plugins.hasPlugin("com.github.johnrengelman.shadow")
        ) {
            project.tasks.named("shadowJar", Jar::class.java)
        } else {
            project.tasks.register<ShadowJarTask>("shadowJar")
        }

        project.tasks.register<RunServerTask>("runServer") {
            dependsOn(shadowJarTask)
            pluginJar.set(shadowJarTask.flatMap { it.archiveFile })
            serverDependency.set(
                if (cobaltConfigured) {
                    "${Constants.COBALT_DEPENDENCY_GROUP}:server:$cobaltServerVersion"
                } else {
                    "${Constants.ALLAY_DEPENDENCY_GROUP}:server:${server}"
                }
            )
        }

        val generatePluginDescriptor =
            if (cobaltConfigured) cobalt.generatePluginDescriptor else allay.generatePluginDescriptor
        val plugin = if (cobaltConfigured) cobalt.plugin else allay.plugin
        if (generatePluginDescriptor.get()) {
            val generatePluginDescriptorTask =
                project.tasks.register<GeneratePluginDescriptorTask>("generatePluginDescriptor") {
                    outputFile.set(project.layout.buildDirectory.file("resources/main/plugin.json"))

                    pluginEntrance.set(plugin.entrance)
                    pluginName.set(plugin.name)
                    pluginVersion.set(plugin.version)
                    pluginAuthors.set(plugin.authors)
                    pluginApiVersion.set(plugin.apiVersion)
                    pluginDescription.set(plugin.description)
                    pluginDependencies.set(plugin.dependencies)
                    pluginWebsite.set(plugin.website)

                    projectName.set(project.name)
                    projectVersion.set(project.version.toString())
                    projectDescription.set(project.description)
                }

            project.tasks.named("processResources") {
                dependsOn(generatePluginDescriptorTask)
            }
        }
    }
}
