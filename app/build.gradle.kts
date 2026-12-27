import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

android {
    namespace = "com.getmoddevice.glassvaultlauncher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.getmoddevice.glassvaultlauncher"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        resourceConfigurations += listOf("en", "bn")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = true
        }
    }

    signingConfigs {
        val keystorePropsFile = rootProject.file("keystore.properties")
        val keystoreProps = Properties()
        if (keystorePropsFile.exists()) {
            keystorePropsFile.inputStream().use { keystoreProps.load(it) }
        }

        val keystorePath = (
            keystoreProps.getProperty("storeFile")
                ?: System.getenv("KEYSTORE_PATH")
            )?.let { path ->
            val f = file(path)
            if (f.exists()) f else rootProject.file(path)
        }

        if (keystorePath != null && keystorePath.exists()) {
            val resolvedStorePassword = keystoreProps.getProperty("storePassword") ?: System.getenv("STORE_PASSWORD")
            val resolvedKeyAlias = keystoreProps.getProperty("keyAlias") ?: System.getenv("KEY_ALIAS")
            val resolvedKeyPassword = keystoreProps.getProperty("keyPassword") ?: System.getenv("KEY_PASSWORD")
            if (resolvedStorePassword.isNullOrBlank() ||
                resolvedKeyAlias.isNullOrBlank() ||
                resolvedKeyPassword.isNullOrBlank()
            ) {
                throw GradleException(
                    "Release signing credentials missing: storePassword, keyAlias, and keyPassword must be set."
                )
            }
            create("release") {
                storeFile = keystorePath
                storePassword = resolvedStorePassword
                keyAlias = resolvedKeyAlias
                keyPassword = resolvedKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseSigning = signingConfigs.findByName("release")
            if (releaseSigning != null) {
                signingConfig = releaseSigning
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += listOf(
                "META-INF/{AL2.0,LGPL2.1}",
                "META-INF/*.kotlin_module",
                "DebugProbesKt.bin",
                "/kotlin/**"
            )
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

ktlint {
    android.set(true)
    ignoreFailures.set(false)
    val baselineFile = file("$rootDir/config/ktlint/baseline.xml")
    if (baselineFile.exists()) {
        baseline.set(baselineFile)
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
    val baselineFile = file("$rootDir/config/detekt/baseline.xml")
    if (baselineFile.exists()) {
        baseline = baselineFile
    }
}
