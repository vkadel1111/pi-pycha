import org.jetbrains.intellij.platform.gradle.IntelliJPlatformType
import org.jetbrains.intellij.platform.gradle.TestFrameworkType

plugins {
    kotlin("jvm") version "2.0.21"
    id("org.jetbrains.intellij.platform") version "2.1.0"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        create(
            providers.gradleProperty("platformType"),
            providers.gradleProperty("platformVersion"),
        )
        bundledPlugins(
            providers.gradleProperty("platformBundledPlugins").map { it.split(',').map(String::trim) },
        )
        // Required by the instrumentCode task, which post-processes the compiled classes.
        instrumentationTools()
        // The IntelliJ Plugin Verifier CLI used by the verifyPlugin task.
        pluginVerifier()
        testFramework(TestFrameworkType.Platform)
    }
    testImplementation("junit:junit:4.13.2")
}

kotlin {
    jvmToolchain(providers.gradleProperty("javaVersion").get().toInt())
}

intellijPlatform {
    // Indexing settings into searchable options launches a headless IDE on every build. The plugin
    // has a single settings page, so the index is not worth the build time it costs.
    buildSearchableOptions = false

    pluginConfiguration {
        name = providers.gradleProperty("pluginName")
        version = providers.gradleProperty("pluginVersion")
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = providers.gradleProperty("pluginUntilBuild")
        }
    }
    pluginVerification {
        ides {
            // recommended() resolves PyCharm 2025.3, which no longer publishes under the
            // pycharm-community coordinates since that line unified the editions, so the IDEs to
            // verify against are pinned. Widening this list is a follow-up once the IntelliJ
            // Platform Gradle Plugin is upgraded and knows the new naming.
            ide(IntelliJPlatformType.PyCharmCommunity, "2024.2.5")
            ide(IntelliJPlatformType.IntellijIdeaCommunity, "2024.2.5")
        }
    }
}

tasks {
    test {
        useJUnit()
    }
}
