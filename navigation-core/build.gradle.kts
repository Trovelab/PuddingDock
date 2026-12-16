plugins {
    alias(libs.plugins.kotlin.jvm)
    `maven-publish`
}

group = "com.github.Trovelab.PuddingDock"
version = "1.0.1"

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
    withSourcesJar()
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

publishing {
    publications {
        create<MavenPublication>("release") {
            from(components["java"])
            groupId = "com.github.Trovelab.PuddingDock"
            artifactId = "navigation-core"
            version = "1.0.1"
            pom {
                name.set("PuddingDock Core")
                description.set(
                    "Shared, platform-independent springs, layout, and geometry " +
                        "for PuddingDock.",
                )
            }
        }
    }
}
