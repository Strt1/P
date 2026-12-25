import org.gradle.api.tasks.Exec
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

val rustJniLibs = layout.buildDirectory.dir("generated/rustJniLibs")

tasks.register<Exec>("buildRust") {
    workingDir = rootProject.file("rust-core")
    commandLine(
        "cargo", "ndk", "-t", "arm64-v8a", "-t", "armeabi-v7a",
        "-o", "../app/build/generated/rustJniLibs", "build", "--release",
    )
}
tasks.named("preBuild").configure { dependsOn("buildRust") }

android {
    namespace = "com.example.appkeeper"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.example.appkeeper"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    sourceSets.getByName("main").jniLibs.srcDir(rustJniLibs)
}
