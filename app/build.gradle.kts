import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
    alias(libs.plugins.secrets)
    alias(libs.plugins.google.services)
}

val keystoreProps = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) {
        FileInputStream(file).use { load(it) }
    }
}

fun propOrEnv(propKey: String, vararg envKeys: String): String? {
    val fromFile = keystoreProps.getProperty(propKey)?.takeIf { it.isNotBlank() }
    if (fromFile != null) return fromFile
    for (envKey in envKeys) {
        val fromEnv = System.getenv(envKey)?.takeIf { it.isNotBlank() }
        if (fromEnv != null) return fromEnv
    }
    return null
}

val r8FastMode: Boolean = providers.gradleProperty("r8FastMode")
    .map { it.equals("true", ignoreCase = true) }
    .orElse(false)
    .get()

val skipR8: Boolean = providers.gradleProperty("skipR8")
    .map { it.equals("true", ignoreCase = true) }
    .orElse(false)
    .get()

val releaseKeystorePath = propOrEnv("storeFile", "NESCAFFEE_KEYSTORE_PATH", "KEYSTORE_PATH")
    ?: "${rootDir}/my-upload-key.jks"
val releaseStorePassword = propOrEnv("storePassword", "NESCAFFEE_STORE_PASSWORD", "STORE_PASSWORD")
val releaseKeyAlias = propOrEnv("keyAlias", "NESCAFFEE_KEY_ALIAS", "KEY_ALIAS") ?: "upload"
val releaseKeyPassword = propOrEnv("keyPassword", "NESCAFFEE_KEY_PASSWORD", "KEY_PASSWORD")
val hasReleaseSigning = file(releaseKeystorePath).exists() &&
    !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "com.aistudio.nescoffee.kasirpos"
    compileSdk { version = release(37) { minorApiLevel = 0 } }

    defaultConfig {
        applicationId = "com.aistudio.nescoffee.kasirpos"
        minSdk = 24
        targetSdk = 37
        versionCode = 9
        versionName = "2.0.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = file(releaseKeystorePath)
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
        }
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isCrunchPngs = false
            isMinifyEnabled = !skipR8
            isShrinkResources = !skipR8
            val rules = mutableListOf(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                file("proguard-rules.pro")
            )
            if (r8FastMode && !skipR8) {
                rules.add(file("proguard-r8-fast.pro"))
            }
            proguardFiles(*rules.toTypedArray())
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                logger.warn(
                    "Nescaffee Kasir: Kredensial keystore produksi tidak ditemukan. " +
                        "Release APK menggunakan fallback debugConfig (debug.keystore)."
                )
                signingConfig = signingConfigs.getByName("debugConfig")
            }
        }
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(layout.projectDirectory.file("compose_compiler_config.conf"))
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

secrets {
    propertiesFileName = ".env"
    defaultPropertiesFileName = ".env.example"
    ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices {
    missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN
}

tasks.register("exportSignedReleaseApk") {
    group = "distribution"
    description = "Salin release APK ke app-release ${android.defaultConfig.versionName}.apk"
    dependsOn("assembleRelease")
    val version = android.defaultConfig.versionName
    val apkSrc = layout.buildDirectory.file("outputs/apk/release/app-release.apk")
    val apkDst = layout.buildDirectory.file("outputs/apk/release/app-release $version.apk")
    doLast {
        val src = apkSrc.get().asFile
        if (!src.exists()) error("Release APK tidak ditemukan di ${src.absolutePath}")
        src.copyTo(apkDst.get().asFile, overwrite = true)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.moshi.kotlin)
    implementation(libs.zxing.core)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services)
    implementation(libs.googleid)

    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.core)
    testImplementation(libs.androidx.junit)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.runner)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    "ksp"(libs.androidx.room.compiler)
    "ksp"(libs.moshi.kotlin.codegen)
}
