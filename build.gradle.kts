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
val jpackageIcons = layout.projectDirectory.dir("src/packaging/icons")

// Windows Installer finds the installed copy to replace by this id. It must never change: with a new one,
// the next version installs next to the old one instead of upgrading it.
val windowsUpgradeUuid = "ca0d6d5f-40b8-410f-a2f4-bcc2eea57a4e"

// MSI and macOS bundles take only numbers (major.minor.patch, MSI up to 255.255.65535), so a version like
// 1.1.0-rc1 would only fail in the Windows or macOS job of a release. printVersion (the first step of that
// workflow) and jpackage check it first.
fun checkPackageVersion(version: String) {
    val parts = Regex("""(\d{1,3})\.(\d{1,3})\.(\d{1,5})""").matchEntire(version)
        ?.groupValues?.drop(1)?.map { it.toInt() }
    require(parts != null && parts[0] in 1..255 && parts[1] <= 255 && parts[2] <= 65535) {
        "version \"$version\" in build.gradle.kts must be major.minor.patch with only numbers, " +
            "major 1-255, minor up to 255 and patch up to 65535 (what MSI and macOS packages accept)"
    }
}

// Prints the version for the release workflow, which checks that the pushed tag matches it.
tasks.register("printVersion") {
    group = "help"
    description = "Prints the app version, after checking that packages accept it."
    val appVersion = project.version.toString()
    doLast {
        checkPackageVersion(appVersion)
        println(appVersion)
    }
}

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
    val icon = jpackageIcons.file(
        when {
            isWindows -> "lotto.ico"
            isMac -> "lotto.icns"
            else -> "lotto.png"
        }
    )
    inputs.dir(jpackageInput)
    inputs.dir(jpackageModules)
    inputs.file(icon)
    inputs.property("type", jpackageType)
    inputs.property("version", appVersion)
    val destDir = jpackageDest
    outputs.dir(destDir)
    doFirst {
        checkPackageVersion(appVersion)
        // Looked up only now, so configuring the build (IDE sync, `./gradlew tasks`) never fetches JDK 25 for it.
        executable = launcher.get().metadata.installationPath
            .file(if (isWindows) "bin/jpackage.exe" else "bin/jpackage").asFile.absolutePath
        destDir.get().asFile.deleteRecursively()
    }
    argumentProviders.add(CommandLineArgumentProvider {
        val args = mutableListOf(
            "--type", type.get(),
            "--name", if (isWindows || isMac) "Lotto Simulator" else "lotto-simulator",
            "--app-version", appVersion,
            "--vendor", "olekstomek",
            "--description", "Lotto 6/49 draw simulator",
            "--icon", icon.asFile.absolutePath,
            "--input", input.get().asFile.absolutePath,
            "--main-jar", mainJar.get(),
            "--main-class", mainClass.get(),
            "--module-path", modules.get().asFile.absolutePath,
            "--add-modules", "javafx.controls",
            // jpackage's own defaults plus compression: the installed runtime shrinks from about 100 MB to 65 MB.
            // These options replace the defaults, so the first four have to stay.
            "--jlink-options",
            "--strip-native-commands --strip-debug --no-man-pages --no-header-files --compress=zip-6",
            "--java-options", "--enable-native-access=javafx.graphics",
            "--dest", destDir.get().asFile.absolutePath,
        )
        when (type.get()) {
            "deb", "rpm" -> args += listOf("--linux-shortcut", "--linux-menu-group", "Game")
            "msi", "exe" -> args += listOf(
                "--win-menu", "--win-shortcut", "--win-dir-chooser", "--win-upgrade-uuid", windowsUpgradeUuid,
            )
        }
        args
    })
}
