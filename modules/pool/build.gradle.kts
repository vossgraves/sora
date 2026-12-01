// ArchivePool: shared Tidal/Qobuz account feed (archivepool.natune.workers.dev). Ported from ArchiveTune (github.com/4nx3b/ArchiveTune, GPL-3.0).
plugins {
    alias(libs.plugins.kotlin.serialization)
    id("kotlin")
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":modules:api"))
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    testImplementation(libs.junit)
}
