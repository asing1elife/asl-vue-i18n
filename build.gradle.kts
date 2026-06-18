plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.6.0"
}

group = "com.asl"
version = "0.1.3"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        local("/Users/asing1elife/Applications/IntelliJ IDEA.app/Contents")
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

intellijPlatform {
    pluginConfiguration {
        name = "ASL Vue I18n"
        ideaVersion {
            sinceBuild = "261"
        }
    }
}

tasks.named("buildSearchableOptions") {
    enabled = false
}
