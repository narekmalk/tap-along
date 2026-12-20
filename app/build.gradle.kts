import java.security.MessageDigest

plugins {
    id("com.android.application") version "8.11.1"
    id("org.jetbrains.kotlin.android") version "2.1.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.21"
}

android {
    namespace = "org.tapalong"
    compileSdk = 36
    defaultConfig {
        applicationId = "org.tapalong"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0-dev"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3:1.3.2")
    implementation("com.alphacephei:vosk-android:0.3.75@aar")
    implementation("net.java.dev.jna:jna:5.17.0@aar")
    testImplementation("junit:junit:4.13.2")
}

val speechAssets = layout.buildDirectory.dir("generated/speech")
val prepareSpeech by tasks.registering(Sync::class) {
    val archive = rootProject.file("english.zip")
    from(zipTree(archive))
    into(speechAssets)
    doFirst {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(archive.readBytes()).joinToString("") { "%02x".format(it) }
        check(hash == "30f26242c4eb449f948e42cb302dd7a686cb29a3423a8367f99ff41780942498")
    }
}
android.sourceSets["main"].assets.srcDir(speechAssets)
tasks.named("preBuild") { dependsOn(prepareSpeech) }
