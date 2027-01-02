import io.papermc.fill.model.BuildChannel
import io.papermc.paperweight.util.*
import java.time.Instant
import xyz.jpenilla.runpaper.task.RunServer

plugins {
    `java-library`
    `maven-publish`
    idea
    id("io.papermc.paperweight.core")
    id("io.papermc.paperweight.paper-checkstyle")
    alias(libs.plugins.fill)
    alias(libs.plugins.run.paper) apply false
}

val paperMavenPublicUrl = "https://repo.papermc.io/repository/maven-public/"

dependencies {
    paperclip(libs.paperclip)
}

paperCheckstyle {
    directoriesToSkipFile = layout.projectDirectory.file(".checkstyle/ignored_directories.txt")
}

abstract class Services {
    @get:Inject
    abstract val archiveOperations: ArchiveOperations
}
val services = objects.newInstance<Services>()

if (project.providers.gradleProperty("publishDevBundle").isPresent) {
    publishing {
        publications.create<MavenPublication>("devBundle") {
            artifactId = "dev-bundle"
            from(components["devBundle"])
            // Remove dependencies from pom, dev bundle is designed for gradle module metadata consumers
            pom.withXml { asNode().children().removeIf { (it as groovy.util.Node).name().toString().endsWith("dependencies") } }
        }
    }
}


configurations.consumable("runtimeConfiguration") {
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
    extendsFrom(configurations.getByName(sourceSets.main.get().runtimeElementsConfigurationName))
}

// Configure mockito agent that is needed in newer java versions
val mockitoAgent = configurations.register("mockitoAgent")
abstract class MockitoAgentProvider : CommandLineArgumentProvider {
    @get:CompileClasspath
    abstract val fileCollection: ConfigurableFileCollection

    override fun asArguments(): Iterable<String> {
        return listOf("-javaagent:" + fileCollection.files.single().absolutePath)
    }
}

dependencies {
    implementation(project(":paper-api"))
    implementation(platform(libs.leafpile.bom))
    implementation(libs.leafpile.common)
    implementation(libs.leafpile.concurrentutil)
    implementation(libs.leafpile.converter)
    implementation(libs.leafpile.ioutil)
    implementation(libs.jline.terminal.ffm)
    implementation(platform(libs.pearl.bom))
    implementation(libs.pearl.console.log4j)
    implementation(libs.adventure.text.serializer.ansi)

    implementation(libs.crumple) {
        isTransitive = false
    }
    implementation(libs.netty.codec.haproxy) // Add support for proxy protocol
    implementation(libs.log4j.iostreams)
    implementation(libs.asm.commons)
    implementation(libs.configurate.yaml)
    compileOnly(libs.jsr305) // javax.annotation

    // Deps that were previously in the API but have now been moved here for backwards compat, eventually to be removed
    runtimeOnly(libs.commons.lang)
    runtimeOnly(libs.sqlite.jdbc)
    runtimeOnly(libs.mysql.connector.j)
    runtimeOnly(libs.disruptor)
    implementation(libs.json.simple) { // change to runtimeOnly once Timings is removed
        isTransitive = false // includes junit
    }

    testImplementation(libs.classgraph) // For mob goal test
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.junit.platform.suite.engine)
    testImplementation(libs.hamcrest)
    testImplementation(libs.mockito.core)
    mockitoAgent(libs.mockito.core) { isTransitive = false } // Configure mockito agent that is needed in newer java versions
    testImplementation(libs.asm.tree)
    testImplementation(libs.junit.pioneer) // CartesianTest

    // Spark
    implementation(libs.spark.api)
    implementation(libs.spark.paper)
}

tasks.jar {
    manifest {
        val git = Git(rootProject.layout.projectDirectory.path)
        val mcVersion = rootProject.providers.gradleProperty("mcVersion").get()
        val build = System.getenv("BUILD_NUMBER") ?: null
        val buildTime = providers.environmentVariable("BUILD_STARTED_AT").map(Instant::parse).orElse(Instant.EPOCH).get()
        val gitHash = git.exec(providers, "rev-parse", "--short=7", "HEAD").get().trim()
        val implementationVersion = "$mcVersion-${build ?: "DEV"}-$gitHash"
        val date = git.exec(providers, "show", "-s", "--format=%ci", gitHash).get().trim()
        val gitBranch = git.exec(providers, "rev-parse", "--abbrev-ref", "HEAD").get().trim()
        attributes(
            "Main-Class" to "org.bukkit.craftbukkit.Main",
            "Implementation-Title" to "Paper",
            "Implementation-Version" to implementationVersion,
            "Implementation-Vendor" to date,
            "Specification-Title" to "Paper",
            "Specification-Version" to project.version,
            "Specification-Vendor" to "Paper Team",
            "Brand-Id" to "papermc:paper",
            "Brand-Name" to "Paper",
            "Build-Number" to (build ?: ""),
            "Build-Time" to buildTime.toString(),
            "Git-Branch" to gitBranch,
            "Git-Commit" to gitHash,
        )
        for (tld in setOf("net", "com", "org")) {
            attributes("$tld/bukkit", "Sealed" to true)
        }
    }
}

