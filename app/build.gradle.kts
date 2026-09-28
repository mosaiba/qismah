plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.google.services)
}

// Hybrid backend (Spec §2/§6/§7): Supabase URL + anon key.
// Resolution order (first non-blank wins):
//   1. -PsupabaseUrl / -PsupabaseAnonKey (CI / CLI builds)
//   2. supabase.keys.properties at repo root (per-machine, git-ignored,
//      used by Android Studio's Run button which passes no -P flags)
//   3. local.properties (same keys, alternative home)
//   4. SUPABASE_URL / SUPABASE_ANON_KEY env vars
// empty string = Supabase calls are no-ops (Firestore-only dev mode).
// NOTE: manual parsing on purpose — java.util.* doesn't resolve in this
// script's scope, so java.util.Properties can't be used here.
fun loadSimpleProps(relativePath: String): Map<String, String> {
    val f = rootProject.file(relativePath)
    if (!f.exists()) return emptyMap()
    return f.readLines().mapNotNull { line ->
        val t = line.trim()
        if (t.isEmpty() || t.startsWith("#")) return@mapNotNull null
        val i = t.indexOf('=')
        if (i <= 0) return@mapNotNull null
        t.substring(0, i).trim() to t.substring(i + 1)
    }.toMap()
}
val keysFileProps = loadSimpleProps("supabase.keys.properties")
val localPropsMap = loadSimpleProps("local.properties")
fun resolveSupaKey(gradleName: String, fileName: String, envName: String): String =
    (findProperty(gradleName) as String?)?.takeIf { it.isNotBlank() }
        ?: keysFileProps[fileName]?.takeIf { it.isNotBlank() }
        ?: localPropsMap[fileName]?.takeIf { it.isNotBlank() }
        ?: System.getenv(envName)
        ?: ""
val supabaseUrl: String = resolveSupaKey("supabaseUrl", "supabaseUrl", "SUPABASE_URL")
val supabaseAnonKey: String =
    resolveSupaKey("supabaseAnonKey", "supabaseAnonKey", "SUPABASE_ANON_KEY")

android {
    namespace = "com.example.qismah"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.qismah"
        minSdk = 24
        targetSdk = 37
        versionCode = 22
        versionName = "1.5.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Compose BOM + UI
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Navigation + Hilt
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Firebase (BOM manages versions)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.messaging)

    // Image loading (avatars)
    implementation(libs.coil.compose)

    // Phone number normalization (contacts matching)
    implementation(libs.libphonenumber)

    // Google Sign-In
    implementation(libs.play.services.auth)

    // Local debt reminders (WorkManager + Hilt)
    implementation(libs.work.runtime.ktx)
    implementation(libs.hilt.work)
    ksp(libs.hilt.work.compiler)

    // Settings persistence
    implementation(libs.datastore.preferences)

    // Coroutines
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    // QR: توليد (ZXing) + مسح (CameraX + ML Kit)
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.mlkit.barcode.scanning)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}