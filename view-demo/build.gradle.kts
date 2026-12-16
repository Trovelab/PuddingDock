plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.trovelab.puddingdock.viewdemo"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.trovelab.puddingdock.viewdemo"
        minSdk = 28
        targetSdk = 37
        versionCode = 2
        versionName = "1.0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(project(":navigation-view"))
    implementation(libs.androidx.core.ktx)
}
