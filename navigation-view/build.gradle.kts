plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    `maven-publish`
}

group = "com.github.Trovelab.PuddingDock"
version = "1.0.2"

android {
    namespace = "com.trovelab.puddingdock.navigation.view"
    compileSdk = 37

    defaultConfig {
        minSdk = 28
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(project(":navigation-core"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.customview)
}

afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = "com.github.Trovelab.PuddingDock"
                artifactId = "navigation-view"
                version = "1.0.2"
                pom {
                    name.set("PuddingDock Navigation View")
                    description.set(
                        "Native Android View implementation of the PuddingDock " +
                            "navigation dock for Kotlin/Java and XML projects.",
                    )
                }
            }
        }
    }
}
