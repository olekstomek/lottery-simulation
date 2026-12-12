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

// `./gradlew jpackage` builds a self-contained app (with its own Java runtime and JavaFX, no JDK needed to run it)
// for the system it runs on, in build/jpackage. -PjpackageType picks the kind: app-image (a folder, the default),
// deb or rpm on Linux, dmg or pkg on macOS, msi or exe on Windows (those two need WiX installed).
val jpackageType = providers.gradleProperty("jpackageType").orElse("app-image")
val jpackageInput = layout.buildDirectory.dir("jpackage/input")
val jpackageModules = layout.buildDirectory.dir("jpackage/modules")
val jpackageDest = layout.buildDirectory.dir("jpackage/dist")

val prepareJpackage = tasks.register<Sync>("prepareJpackage") {
    val runtimeJars = configurations.runtimeClasspath
    into(layout.buildDirectory.dir("jpackage"))
    // The app jar runs on the class path; the JavaFX jars are linked into the bundled runtime as modules.
    into("input") { from(tasks.jar) }
    into("modules") { from(runtimeJars.map { files -> files.filter { it.name.startsWith("javafx-") } }) }
    preserve { include("dist/**") }
}

tasks.register<Exec>("jpackage") {
    group = "distribution"
    description = "Builds a self-contained app or installer with jpackage for the current operating system."
    dependsOn(prepareJpackage)
    val launcher = javaToolchains.launcherFor(java.toolchain)
    val isWindows = System.getProperty("os.name").startsWith("Windows")
    val isMac = System.getProperty("os.name").startsWith("Mac")
    val appVersion = project.version.toString()
    val mainJar = tasks.jar.flatMap { it.archiveFileName }
    val mainClass = application.mainClass
    val type = jpackageType
    val input = jpackageInput
    val modules = jpackageModules
    inputs.dir(jpackageInput)
    inputs.dir(jpackageModules)
    inputs.property("type", jpackageType)
    val destDir = jpackageDest
    outputs.dir(destDir)
    executable = launcher.get().metadata.installationPath
        .file(if (isWindows) "bin/jpackage.exe" else "bin/jpackage").asFile.absolutePath
    doFirst { destDir.get().asFile.deleteRecursively() }
    argumentProviders.add(CommandLineArgumentProvider {
        val args = mutableListOf(
            "--type", type.get(),
            "--name", if (isWindows || isMac) "Lotto Simulator" else "lotto-simulator",
            "--app-version", appVersion,
            "--vendor", "olekstomek",
            "--description", "Lotto 6/49 draw simulator",
            "--input", input.get().asFile.absolutePath,
            "--main-jar", mainJar.get(),
            "--main-class", mainClass.get(),
            "--module-path", modules.get().asFile.absolutePath,
            "--add-modules", "javafx.controls",
            "--java-options", "--enable-native-access=javafx.graphics",
            "--dest", destDir.get().asFile.absolutePath,
        )
        when (type.get()) {
            "deb", "rpm" -> args += listOf("--linux-shortcut", "--linux-menu-group", "Game")
            "msi", "exe" -> args += listOf("--win-menu", "--win-shortcut", "--win-dir-chooser")
        }
        args
    })
}
