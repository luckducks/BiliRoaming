plugins {
    id("com.android.application") version "9.1.1"
}

android {
    namespace = "me.iacn.biliroaming"
    compileSdk = 37
    ndkVersion = "29.0.14206865"
    defaultConfig {
        applicationId = "me.iacn.biliroaming.modern"
        minSdk = 26
        targetSdk = 35
        versionCode = providers.environmentVariable("GITHUB_RUN_NUMBER").orNull?.toInt() ?: 1
        versionName = providers.environmentVariable("GITHUB_SHA").orNull?.take(10) ?: "local"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86") }
        externalNativeBuild.cmake {
            arguments += listOf("-DANDROID_STL=c++_static", "-DCMAKE_CXX_STANDARD=23", "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON")
            targets += "biliroaming"
        }
    }
    externalNativeBuild.cmake {
        path = file("../app/src/main/jni/CMakeLists.txt")
        version = "4.1.2"
    }
    buildFeatures { buildConfig = true; prefab = true }
    androidResources { additionalParameters += listOf("--allow-reserved-package-id", "--package-id", "0x23") }
    sourceSets["main"].apply {
        res.srcDir("../app/src/main/res")
        java.srcDir("build/business")
        kotlin.srcDir("build/business")
        assets.srcDir("build/businessAssets")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val protoc by configurations.creating
val schemas by configurations.creating
dependencies {
    testImplementation("junit:junit:4.13.2")
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")
    implementation("org.lsposed.libcxx:libcxx:29.0.14206865")
    implementation("com.google.protobuf:protobuf-kotlin-lite:4.30.2")
    implementation("com.google.protobuf:protobuf-javalite:4.30.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-jdk8:1.10.2")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("com.squareup.okhttp3:okhttp:5.3.2")
    protoc("com.google.protobuf:protoc:4.30.2:linux-x86_64@exe")
    schemas("com.google.protobuf:protobuf-java:4.30.2@jar")
}
val prepareBusiness by tasks.registering {
    val main = file("../app/src/main")
    val out = file("build/business")
    val assets = file("build/businessAssets")
    inputs.dir(main.resolve("java")); inputs.dir(main.resolve("proto")); inputs.dir(main.resolve("assets"))
    outputs.dirs(out, assets)
    doLast {
        project.sync {
            from(main.resolve("java")); into(out)
            exclude("**/XposedInit.kt", "**/MainActivity.kt", "**/utils/KotlinXposedHelper.kt", "**/hook/SSLHook.kt", "**/utils/Utils.kt", "**/BiliBiliPackage.kt", "**/network/BiliRoamingApi.kt", "**/utils/Log.kt", "**/hook/AutoLikeHook.kt", "**/hook/MusicNotificationHook.kt", "**/hook/PegasusHook.kt")
        }
        project.sync { from(main.resolve("assets")); into(assets); exclude("xposed_init") }
        val proto = main.resolve("proto")
        project.copy { from(zipTree(schemas.singleFile)); include("google/protobuf/*.proto"); into(temporaryDir) }
        val exe = protoc.singleFile.copyTo(temporaryDir.resolve("protoc"), overwrite=true)
        exe.setExecutable(true)
        val args = listOf(exe.path, "-I$proto", "-I$temporaryDir", "--java_out=lite:$out", "--kotlin_out=lite:$out") + proto.walk().filter { it.extension=="proto" }.map { it.absolutePath }.toList()
        check(ProcessBuilder(args).inheritIO().start().waitFor()==0)
    }
}
tasks.named("preBuild").configure { dependsOn(prepareBusiness) }
