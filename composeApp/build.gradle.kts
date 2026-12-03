import org.gradle.api.GradleException
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
    apply(plugin = "com.google.firebase.crashlytics")
}

// Đọc tham số phát hành theo thứ tự: Gradle property (-P... / ~/.gradle/gradle.properties) -> biến môi trường.
// Không đọc local.properties để tách biệt thông tin máy cục bộ với khóa ký phát hành.
fun readReleaseParam(name: String): String? =
    (project.findProperty(name) as? String)?.trim()?.takeIf { it.isNotEmpty() }
        ?: System.getenv(name)?.trim()?.takeIf { it.isNotEmpty() }

val resolvedVersionCode: Int = readReleaseParam("VERSION_CODE")?.let { raw ->
    val parsed = raw.toIntOrNull()
    if (parsed == null || parsed < 1) {
        throw GradleException("VERSION_CODE phải là số nguyên dương >= 1, nhận được: '$raw'")
    }
    parsed
} ?: 1

val resolvedVersionName: String = readReleaseParam("VERSION_NAME") ?: "1.0"

val releaseKeystoreFilePath = readReleaseParam("KEYSTORE_FILE")
val releaseKeystorePassword = readReleaseParam("KEYSTORE_PASSWORD")
val releaseKeyAlias = readReleaseParam("KEY_ALIAS")
val releaseKeyPassword = readReleaseParam("KEY_PASSWORD")

val releaseSigningEntries = listOf(
    "KEYSTORE_FILE" to releaseKeystoreFilePath,
    "KEYSTORE_PASSWORD" to releaseKeystorePassword,
    "KEY_ALIAS" to releaseKeyAlias,
    "KEY_PASSWORD" to releaseKeyPassword,
)
val hasAnyReleaseSigning = releaseSigningEntries.any { it.second != null }
val resolvedReleaseKeystoreFile = if (hasAnyReleaseSigning) {
    val missing = releaseSigningEntries.filter { it.second == null }.map { it.first }
    if (missing.isNotEmpty()) {
        throw GradleException(
            "Thiếu biến ký bản release: ${missing.joinToString(", ")}. " +
                "Cần cung cấp đủ KEYSTORE_FILE, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD hoặc bỏ trống toàn bộ để build chưa ký.",
        )
    }
    val keystoreFile = file(releaseKeystoreFilePath!!)
    if (!keystoreFile.exists()) {
        throw GradleException("Không tìm thấy file keystore tại: ${keystoreFile.absolutePath}")
    }
    keystoreFile
} else {
    null
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.ai)
    implementation(libs.firebase.config)
    implementation(libs.firebase.perf)
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.datetime)
    implementation(libs.androidx.lifecycle.viewmodelCompose)
    implementation(libs.androidx.lifecycle.runtimeCompose)
    testImplementation(libs.kotlin.testJunit)
    testImplementation(libs.kotlinx.coroutines.test)

    implementation(libs.androidx.activity.compose)
    // Android 12+ SplashScreen API chuẩn Google Play (PS-03); thư viện nhẹ, không kéo thêm quyền.
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "com.loitu.yourrefri"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    sourceSets.getByName("test").resources.srcDir("src/main/assets")

    defaultConfig {
        applicationId = "com.loitu.yourrefri"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName
    }

    if (resolvedReleaseKeystoreFile != null) {
        signingConfigs {
            create("release") {
                storeFile = resolvedReleaseKeystoreFile
                storePassword = releaseKeystorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            // -PdebugAppIdSuffix=.nhanh: mỗi nhánh có database riêng, không ghi đè nhau trên cùng máy.
            applicationIdSuffix = (project.findProperty("debugAppIdSuffix") as? String) ?: ""
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (resolvedReleaseKeystoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
