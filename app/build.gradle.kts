import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing: secrets never touch the repository.
// They are read from environment variables (<APP>_STORE_FILE, ...) and, if
// missing, from the keystore.properties file at the project root (already in
// .gitignore). Rename the prefix together with the app. If any value is
// missing, the release is built unsigned, so the project never breaks.
val signingEnvPrefix = "CALCULADORA"

val signingProperties = Properties()
val signingPropertiesFile = rootProject.file("keystore.properties")
if (signingPropertiesFile.exists()) {
    signingPropertiesFile.inputStream().use { signingProperties.load(it) }
}

fun signingValue(envName: String, property: String): String? =
    System.getenv("${signingEnvPrefix}_$envName")?.takeIf { it.isNotBlank() }
        ?: signingProperties.getProperty(property)?.takeIf { it.isNotBlank() }

android {
    // Rename namespace and applicationId with the new app:
    // com.ziracode.<app> (also the package folder and the "package" line).
    namespace = "com.ziracode.calculator"
    compileSdk = 36

    // Signing data; if any value is missing, the release is built unsigned.
    val releaseStoreFile = signingValue("STORE_FILE", "storeFile")?.let { rootProject.file(it) }
    val releaseStorePassword = signingValue("STORE_PASSWORD", "storePassword")
    val releaseKeyAlias = signingValue("KEY_ALIAS", "keyAlias")
    val releaseKeyPassword = signingValue("KEY_PASSWORD", "keyPassword")

    if (releaseStoreFile != null && releaseStorePassword != null &&
        releaseKeyAlias != null && releaseKeyPassword != null
    ) {
        signingConfigs {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "com.ziracode.calculator"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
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
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.14.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")

    // Add here ONLY what the app really needs, and check the merged manifest
    // afterwards: a dependency may inject network permissions that must be
    // removed with tools:node="remove" (see RECETAS section 4).

    // JVM unit tests
    testImplementation("junit:junit:4.13.2")
}
