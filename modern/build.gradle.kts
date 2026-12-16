plugins {
    id("com.android.application") version "9.1.1"
}

android {
    namespace = "me.iacn.biliroaming.modern"
    compileSdk = 37
    defaultConfig {
        minSdk = 26
        targetSdk = 35
        versionCode = providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toInt() ?: 1
        versionName = providers.environmentVariable("GITHUB_SHA").orNull?.take(10) ?: "local"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")
}
