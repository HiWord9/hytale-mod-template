import org.jetbrains.gradle.ext.Application
import org.jetbrains.gradle.ext.runConfigurations
import org.jetbrains.gradle.ext.settings

plugins {
    java
    kotlin("jvm") version "2.3.0"

    id("org.jetbrains.gradle.plugin.idea-ext") version "1.4"
}

repositories {
    mavenCentral()
}

val version         = properties["version"] as String
val modGroup        = properties["mod_group"] as String
val modName         = properties["mod_name"] as String
val modDescription  = properties["mod_description"] as String
val main            = properties["main"] as String
val includesPack    = (properties["includes_pack"] as String).toBoolean()
val serverVersion   = properties["server_version"] as String
val javaVersion     = (properties["java_version"] as String).toInt()

val hytaleServerHome: String =
    if (project.hasProperty("hytale_server_home"))
        properties["hytale_server_home"] as String
    else "./libs/hytale-server"

if (!file(hytaleServerHome).exists()) {
    throw GradleException("""
        Failed to find Hytale at the expected location. 
        Please make sure you have installed the game. 
        The expected location can be changed using the hytale_server_home property. 
        Currently looking in $hytaleServerHome
    """.trimIndent())
}

if (isKotlinProject()) {
    println("Detected Kotlin files, configuring Kotlin JVM toolchain with version $javaVersion")
    kotlin {
        jvmToolchain(javaVersion)
    }
} else {
    println("Configuring Java toolchain with version $javaVersion")
    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(javaVersion))
        }
    }
}

dependencies {
    implementation(files("$hytaleServerHome/Server/HytaleServer.jar"))
}

val serverRunDir = file("$projectDir/run")
if (!serverRunDir.exists()) {
    serverRunDir.mkdirs()
}

fun createServerRunArguments(): String {
    val programParameters = mutableListOf<String>()
    programParameters += "--allow-op"
    programParameters += "--disable-sentry"
    programParameters += "--assets=\"${file(hytaleServerHome).path}/Assets.zip\""
    return programParameters.joinToString(" ")
}

idea.project.settings.runConfigurations {
    create<Application>("HytaleServer") {
        mainClass = "com.hypixel.hytale.Main"
        moduleName = "${project.idea.module.name}.main"
        programParameters = createServerRunArguments()
        workingDirectory = serverRunDir.absolutePath
    }
}

tasks.processResources {
    val expandProps = mapOf(
        "version"           to version,
        "mod_group"         to modGroup,
        "mod_name"          to modName,
        "mod_description"   to modDescription,
        "main"              to main,
        "includes_pack"     to includesPack,
        "server_version"    to serverVersion,
        "java_version"      to javaVersion
    )
    inputs.properties(expandProps)
    filesMatching("manifest.json") {
        expand(expandProps)
    }
}

fun isKotlinProject(): Boolean {
    return containsFileEndingWith(File("src"), ".kt")
}

fun containsFileEndingWith(file: File, extension: String): Boolean {
    if (file.isDirectory) {
        for (subfile in file.list())
            if (containsFileEndingWith(file.resolve(subfile), extension))
                return true
    } else if (file.isFile) {
        return file.name.endsWith(extension)
    }
    return false
}