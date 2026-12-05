import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// The study files stay in the repository data/ folder. This task copies them
// into the build directory (gitignored) so the app can read CSV and JSON as
// classpath resources. Nothing under data/ is duplicated into git.
val studyDataRoot = rootProject.projectDir.resolve("../../data")
val generatedStudyData = file("build/generated/jlpt-data")

val copyStudyData = tasks.register<Copy>("copyStudyData") {
    group = "jlpt"
    description = "Copy repository data/ into build/generated for the app classpath. Not committed."
    from(studyDataRoot) {
        include("manifest.json")
        include("references.json")
        include("errata/**")
        include("N5/**")
        include("N4/**")
        include("N3/**")
        include("N2/**")
        include("N1/**")
        exclude("historical/**")
    }
    into(generatedStudyData)
    doFirst {
        check(studyDataRoot.resolve("manifest.json").isFile) {
            "Study data not found at ${studyDataRoot.absolutePath}. " +
                "The Gradle project is app/native and reads ../../data (the repository data/ folder)."
        }
    }
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

kotlin.sourceSets.getByName("jvmMain").resources.srcDir(generatedStudyData)

compose.resources {
    publicResClass = true
    packageOfResClass = "com.squirelworks.jlpt.generated.resources"
}

android {
    namespace = "com.squirelworks.jlpt.shared"
    compileSdk = 37
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    sourceSets.getByName("main").resources.srcDir(generatedStudyData)
}

tasks.named("jvmProcessResources").configure { dependsOn(copyStudyData) }
tasks.named("preBuild").configure { dependsOn(copyStudyData) }
