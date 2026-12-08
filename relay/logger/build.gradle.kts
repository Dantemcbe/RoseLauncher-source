plugins {
    id("java-library")
    kotlin("jvm")
}

group = "com.dantekt.roserelay"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

dependencies {
    api(libs.bundles.netty)
    api(project(":relay:Protocol:bedrock-connection"))
}

kotlin {
    jvmToolchain(17)
}
