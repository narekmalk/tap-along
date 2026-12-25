import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val smart = providers.gradleProperty("smart").isPresent
android {
    namespace = "org.tapalong"
    compileSdk = 36
    defaultConfig {
        applicationId = "org.tapalong"
        minSdk = if (smart) 31 else 26
        targetSdk = 36
        versionCode = 4
        versionName = if (smart) "0.4-smart" else "0.4-lite"
        if (smart) ndk.abiFilters.add("arm64-v8a")
    }
    sourceSets["main"].java.srcDir(if (smart) "src/smart/java" else "src/lite/java")
    androidResources.noCompress += "litertlm"
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    if (smart) implementation("com.google.ai.edge.litertlm:litertlm-android:0.19.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3:1.3.2")
    implementation("com.alphacephei:vosk-android:0.3.75@aar")
    implementation("net.java.dev.jna:jna:5.17.0@aar")
    testImplementation("junit:junit:4.13.2")
}

if (smart) {
    val modelDir = layout.buildDirectory.dir("generated/qwen")
    val prepareModel by tasks.registering(Sync::class) {
        val model = rootProject.file("qwen.litertlm")
        inputs.file(model)
        from(model)
        into(modelDir)
        doFirst {
            val digest = MessageDigest.getInstance("SHA-256")
            model.inputStream().buffered().use { input ->
                val buffer = ByteArray(65536)
                while (true) {
                    val size = input.read(buffer)
                    if (size < 0) break
                    digest.update(buffer, 0, size)
                }
            }
            check(digest.digest().joinToString("") { "%02x".format(it) } ==
                "03e7da1eb1108b50dffaa9bb52cc7bcbad2eb0c66ca990267f480c1e545d2856")
        }
    }
    android.sourceSets["main"].assets.srcDir(modelDir)
    tasks.named("preBuild") { dependsOn(prepareModel) }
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
