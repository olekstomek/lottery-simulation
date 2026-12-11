plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenCentral()
}

java {
    // Builds with any JDK 21 or newer (21 and 25 are LTS); the bytecode targets Java 21.
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
    options.encoding = "UTF-8"
}

javafx {
    // JavaFX 21 is an LTS line and runs on JDK 21+. JavaFX 26 needs JDK 24+, JavaFX 27 needs JDK 25+.
    version = "21.0.13.1"
    modules("javafx.controls")
}

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "lotto.ui.LottoApp"
}

tasks.test {
    useJUnitPlatform()
}
