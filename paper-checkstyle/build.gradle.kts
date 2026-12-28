plugins {
    java
    id("io.papermc.paperweight.paper-checkstyle")
}

val testData = sourceSets.create("testData")

dependencies {
    implementation(libs.checkstyle)
    implementation(libs.jspecify)

    testCompileOnly(libs.jetbrains.annotations)
    testImplementation(testData.output)

    testImplementation(libs.junit5.jupiter)
    testRuntimeOnly(libs.junit5.platform.launcher)
    testData.implementationConfigurationName(libs.jspecify)

    checkstyle(project(":paper-checkstyle"))
}

tasks {
    test {
        useJUnitPlatform()
    }
}
