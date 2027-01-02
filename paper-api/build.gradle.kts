import io.papermc.paperweight.checkstyle.JavadocTag

plugins {
    `java-library`
    `maven-publish`
    idea
    id("io.papermc.paperweight.paper-checkstyle")
}

java {
    withSourcesJar()
    withJavadocJar()
}

val projectCustomJavadocTags = setOf(
    JavadocTag("apiNote", "a", "API Note:"),
)

paperCheckstyle {
    customJavadocTags = projectCustomJavadocTags
    directoriesToSkipFile = layout.projectDirectory.file(".checkstyle/ignored_directories.txt")
}

val apiAndDocs: Configuration = configurations.create("apiAndDocs")
configurations.api {
    extendsFrom(apiAndDocs)
}
val javadocSourcepath: Configuration = configurations.create("javadocSourcepath") {
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.DOCUMENTATION))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(DocsType.DOCS_TYPE_ATTRIBUTE, objects.named(DocsType.SOURCES))
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
    }
}

// Configure mockito agent that is needed in newer Java versions
val mockitoAgent = configurations.register("mockitoAgent")
abstract class MockitoAgentProvider : CommandLineArgumentProvider {
    @get:CompileClasspath
    abstract val fileCollection: ConfigurableFileCollection

    override fun asArguments(): Iterable<String> {
        return listOf("-javaagent:" + fileCollection.files.single().absolutePath)
    }
}

dependencies {
    // api dependencies are listed transitively to API consumers
    api(libs.guava)
    api(libs.gson)
    api(libs.snakeyaml)
    api(libs.joml)
    api(libs.fastutil)
    api(libs.log4j.api)
    api(libs.slf4j.api)
    api(libs.brigadier)

    // Deprecate bungeecord-chat in favor of adventure
    api(libs.bungeecord.chat) {
        exclude("com.google.guava", "guava")
    }

    apiAndDocs(platform(libs.adventure.bom))
    apiAndDocs(libs.adventure.api)
    apiAndDocs(libs.adventure.key)
    apiAndDocs(libs.adventure.text.minimessage)
    apiAndDocs(libs.adventure.text.serializer.gson)
    apiAndDocs(libs.adventure.text.serializer.legacy)
    apiAndDocs(libs.adventure.text.serializer.plain)
    apiAndDocs(libs.adventure.text.logger.slf4j)

    api(libs.maven.resolver.provider) // make API dependency for Paper Plugins
    implementation(libs.maven.resolver.connector.basic)
    implementation(libs.maven.resolver.transport.http)

    // Annotations - Slowly migrate to jspecify
    compileOnly(libs.jetbrains.annotations)
    testCompileOnly(libs.jetbrains.annotations)
    javadocSourcepath(libs.jetbrains.annotations) // For adventure-api module requirements

    compileOnlyApi(libs.checker.qual)
    testCompileOnly(libs.checker.qual)

    apiAndDocs(libs.jspecify)

    // Test dependencies
    testImplementation(libs.commons.lang3)
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.hamcrest)
    testImplementation(libs.mockito.core)
    testImplementation(libs.asm.tree)
    mockitoAgent(libs.mockito.core) { isTransitive = false } // configure mockito agent that is needed in newer java versions
    testRuntimeOnly(libs.junit.platform.launcher)

    // checkstyle
    checkstyle(project(":paper-checkstyle"))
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

val outgoingVariants = arrayOf("runtimeElements", "apiElements", "sourcesElements", "javadocElements")
val mainCapability = "${project.group}:${project.name}:${project.version}"
configurations {
    val outgoing = outgoingVariants.map { named(it) }
    for (config in outgoing) {
        config {
            attributes {
                attribute(io.papermc.paperweight.util.mainCapabilityAttribute, mainCapability)
            }
            outgoing {
                capability(mainCapability)
                // Paper-MojangAPI has been merged into Paper-API
                capability("io.papermc.paper:paper-mojangapi:${project.version}")
                capability("com.destroystokyo.paper:paper-mojangapi:${project.version}")
                // Conflict with old coordinates
                capability("com.destroystokyo.paper:paper-api:${project.version}")
                capability("org.spigotmc:spigot-api:${project.version}")
                capability("org.bukkit:bukkit:${project.version}")
            }
        }
    }
}

