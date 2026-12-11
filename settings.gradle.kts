plugins {
    // lets the Java toolchain in build.gradle.kts download JDK 25 when it is not installed
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "lottery-simulation"
