// APP module build.gradle.kts (yeri: app/build.gradle.kts). Kökdəki build.gradle.kts ilə qarışdırmayın.
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.gms.google-services")
}

// Release imzası: keystore.properties (lokal) və ya mühit dəyişənləri (CI). Yoxdursa release imzasız qalır, debug işləyir.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun secret(name: String): String? = (keystoreProps.getProperty(name) ?: System.getenv(name))?.takeIf { it.isNotBlank() }

android {
    namespace = "az.cografiya.ai"
    compileSdk = 36

    defaultConfig {
        applicationId = "az.cografiya.ai"
        minSdk = 26
        targetSdk = 36 // Google Play: yeni tətbiq və yeniləmələr üçün API 36 tələb olunur
        val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionCode = buildNumber
        versionName = "1.0.$buildNumber"

        // AI endpoint: -PAI_ENDPOINT=... və ya AI_ENDPOINT mühit dəyişəni ilə dəyişdirilə bilər (gizli açar APK-da YOXDUR, yalnız ünvan).
        val endpoint = (project.findProperty("AI_ENDPOINT") as String?)?.takeIf { it.isNotBlank() }
            ?: System.getenv("AI_ENDPOINT")?.takeIf { it.isNotBlank() }
            ?: "https://rhdfijmephdocxksfsix.supabase.co/functions/v1/cografiya-ai"
        buildConfigField("String", "AI_ENDPOINT", "\"$endpoint\"")

        // AI çat: yaş məhdudiyyəti məsələsi həll olunana qədər söndürülüb. Yandırmaq üçün "true" yazın.
        buildConfigField("boolean", "AI_CHAT_ENABLED", "false")
    }

    signingConfigs {
        // Sabit debug açarı: GitHub Actions hər build-də yeni açar yaratmasın deyə (əks halda üzərinə quraşdırma «ziddiyət» xətası verir).
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val path = secret("KEYSTORE_PATH")
            if (path != null) {
                storeFile = rootProject.file(path)
                storePassword = secret("KEYSTORE_PASSWORD")
                keyAlias = secret("KEY_ALIAS")
                keyPassword = secret("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // GitHub-dan birbaşa yüklənən APK üçün öz-özünə yeniləmə xəbərdarlığı (yalnız debug/APK paylanması).
            buildConfigField("boolean", "SELF_UPDATE", "true")
        }
        release {
            // Google Play versiyası: yeniləmələri yalnız Play verir, GitHub-dan APK yükləməyə yönləndirmək qadağandır.
            buildConfigField("boolean", "SELF_UPDATE", "false")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (secret("KEYSTORE_PATH") != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    testOptions { unitTests.isReturnDefaultValues = true }
        lint {
        // Yanlış həyəcan: tətbiq FragmentActivity yox, ComponentActivity işlədir
        disable += "InvalidFragmentVersionForActivityResult"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.fragment:fragment-ktx:1.8.5") // lint: köhnə Fragment versiyası xətasını aradan qaldırır
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.navigation:navigation-compose:2.8.2")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.work:work-runtime-ktx:2.9.1") // gündəlik fakt və yeniləmə bildirişləri (arxa planda)
    implementation("androidx.webkit:webkit:1.11.0") // WebViewAssetLoader: assets/maps oflayn səhifələri https://appassets.androidplatform.net altında açır

    // Anonim istifadə statistikası (Firebase Analytics / GA4)
    implementation(platform("com.google.firebase:firebase-bom:33.7.0"))
    implementation("com.google.firebase:firebase-analytics")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
}
