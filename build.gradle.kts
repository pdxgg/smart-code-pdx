plugins {
    id("java")
    id("org.jetbrains.intellij.platform")
}

group = "com.mtl.smartcodepdx"
version = "0.1.1"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

intellijPlatform {
    instrumentCode = false

    pluginConfiguration {
        id = "com.mtl.smartcodepdx"
        name = "smart-code-pdx"
        version = project.version.toString()

        ideaVersion {
            sinceBuild = "252"
        }
    }
}

dependencies {
    intellijPlatform {
        local(providers.gradleProperty("localIdeaPath"))
        pluginVerifier()
    }
}

tasks {
    patchPluginXml {
        sinceBuild.set("252")
    }

    runIde {
        jvmArgs("-Xmx2g")
    }
}