// Compile tests with -parameters for better junit parameterized test names
tasks.compileTestJava {
    options.compilerArgs.add("-parameters")
}

// Bump compile tasks to 1GB memory to avoid OOMs
tasks.withType<JavaCompile>().configureEach {
    options.forkOptions.memoryMaximumSize = "1G"
}

val scanJarForBadCalls = tasks.register<io.papermc.paperweight.tasks.ScanJarForBadCalls>("scanJarForBadCalls") {
    badAnnotations.add("Lio/papermc/paper/annotation/DoNotUse;")
    jarToScan.set(tasks.jar.flatMap { it.archiveFile })
    classpath.from(configurations.compileClasspath)
}
tasks.check {
    dependsOn(scanJarForBadCalls)
}

tasks.test {
    include("**/**TestSuite.class")
    workingDir = temporaryDir
    useJUnitPlatform {
        forkEvery = 1
        excludeTags("Slow")
    }

    // Configure mockito agent that is needed in newer java versions
    val provider = objects.newInstance<MockitoAgentProvider>()
    provider.fileCollection.from(mockitoAgent)
    jvmArgumentProviders.add(provider)

    // Hides repeated jline/joml warnings due to forking
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    systemProperty("joml.nounsafe", true)
}

tasks.withType<io.papermc.paperweight.tasks.CreateBundlerJar>().configureEach {
    extraManifestMainAttributes = mapOf(
        "Enable-Native-Access" to "ALL-UNNAMED",
    )
}

val generatedDir: java.nio.file.Path = layout.projectDirectory.dir("src/generated/java").asFile.toPath()
idea {
    module {
        generatedSourceDirs.add(generatedDir.toFile())
    }
}
sourceSets {
    main {
        java {
            srcDir(generatedDir)
        }
    }
}

fun TaskContainer.registerRunTask(
    name: String,
    block: RunServer.() -> Unit
): TaskProvider<RunServer> = register<RunServer>(name) {
    group = "runs"
    version.set(paperweight.minecraftVersion)
    mainClass.set("org.bukkit.craftbukkit.Main")
    runDirectory.set(rootProject.layout.projectDirectory.dir(providers.gradleProperty("paper.runWorkDir").getOrElse("run")))
    javaLauncher.set(project.javaToolchains.launcherFor {
        languageVersion.set(JavaLanguageVersion.of(25))
        @Suppress("UnstableApiUsage")
        vendor.set(JvmVendorSpec.JETBRAINS)
    })
    jvmArgs("-XX:+AllowEnhancedClassRedefinition", "--enable-native-access=ALL-UNNAMED")

    if (rootProject.childProjects["test-plugin"] != null) {
        pluginJars(rootProject.project(":test-plugin").tasks.jar.flatMap { it.archiveFile })
    }

    systemProperty("net.kyori.adventure.text.warnWhenLegacyFormattingDetected", true)
    // RunServer disables the watchdog by default, but Paper only does when asked
    systemProperty("disable.watchdog", providers.gradleProperty("paper.runDisableWatchdog").getOrElse("false") == "true")
    systemProperty("io.papermc.paper.suppress.sout.nags", true)
    systemProperty("paper.alwaysPrintWarningState", true)
    systemProperty("paper.maxChatCommandInputSize", 32767)
    systemProperty("paper.disableMigrationDelay", true)
    systemProperty("joml.nounsafe", true)
    systemProperty("paper.updatingMinecraft", providers.gradleProperty("updatingMinecraft").getOrElse("false").toBoolean())

    val memoryGb = providers.gradleProperty("paper.runMemoryGb").getOrElse("2")
    minHeapSize = "${memoryGb}G"
    maxHeapSize = "${memoryGb}G"

    block(this)
}

tasks.registerRunTask("runServer") {
    description = "Spin up a test server from the Mojang mapped server jar"
    runClasspath.from(tasks.jar)
    runClasspath.from(configurations.runtimeClasspath)
}

tasks.registerRunTask("runDevServer") {
    description = "Spin up a test server without assembling a jar"
    runClasspath.from(sourceSets.main.map { it.runtimeClasspath })
    systemProperty("paper.disableStartupVersionCheck", "")
}

tasks.registerRunTask("runBundler") {
    description = "Spin up a test server from the Mojang mapped bundler jar"
    runClasspath.from(tasks.createBundlerJar.flatMap { it.outputZip })
    mainClass.set(null as String?)
}
tasks.registerRunTask("runPaperclip") {
    description = "Spin up a test server from the Mojang mapped Paperclip jar"
    runClasspath.from(tasks.createPaperclipJar.flatMap { it.output })
    mainClass.set(null as String?)
}

fill {
    project("paper")
    versionFamily(paperweight.minecraftVersion.map { it.split(".", "-").takeWhile { part -> part.toIntOrNull() != null }.take(2).joinToString(".") })
    version(paperweight.minecraftVersion)

    build {
        channel = providers.gradleProperty("channel").map { BuildChannel.valueOf(it.uppercase()) }

        downloads {
            register("server:default") {
                file = tasks.createPaperclipJar.flatMap { it.output }
                nameResolver.set { project, _, version, build -> "$project-$version-$build.jar" }
            }
        }
    }
}
