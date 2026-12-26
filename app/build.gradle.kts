import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
}

val signingPropertiesFile = rootProject.file("key.properties")
val signingProperties = Properties().apply {
    if (signingPropertiesFile.isFile) {
        signingPropertiesFile.inputStream().use { load(it) }
    }
}

fun signingValue(key: String, envVar: String): String? =
    System.getenv(envVar)
        ?: signingProperties.getProperty(key)?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingValue("storeFile", "ANDROID_KEYSTORE_PATH")?.let { path ->
    val file = rootProject.file(path)
    if (file.isAbsolute) file else signingPropertiesFile.parentFile.resolve(path)
} ?: signingPropertiesFile.parentFile.resolve("release-keystore.jks")

val hasReleaseSigning = releaseStoreFile.isFile &&
    signingValue("storePassword", "ANDROID_STORE_PASSWORD") != null &&
    signingValue("keyAlias", "ANDROID_KEY_ALIAS") != null &&
    signingValue("keyPassword", "ANDROID_KEY_PASSWORD") != null

android {
    namespace = "com.androidide"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.androidide"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = signingValue("storePassword", "ANDROID_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "ANDROID_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "ANDROID_KEY_PASSWORD")
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        // Release-only vital lint resolves an extra detached dependency graph from Maven Central,
        // which intermittently fails with HTTP 429 on CI; CI does not run lint checks.
        checkReleaseBuilds = false
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    // Kotlin stdlib (matching the reference IDE's Kotlin 1.9.24 baseline).
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.9.24")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.fragment:fragment-ktx:1.8.4")
    implementation("com.google.guava:guava:32.1.3-android")
    implementation("com.google.auto.service:auto-service-annotations:1.1.1")
    kapt("com.google.auto.service:auto-service:1.1.1")

    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.core:core:1.13.1")
    implementation("androidx.fragment:fragment:1.8.4")
    implementation("androidx.drawerlayout:drawerlayout:1.2.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
    implementation("androidx.preference:preference:1.2.1")
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.transition:transition:1.5.0")
    implementation("com.google.android.material:material:1.12.0")

    // Reference AndroidIDE project file tree stack (AndroidTreeView + EventBus + utilcodex).
    implementation("com.blankj:utilcodex:1.31.1")
    implementation("org.greenrobot:eventbus:3.3.1")
    implementation("org.slf4j:slf4j-api:2.0.13")

    // Determinate, animated download progress indicator (onboarding + SDK manager).
    implementation("com.github.skydoves:progressview:1.1.3")

    // The same Sora editor engine used by the reference IDE, from Maven Central.
    implementation("io.github.Rosemoe.sora-editor:editor:0.23.4")
    // Used by the ported JavaPoet sources; declaring it explicitly avoids relying on a transitive version.
    implementation("org.jetbrains:annotations:24.1.0")

    // Lightweight JSON + Git support for project configuration and cloning.
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("org.eclipse.lsp4j:org.eclipse.lsp4j.jsonrpc:0.22.0")
    implementation("org.eclipse.jgit:org.eclipse.jgit:6.8.0.202311291450-r")

    testImplementation("junit:junit:4.13.2")
}
