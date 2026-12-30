plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
    id("com.gradleup.shadow") version "9.6.1"
}

group = "co.edu.cun.mesaayuda"
version = "1.0.0"

java {
    toolchain { languageVersion = JavaLanguageVersion.of(21) }
}

repositories { mavenCentral() }

javafx {
    version = "21.0.13"
    modules = listOf("javafx.controls")
}

dependencies {
    implementation("com.fasterxml.jackson.core:jackson-databind:2.18.2")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.18.2")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "co.edu.cun.mesaayuda.desktop.Lanzador"
}

tasks.test { useJUnitPlatform() }

tasks.shadowJar {
    archiveBaseName = "mesa-ayuda-escritorio"
    archiveClassifier = ""
    archiveVersion = version.toString()
}
