plugins {
    alias(libs.plugins.kotlin.jvm)
//    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlin.plugin.serialization)
    application
}

group = "com.kontenery"
version = "0.0.1"

application {
    mainClass.set("io.ktor.server.netty.EngineMain")
}

kotlin {
    jvmToolchain(21)
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.thymeleaf)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.server.netty)
    implementation(libs.logback.classic)
    implementation(libs.ktor.server.config.yaml)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlin.test.junit)
    testImplementation("io.mockk:mockk:1.14.7")
    implementation(libs.openpdf)
    implementation(libs.flying.saucer.pdf.openpdf)
    implementation(libs.java.mail)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(files("libs/library-1.0.0.jar"))
    implementation(libs.kotlinx.datetime)
    implementation(libs.google.api.services.gmail)
    implementation(libs.google.oauth.client)
    implementation(libs.google.api.client)
    implementation(libs.google.http.client.jackson2)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.client.logging)
}

private fun String.trimEnvQuotes(): String {
    val trimmed = trim()
    if (trimmed.length >= 2) {
        val quote = trimmed.first()
        if ((quote == '"' || quote == '\'') && trimmed.last() == quote) {
            return trimmed.substring(1, trimmed.length - 1)
        }
    }
    return trimmed
}

tasks.named<JavaExec>("run") {
    val envFilePath = System.getenv("ENV_FILE")
    val envFile = when {
        envFilePath != null -> file(envFilePath).takeIf { it.exists() }
        else -> file(".env").takeIf { it.exists() }
    }

    if (envFile != null) {
        envFile.readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .mapNotNull { line ->
                val parts = line.split("=", limit = 2)
                if (parts.size == 2) parts[0].trim() to parts[1].trim()
                else null
            }
            .forEach { (key, value) ->
                environment(key, value.trimEnvQuotes())
            }
        println("Loaded env from: ${envFile.absolutePath}")
    }
}
