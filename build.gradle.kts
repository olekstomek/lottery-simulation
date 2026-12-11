plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenCentral()
}

java {
    // Compiles, tests and runs with JDK 25 (LTS). Gradle uses an installed JDK 25 if it finds one,
    // otherwise downloads it (foojay resolver in settings.gradle.kts), so any JDK 17+ can start the build.
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

javafx {
    // JavaFX 27 needs JDK 25+.
    version = "27.0.1.1"
    modules("javafx.controls")
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "lotto.ui.LottoApp"
    // JavaFX loads native libraries; without this JDK 25 prints restricted-method warnings.
    applicationDefaultJvmArgs = listOf("--enable-native-access=javafx.graphics")
}

tasks.test {
    useJUnitPlatform()
}
