plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("com.mohannedabuhassira.linkpreview.benchmark.BenchmarkKt")
}

dependencies {
    implementation(project(":link-preview"))
    implementation(libs.unfurl)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
}

tasks.named<JavaExec>("run") {
    workingDir = projectDir
}
