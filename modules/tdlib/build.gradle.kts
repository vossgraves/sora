// TDLight's Java bindings (org.drinkless.tdlib) from ArchiveTune (github.com/4nx3b/ArchiveTune, GPL-3.0) at tdlight-2b51b33,
// the same commit as the libtdjni.so the app downloads on first use. Client.java is vendored; the 5 MB TdApi.java is
// fetched from the pinned release and SHA-256 checked, so it stays out of git (this module needs network on a cold build),
// then compiles once and is served from the build cache.
import java.net.URI
import java.security.MessageDigest

plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

val tdApiDir = layout.buildDirectory.dir("generated/tdapi")

val fetchTdApi by tasks.registering {
    val url = "https://github.com/4nx3B/ArchiveTune/releases/download/tdlight-2b51b33/TdApi.java"
    val sha = "2a03ad449e1edd54a850ee5a52ee9da90715a36137c90c655637ca3c95d7629d"
    val target = tdApiDir.map { it.file("org/drinkless/tdlib/TdApi.java") }
    inputs.property("url", url)
    inputs.property("sha256", sha)
    outputs.file(target)
    doLast {
        val file = target.get().asFile
        fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        if (file.isFile && hash(file.readBytes()) == sha) return@doLast
        val bytes = URI(url).toURL().openStream().use { it.readBytes() }
        val got = hash(bytes)
        check(got == sha) { "TdApi.java from $url has SHA-256 $got, expected $sha" }
        file.parentFile.mkdirs()
        file.writeBytes(bytes)
    }
}

sourceSets.named("main") {
    java.srcDir(tdApiDir)
}

tasks.named<JavaCompile>("compileJava") {
    dependsOn(fetchTdApi)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

dependencies {
    compileOnly("androidx.annotation:annotation:1.9.1")
}
