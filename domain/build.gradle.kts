import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin module: the scanning algorithms and the PDF writer have no Android dependency,
// so they can be unit tested on the plain JVM and reused anywhere.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        // Compile against the Java 17 API so no newer JDK method sneaks into code that runs on Android.
        freeCompilerArgs.add("-Xjdk-release=17")
    }
}

dependencies {
    testImplementation(libs.junit)
}
