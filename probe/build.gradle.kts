plugins {
    kotlin("jvm")
    application
}
layout.buildDirectory.set(file("build/desktop"))
dependencies {
    implementation("com.google.ai.edge.litertlm:litertlm-jvm:0.19.1")
}
kotlin.sourceSets.main {
    kotlin.srcDir("../app/src/smart/java/org/tapalong/model")
    kotlin.srcDir("../app/src/main/java/org/tapalong/planner")
}
application { mainClass.set("ProbeKt") }
