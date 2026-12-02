package com.unearthlycats.cobalt.gradle.plugin

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import org.gradle.testkit.runner.GradleRunner

class CobaltGradlePluginTest {
    @Test
    fun `Cobalt API mode uses the API module`() {
        val output = printCompileOnlyDependencies(
            """
            allay {
                api = "0.30.0"
                cobaltApiVersion = "0.1.0"
            }
            """.trimIndent(),
        )

        assertContains(output, "com.github.unearthlycats.Cobalt:api:0.1.0")
        assertFalse(output.contains("org.allaymc.allay:api:"))
    }

    @Test
    fun `Cobalt server mode uses the server module`() {
        val output = printCompileOnlyDependencies(
            """
            allay {
                cobaltApiVersion = "0.1.0"
                apiOnly = false
            }
            """.trimIndent(),
        )

        assertContains(output, "com.github.unearthlycats.Cobalt:server:0.1.0")
    }

    @Test
    fun `Cobalt server mode honors the configured server version`() {
        val output = printCompileOnlyDependencies(
            """
            allay {
                cobaltApiVersion = "0.1.0"
                apiOnly = false
                server = "0.2.0"
            }
            """.trimIndent(),
        )

        assertContains(output, "com.github.unearthlycats.Cobalt:server:0.2.0")
    }

    @Test
    fun `default mode retains the Allay API dependency`() {
        val output = printCompileOnlyDependencies(
            """
            allay {
                api = "0.17.0"
            }
            """.trimIndent(),
        )

        assertContains(output, "org.allaymc.allay:api:0.17.0")
        assertFalse(output.contains("com.github.unearthlycats.Cobalt:"))
    }

    private fun printCompileOnlyDependencies(extension: String): String {
        val projectDir = Files.createTempDirectory("cobaltgradle-test").toFile()

        try {
            File(projectDir, "build.gradle.kts").writeText(
                """
                plugins {
                    java
                    id("com.unearthlycats.cobalt.gradle")
                }

                $extension

                tasks.register("printCompileOnly") {
                    doLast {
                        println(
                            "compileOnly=" + configurations.getByName("compileOnly").dependencies.map {
                                it.group + ":" + it.name + ":" + it.version
                            }
                        )
                    }
                }
                """.trimIndent(),
            )

            return GradleRunner.create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("printCompileOnly")
                .build()
                .output
        } finally {
            projectDir.deleteRecursively()
        }
    }
}
