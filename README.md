# CobaltGradle

CobaltGradle is a Gradle plugin for developing plugins for Cobalt and Allay servers. It retains the original Allay plugin-development workflow while allowing projects to compile against the separately published Cobalt API.

## Features

- Adds the API or server dependency to a plugin project without bundling it into the plugin jar.
- Generates `plugin.json` from project and plugin metadata.
- Builds a shaded plugin jar, with support for the Shadow plugin when it is already applied.
- Provides a `runServer` task for launching a local test server.
- Publishes the Gradle plugin artifact through JitPack.

## Install the Gradle plugin

CobaltGradle is published as the `plugin` module of this repository:

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://jitpack.io")
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.unearthlycats.cobalt.gradle") {
                useModule("com.github.unearthlycats.CobaltGradle:plugin:${requested.version}")
            }
        }
    }
}
```

```kotlin
// build.gradle.kts
plugins {
    id("com.unearthlycats.cobalt.gradle") version "0.1.0"
}
```

## Use the Cobalt API

The Cobalt API is a separate project and artifact: [`unearthlycats/Cobalt`](https://github.com/unearthlycats/Cobalt). JitPack's multi-module coordinates for its `api` module are `com.github.unearthlycats.Cobalt:api:<tag>`. The published `0.1.0` artifact is available and declares its API dependencies transitively.

For a regular Java or Kotlin project, use it as a compile-only dependency:

**Maven**

```xml
<repositories>
  <repository>
    <id>jitpack.io</id>
    <url>https://jitpack.io</url>
  </repository>
</repositories>

<dependencies>
  <dependency>
    <groupId>com.github.unearthlycats.Cobalt</groupId>
    <artifactId>api</artifactId>
    <version>0.1.0</version>
    <scope>provided</scope>
  </dependency>
</dependencies>
```

**Gradle Kotlin DSL**

```kotlin
repositories {
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("com.github.unearthlycats.Cobalt:api:0.1.0")
}
```

When using CobaltGradle, configure the Cobalt repository tag separately from `api`, which continues to describe the API compatibility version written to `plugin.json`:

```kotlin
allay {
    api = "0.30.0"
    cobaltApiVersion = "0.1.0"
    apiOnly = true

    plugin {
        name = "ExamplePlugin"
        entrance = "example.ExamplePlugin"
        apiVersion = ">=0.30.0"
        authors += "YourName"
    }
}
```

Set `apiOnly = false` to compile against Cobalt's `server` module instead. In Cobalt mode, `runServer` uses the Cobalt API tag by default; set `server` to override the Cobalt server tag. Leave `cobaltApiVersion` unset to retain the original Allay behavior, where `api` selects `org.allaymc.allay:api` and `server` selects `org.allaymc.allay:server`.

The API's documented plugin lifecycle uses `org.allaymc.api.plugin.Plugin`:

```kotlin
package example

import org.allaymc.api.plugin.Plugin

class ExamplePlugin : Plugin() {
    override fun onLoad() = pluginLogger.info("ExamplePlugin loaded!")
    override fun onEnable() = pluginLogger.info("ExamplePlugin enabled!")
    override fun onDisable() = pluginLogger.info("ExamplePlugin disabled!")
}
```

The API dependency is `compileOnly`; do not shade the server API into the plugin jar. The API classes and their transitive compile-time dependencies come from the API artifact, not a local reimplementation in CobaltGradle.

## Build and publish

Run the complete project and publication checks with Java 21:

```shell
./gradlew clean build
./gradlew -p plugin clean build publishToMavenLocal
```

JitPack publishes this Gradle plugin as:

```text
com.github.unearthlycats.CobaltGradle:plugin:<version>
```

Push a version tag to the `unearthlycats/CobaltGradle` repository; consumers can use that tag as `<version>`. JitPack also supports commit SHA versions and branch snapshots such as `main-SNAPSHOT`. The repository's `jitpack.yml` sets Java 21 and builds the standalone plugin build, including its Maven publication. No Maven Central credentials are required.

## License and attribution

This fork retains the upstream project's LGPL-3.0 license and attribution. CobaltGradle is maintained separately from both Allay and the Cobalt API project.
