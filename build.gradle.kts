plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
}

// Shown in the About window (Help > About), read from app.properties that processResources fills in.
version = "1.0.0"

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

tasks.processResources {
    val appVersion = project.version.toString()
    inputs.property("version", appVersion)
    filesMatching("**/app.properties") {
        expand("version" to appVersion)
    }
}

tasks.test {
    useJUnitPlatform()
    systemProperty("lotto.expectedVersion", project.version.toString())
}

// The start scripts of installDist/distZip put every jar on the class path, where JavaFX refuses to start
// ("JavaFX runtime components are missing"). Put the JavaFX jars on the module path instead, like `run` does.
// The JavaFX jars hold native libraries for the system that ran the build, so the zip only runs there.
tasks.startScripts {
    val javafxJars = classpath!!.filter { it.name.startsWith("javafx-") }
    classpath = classpath!!.minus(javafxJars)
    defaultJvmOpts = listOf(
        "--module-path", "APP_HOME_PLACEHOLDER/lib",
        "--add-modules", "javafx.controls",
        "--enable-native-access=javafx.graphics",
    )
    doLast {
        unixScript.writeText(unixScript.readText().replace("APP_HOME_PLACEHOLDER", "'\"\$APP_HOME\"'"))
        windowsScript.writeText(windowsScript.readText().replace("APP_HOME_PLACEHOLDER", "%APP_HOME%"))
    }
}
