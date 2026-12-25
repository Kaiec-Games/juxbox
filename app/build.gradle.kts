plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.kaiec.juxbox"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kaiec.juxbox"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.1.1"
        // -PsideBySide: test build that can be installed next to the Play version
        val sideBySide = project.hasProperty("sideBySide")
        if (sideBySide) applicationIdSuffix = ".test"
        manifestPlaceholders["appLabel"] = if (sideBySide) "JuxBox Test" else "@string/app_name"
    }

    // Upload key credentials live outside the repo in ~/.gradle/gradle.properties:
    //   JUXBOX_UPLOAD_STORE_FILE, JUXBOX_UPLOAD_STORE_PASSWORD,
    //   JUXBOX_UPLOAD_KEY_ALIAS, JUXBOX_UPLOAD_KEY_PASSWORD
    val uploadStoreFile = providers.gradleProperty("JUXBOX_UPLOAD_STORE_FILE").orNull
    val hasUploadKey = uploadStoreFile != null && file(uploadStoreFile).exists()
    signingConfigs {
        if (hasUploadKey) {
            create("release") {
                storeFile = file(uploadStoreFile!!)
                storePassword = providers.gradleProperty("JUXBOX_UPLOAD_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("JUXBOX_UPLOAD_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("JUXBOX_UPLOAD_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the Play upload key if its credentials are configured
            // (~/.gradle/gradle.properties), otherwise with the debug key for sideloading.
            signingConfig = if (hasUploadKey) signingConfigs.getByName("release")
                            else signingConfigs.getByName("debug")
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
    val composeBom = platform("androidx.compose:compose-bom:2025.06.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.compose.ui:ui-tooling-preview")

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
}
