plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlin.plugin.serialization)
}

application {
    mainClass = "com.apols.ApplicationKt"
}


dependencies {
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)
    implementation(libs.h2)
    implementation(libs.ktor.server.html.builder)
    implementation(libs.kotlinx.html)
    implementation(libs.ktor.server.htmx)
    implementation(libs.ktor.htmx.html)
    implementation(libs.kotlin.css)
    implementation(libs.ktor.server.metrics.micrometer)
    implementation(libs.micrometer.registry.prometheus)
    implementation(libs.ktor.server.call.logging)
    implementation(libs.ktor.server.call.id)
    implementation(libs.ktor.server.webjars)
    implementation("org.slf4j:slf4j-simple:2.0.7")
    implementation("at.favre.lib:bcrypt:0.10.2")
    implementation("io.ktor:ktor-client-core:3.3.0")
    implementation("com.sun.mail:javax.mail:1.6.2")
    implementation("io.ktor:ktor-client-cio:3.3.0")
    implementation("io.ktor:ktor-server-default-headers:3.0.0")
    implementation("io.ktor:ktor-server-compression:3.0.0")
    implementation("io.ktor:ktor-server-caching-headers:3.0.0")
    // PDF Generation
    implementation("com.itextpdf:itext7-core:7.2.5")
    implementation("com.itextpdf:kernel:7.2.5")
    implementation("com.itextpdf:io:7.2.5")
    implementation("com.itextpdf:layout:7.2.5")
    implementation("org.apache.pdfbox:pdfbox:2.0.29")
    implementation("io.ktor:ktor-client-content-negotiation:3.3.0")
    implementation("org.jetbrains.exposed:exposed-java-time:1.0.0-rc-2")
    implementation(libs.ktor.server.host.common)
    implementation(libs.ktor.server.status.pages)
    implementation(libs.ktor.server.sse)
    implementation(libs.ktor.server.sessions)
    implementation(libs.ktor.server.auth)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.apache)
    implementation(libs.ktor.server.partial.content)
    implementation(libs.ktor.server.cors)
    implementation(libs.ktor.server.netty)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.kotlin.test.junit)
}
