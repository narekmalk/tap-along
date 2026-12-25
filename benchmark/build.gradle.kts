plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "org.tapalong.benchmark"
    compileSdk = 36
    defaultConfig {
        applicationId = "org.tapalong.benchmark"
        minSdk = 31
        targetSdk = 36
        ndk.abiFilters.add("arm64-v8a")
    }
    sourceSets["main"].java.srcDirs("../app/src/smart/java/org/tapalong/model",
        "../app/src/main/java/org/tapalong/planner")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies { implementation("com.google.ai.edge.litertlm:litertlm-android:0.19.1") }
