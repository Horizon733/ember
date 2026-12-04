import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

// Release signing keys live outside git, in keystore.properties next to settings.gradle.kts:
//   storeFile=/path/to/ember-upload.jks
//   storePassword=…
//   keyAlias=upload
//   keyPassword=…
// Without that file the release build is simply unsigned (fine for local testing).
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    // Kotlin packages stay com.example.ember; only the published ID (applicationId) changes.
    namespace = "com.example.ember"
    compileSdk = 36

    defaultConfig {
        applicationId = "in.dishant.ember"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        externalNativeBuild {
            cmake {
                cppFlags("-O3", "-fexceptions", "-frtti")
                // Static C++ runtime: no libc++_shared.so to ship, and nothing to page-align but our own .so.
                arguments("-DANDROID_STL=c++_static")
            }
        }
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    // Two flavors of the same app:
    //  - demo:       workshop build. Sample entries on first launch, CPU/GPU overlay setting, "Ember Demo" name.
    //                Installs next to the real app (applicationId ends in .demo).
    //  - production: what goes to the Play Store. Starts empty, no developer tools.
    // (A flavor can't be called "release" — that name belongs to the release build type.)
    flavorDimensions += "mode"
    productFlavors {
        create("demo") {
            dimension = "mode"
            applicationIdSuffix = ".demo"
            versionNameSuffix = "-demo"
            buildConfigField("boolean", "DEMO", "true")
        }
        create("production") {
            dimension = "mode"
            buildConfigField("boolean", "DEMO", "false")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    ndkVersion = "26.1.10909125"

    signingConfigs {
        if (keystoreProperties.isNotEmpty()) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
            // Uploads native symbols with the bundle so Play Console can show readable native crashes.
            ndk { debugSymbolLevel = "SYMBOL_TABLE" }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlin {
        jvmToolchain(11)
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    // Models dropped into src/main/assets/models/ ship inside the APK, stored uncompressed (they're already packed).
    androidResources {
        noCompress += "litertlm"
    }
    // Room migration tests read the exported schemas.
    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }
}

// Room writes a JSON copy of every schema version here (commit them — migration tests use them).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// LiteRT-LM is compiled with Kotlin 2.4. Give Hilt's annotation processor a metadata
// reader new enough to understand it (Hilt 2.58 bundles one that stops at 2.3).
configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin" && requested.name == "kotlin-metadata-jvm") {
            useVersion("2.4.21")
        }
    }
}

// The Whisper model isn't in git (57 MB). Stop the build with a clear message when it's missing,
// instead of an app that crashes the first time it transcribes.
val checkWhisperModel by tasks.registering {
    val model = layout.projectDirectory.file("src/main/assets/models/whisper-base.bin").asFile
    doLast {
        if (!model.exists()) {
            throw GradleException(
                "Whisper model missing. Download it once with:\n" +
                    "  bash scripts/download-whisper-model.sh\n" +
                    "  (Windows: powershell -ExecutionPolicy Bypass -File scripts\\download-whisper-model.ps1)"
            )
        }
    }
}
tasks.named("preBuild") { dependsOn(checkWhisperModel) }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.google.fonts)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)

    // App lock: fingerprint / face / screen-lock prompt (needs a FragmentActivity)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment.ktx)

    // On-device LLM runtime for Gemma 4 (Apache 2.0, runs fully offline)
    implementation(libs.litertlm.android)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // WorkManager
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")   // real org.json for JVM tests (Android's is a stub)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
