import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Release signing is read from a local file or environment variables.
// Credentials are never stored in the repository.
private val releaseSigningFile = File(
    System.getenv("ZENI_SIGNING_PROPERTIES")
        ?: "${System.getProperty("user.home")}/.gradle/zeni-release.properties",
)
private val releaseSigningProperties = Properties().apply {
    if (releaseSigningFile.isFile) {
        releaseSigningFile.inputStream().use { load(it) }
    }
}
private fun signingValue(propertyName: String, environmentName: String): String? =
    releaseSigningProperties.getProperty(propertyName) ?: System.getenv(environmentName)

private val signingKeys = listOf(
    "zeni.release.storeFile" to "ZENI_RELEASE_STORE_FILE",
    "zeni.release.storePassword" to "ZENI_RELEASE_STORE_PASSWORD",
    "zeni.release.keyAlias" to "ZENI_RELEASE_KEY_ALIAS",
    "zeni.release.keyPassword" to "ZENI_RELEASE_KEY_PASSWORD",
)
private val hasReleaseSigning = signingKeys.all { (property, environment) ->
    signingValue(property, environment)?.isNotBlank() == true
}

android {
    namespace = "com.zeni.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.zeni.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.0-rc1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = File(signingValue("zeni.release.storeFile", "ZENI_RELEASE_STORE_FILE")!!)
                storePassword = signingValue("zeni.release.storePassword", "ZENI_RELEASE_STORE_PASSWORD")!!
                keyAlias = signingValue("zeni.release.keyAlias", "ZENI_RELEASE_KEY_ALIAS")!!
                keyPassword = signingValue("zeni.release.keyPassword", "ZENI_RELEASE_KEY_PASSWORD")!!
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = false
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    ksp(libs.androidx.room.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(libs.kotlin.test)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