configure<PublishingExtension> {
    publications.create<MavenPublication>("maven") {
        // For Brigadier API
        outgoingVariants.forEach {
            suppressPomMetadataWarningsFor(it)
        }
        from(components["java"])
    }
}

abstract class GenerateApiVersioningFile : DefaultTask() {
    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @get:Input
    abstract val projectVersion: Property<String>

    @get:Input
    abstract val apiVersion: Property<String>

    @TaskAction
    fun generate() {
        val file = outputFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText("""{"version":"${projectVersion.get()}","currentApiVersion":"${apiVersion.get()}"}""")
    }
}

val generateApiVersioningFile = tasks.register<GenerateApiVersioningFile>("generateApiVersioningFile") {
    outputFile.set(layout.buildDirectory.file("apiVersioning.json"))
    projectVersion.set(project.version.toString())
    apiVersion.set(rootProject.providers.gradleProperty("apiVersion"))
}

tasks.jar {
    from(generateApiVersioningFile.flatMap { it.outputFile })
}

abstract class Services {
    @get:Inject
    abstract val fileSystemOperations: FileSystemOperations
}
val services = objects.newInstance<Services>()

tasks.withType<Javadoc>().configureEach {
    val options = options as StandardJavadocDocletOptions
    options.overview = "src/main/javadoc/overview.html"
    options.use()
    options.isDocFilesSubDirs = true
    options.links(
        "https://guava.dev/releases/33.6.0-jre/api/docs/",
        "https://www.javadocs.dev/org.yaml/snakeyaml/2.2/",
        "https://www.javadocs.dev/org.jetbrains/annotations/${libs.versions.jetbrains.annotations.get()}/",
        "https://www.javadocs.dev/org.joml/joml/1.10.9/",
        "https://www.javadocs.dev/com.google.code.gson/gson/2.15.0",
        "https://jspecify.dev/docs/api/",
        "https://jd.papermc.io/adventure/${libs.versions.adventure.get()}/",
        "https://www.javadocs.dev/org.slf4j/slf4j-api/${libs.versions.slf4j.get()}/",
        "https://logging.apache.org/log4j/2.x/javadoc/log4j-api/",
        "https://www.javadocs.dev/org.apache.maven.resolver/maven-resolver-api/1.7.3",
    )
    options.tags(projectCustomJavadocTags.map { it.toOptionString() })

    inputs.files(javadocSourcepath).ignoreEmptyDirectories().withPropertyName(javadocSourcepath.name + "-configuration")
    val javadocSourcepathElements = javadocSourcepath.elements
    doFirst {
        options.addStringOption(
            "sourcepath",
            javadocSourcepathElements.get().map { it.asFile }.joinToString(separator = File.pathSeparator, transform = File::getPath)
        )
    }

    // workaround for https://github.com/gradle/gradle/issues/4046
    inputs.dir("src/main/javadoc").withPropertyName("javadoc-sourceset")
    val fsOps = services.fileSystemOperations
    doLast {
        fsOps.copy {
            from("src/main/javadoc") {
                include("**/doc-files/**")
            }
            into("build/docs/javadoc")
        }
    }
}

tasks.test {
    useJUnitPlatform()

    // configure mockito agent that is needed in newer java versions
    val provider = objects.newInstance<MockitoAgentProvider>()
    provider.fileCollection.from(mockitoAgent)
    jvmArgumentProviders.add(provider)
}

// Compile tests with -parameters for better junit parameterized test names
tasks.compileTestJava {
    options.compilerArgs.add("-parameters")
}

val scanJarForBadCalls = tasks.register<io.papermc.paperweight.tasks.ScanJarForBadCalls>("scanJarForBadCalls") {
    badAnnotations.add("Lio/papermc/paper/annotation/DoNotUse;")
    jarToScan.set(tasks.jar.flatMap { it.archiveFile })
    classpath.from(configurations.compileClasspath)
}
tasks.check {
    dependsOn(scanJarForBadCalls)
}
