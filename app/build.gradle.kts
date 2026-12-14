import java.time.Duration

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val kiwiDir = rootDir.resolve("third_party/kiwi")
val kiwiAar = kiwiDir.resolve("kiwi-android-v0.26.0.aar")
val withKiwi = providers.gradleProperty("kiwi").isPresent && kiwiAar.exists()
// Only the two Kiwi goldens (never golden/private), as core/pdf does.
val kiwiGoldenAssets = layout.buildDirectory.dir("kiwi-golden-assets").get().asFile
val syncKiwiGolden = tasks.register<Sync>("syncKiwiGoldenAssets") {
    from(rootDir.resolve("golden")) { include("kiwi_irregulars.json", "kiwi_challenge.json") }
    into(kiwiGoldenAssets)
}
if (withKiwi) tasks.matching { (it.name.startsWith("merge") && it.name.endsWith("AndroidTestAssets")) || (it.name.contains("AndroidTest") && it.name.contains("lint", ignoreCase = true)) }
    .configureEach { dependsOn(syncKiwiGolden) }

android {
    namespace = "com.dero.juststudykorean"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.dero.juststudykorean"
        minSdk = 31
        targetSdk = 37
        versionCode = 20
        versionName = "0.20.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Only the OPPO (arm64): the other ABIs of MuPDF and SQLite were 32 MB of the APK.
        ndk { abiFilters += "arm64-v8a" }
    }

    // R-016: the release key lives outside the repo; its path and passwords come from ~/.gradle/gradle.properties.
    // Without them (CI) release stays unsigned, as before.
    val releaseStore = providers.gradleProperty("JUSTSTUDY_RELEASE_STORE_FILE").orNull
    signingConfigs {
        if (releaseStore != null) create("release") {
            storeFile = file(releaseStore)
            storePassword = providers.gradleProperty("JUSTSTUDY_RELEASE_STORE_PASSWORD").get()
            keyAlias = providers.gradleProperty("JUSTSTUDY_RELEASE_KEY_ALIAS").get()
            keyPassword = providers.gradleProperty("JUSTSTUDY_RELEASE_KEY_PASSWORD").get()
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
        // Phase 7: release as it ships, but its own app (its own data, filled from a backup) for the macrobenchmarks;
        // profileable and with ProfileInstallReceiver (src/benchmark/AndroidManifest.xml). Never replaces your app.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.findByName("release")
            applicationIdSuffix = ".benchmark"
            matchingFallbacks += listOf("release")
            proguardFiles("benchmark-rules.pro")
        }
    }
    // 0.21.0 PR C, part 1 (Kiwi PoC): with tools/kiwi/fetch_kiwi.sh run and -Pkiwi, the app packs Kiwi (AAR + base
    // model in assets) and warms it up off the main thread at start; without it the app is as before (a no-op).
    sourceSets.getByName("main").kotlin.srcDir(if (withKiwi) "src/kiwi/java" else "src/nokiwi/java")
    if (withKiwi) {
        sourceSets.getByName("main").assets.srcDir(kiwiDir.resolve("assets"))
        sourceSets.getByName("androidTest").java.srcDir("src/androidTestKiwi/java")
        sourceSets.getByName("androidTest").kotlin.srcDir("src/androidTestKiwi/java")
        sourceSets.getByName("androidTest").assets.srcDir(kiwiGoldenAssets)
        buildTypes.configureEach { proguardFiles("kiwi-rules.pro") }
        androidResources.noCompress += listOf("mdl", "morph", "dict") // the model is read whole at start: no inflating
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true // Robolectric/Roborazzi render with the real resources and fonts
        unitTests.all { it.jvmArgs("--add-opens=java.base/java.io=ALL-UNNAMED", "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED") } // Robolectric's FileDescriptor access on new JDKs
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    if (withKiwi) implementation(files(kiwiAar)) // Kiwi PoC (see android {})
    implementation(project(":core:data"))
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.rive.android) // phase 19B: the splash scenes, only in :app
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3) // a ViewModel per screen, cleared when it leaves the stack
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test) // runTest: waits for events, not for the clock (D10-5)
    // Roborazzi: roborazzi-compose registers its own activity in Robolectric, so no ui-test-manifest (it would add an exported activity).
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.room3.runtime) // behaviour tests: the real repositories on the golden base, in memory
    testImplementation(libs.androidx.sqlite.framework)
    testImplementation(libs.org.json) // TokensTest reads design/tokens.json (android.jar's org.json is a stub)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.room3.runtime) // phase 6, task 7: the 8 uses on a copy of the database
    androidTestImplementation(libs.androidx.sqlite.bundled)
}

roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

// Every unit test is printed when it starts and ends, so a test that hangs has a name in the CI log; and the task
// gives up after 20 minutes (it takes about 6) instead of running until the job's limit.
tasks.withType<Test>().configureEach {
    testLogging { events("started", "passed", "failed", "skipped") }
    timeout.set(Duration.ofMinutes(20))
}
