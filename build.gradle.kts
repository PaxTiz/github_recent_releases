plugins {
    kotlin("jvm") version "2.3.0"
    kotlin("plugin.serialization") version "2.3.0"

    application
}

group = "fr.vcernuta"
version = "1.0-SNAPSHOT"

application {
    mainClass = "AppKt"
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))

    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.ktor.client.contentNegotiation)
    implementation(libs.ktor.kotlinx.json)
    implementation(libs.kotlix.datetime)
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(20)
}
