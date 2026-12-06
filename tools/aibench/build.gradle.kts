plugins {
    alias(libs.plugins.android.application)
}

// Phase 18 (docs/FASE_18_PLAN.md, D18-3): a separate app that runs Gemma 4 (LiteRT-LM) on the three uses Nano does
// badly, with the app's own prompts and validators (:core:korean). No INTERNET; :app never depends on this module.
android {
    namespace = "com.dero.aibench"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        applicationId = "com.dero.aibench"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(project(":core:korean")) // the prompts and validators, as the app has them (D18-5)
    implementation(project(":core:ai")) // the reference: the app's own MlKitNano, called as NanoGate calls it
    implementation(libs.litertlm.android)
    testImplementation(libs.junit)
}
