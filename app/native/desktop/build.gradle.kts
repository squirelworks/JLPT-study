import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(project(":shared"))
}

compose.desktop {
    application {
        mainClass = "com.squirelworks.jlpt.desktop.MainKt"
        nativeDistributions {
            // Configures packageDistributionForCurrentOS (and the per-OS package tasks).
            // Those tasks are not part of a normal build and are not run here.
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "JLPTStudy"
            packageVersion = "1.0.0"
            description = "JLPT Study"
            vendor = "SquirrelWorks"
        }
    }
}
