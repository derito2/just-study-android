import java.security.MessageDigest
import java.time.Duration

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// D021-15: Kiwi (Apache-2.0) is part of the app: its AAR, base model and licenses come from tools/kiwi/fetch_kiwi.sh
// (third_party/kiwi/, git-ignored; CI runs it first).
val kiwiDir = rootDir.resolve("third_party/kiwi")
val kiwiAar = kiwiDir.resolve("kiwi-android-v0.26.0.aar")
// Only the Kiwi goldens and korean.json (never golden/private), as core/pdf does.
val kiwiGoldenAssets = layout.buildDirectory.dir("kiwi-golden-assets").get().asFile
val syncKiwiGolden = tasks.register<Sync>("syncKiwiGoldenAssets") {
    from(rootDir.resolve("golden")) { include("kiwi_*.json", "korean.json") }
    into(kiwiGoldenAssets)
}
tasks.matching { (it.name.startsWith("merge") && it.name.endsWith("AndroidTestAssets")) || (it.name.contains("AndroidTest") && it.name.contains("lint", ignoreCase = true)) }
    .configureEach { dependsOn(syncKiwiGolden) }
val checkKiwi = tasks.register("checkKiwi") {
    val aar = kiwiAar
    doLast { if (!aar.exists()) throw GradleException("Kiwi is missing: run tools/kiwi/fetch_kiwi.sh") }
}
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(checkKiwi) }

// D021-4/D021-5: EmbeddingGemma 2 (LiteRT-LM) goes into the APK only if the owner put it in models/ (git-ignored;
// tools/models/fetch.sh). Its sha256 and size are in git (tools/models/models.sha256); without the file the app builds
// the same, with the search by meaning off.
abstract class MeaningModelTask : DefaultTask() {
    @get:InputFiles abstract val models: ConfigurableFileCollection
    @get:Input abstract val expected: ListProperty<String> // "name sha256 size"
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val dir = outputDir.get().asFile.resolve("models")
        dir.deleteRecursively()
        dir.mkdirs()
        for (line in expected.get()) {
            val (name, sha, size) = line.trim().split(Regex("\\s+"))
            val file = models.files.firstOrNull { it.name == name } ?: continue
            if (file.length() != size.toLong()) throw GradleException("models/$name: ${file.length()} bytes, expected $size (tools/models/fetch.sh)")
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input -> val buf = ByteArray(1 shl 20); while (true) { val n = input.read(buf); if (n < 0) break; digest.update(buf, 0, n) } }
            val got = digest.digest().joinToString("") { "%02x".format(it) }
            if (got != sha) throw GradleException("models/$name: sha256 $got, expected $sha (tools/models/fetch.sh)")
            file.copyTo(dir.resolve(name), overwrite = true)
        }
    }
}
val meaningLines = rootDir.resolve("tools/models/models.sha256").readLines().filter { it.isNotBlank() }
val meaningModel = tasks.register<MeaningModelTask>("meaningModel") {
    expected.set(meaningLines)
    models.from(meaningLines.map { rootDir.resolve("models/${it.trim().split(Regex("\\s+"))[0]}") }.filter { it.exists() })
}
androidComponents.onVariants { variant -> variant.sources.assets?.addGeneratedSourceDirectory(meaningModel, MeaningModelTask::outputDir) }

// The local QA app (tools/qa/build_qa.sh): only with -Pjuststudy.qa; its own app id and data, debug-signed, never shipped.
val qaBuild = providers.gradleProperty("juststudy.qa").isPresent

android {
    namespace = "com.dero.juststudykorean"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.dero.juststudykorean"
        minSdk = 31
        targetSdk = 37
        versionCode = 23
        versionName = "0.21.2"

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
        if (qaBuild) create("qa") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".qa"
            isDebuggable = true
            optimization { enable = false }
            matchingFallbacks += listOf("release")
        }
    }
    if (qaBuild) testBuildType = "qa"
    // D021-15: Kiwi's model and licenses; the model is read whole when Kiwi loads, so it is stored, not deflated.
    sourceSets.getByName("main").assets.srcDir(kiwiDir.resolve("assets"))
    sourceSets.getByName("androidTest").assets.srcDir(kiwiGoldenAssets)
    buildTypes.configureEach { proguardFiles("kiwi-rules.pro") }
    androidResources.noCompress += listOf("mdl", "morph", "dict", "litertlm")
    buildFeatures {
        compose = true
        aidl = true // D021-17: INlp, the :nlp process
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true // Robolectric/Roborazzi render with the real resources and fonts
        unitTests.all { it.maxHeapSize = "1g" } // the screenshots peak at ~500 MB, right at Gradle's default of 512
        unitTests.all { it.jvmArgs("--add-opens=java.base/java.io=ALL-UNNAMED", "--add-exports=java.base/jdk.internal.access=ALL-UNNAMED") } // Robolectric's FileDescriptor access on new JDKs
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(files(kiwiAar)) // D021-15: Kiwi v0.26.0 (tools/kiwi/fetch_kiwi.sh)
    implementation(project(":core:data"))
    implementation(libs.litertlm.android) // D021-4 (reverts D18-3): only for the search by meaning; Nano stays for text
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
    if (qaBuild) androidTestImplementation(libs.androidx.uiautomator) // the QA app's UI driver (tools/qa)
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
