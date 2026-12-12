plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// Media endpoints. Set them in gradle.properties or ~/.gradle/gradle.properties:
//   camiguin.mediaWorkerUrl=https://camiguin-media.<account>.workers.dev
//   camiguin.cloudinaryCloud=vomz7adk
val mediaWorkerUrl: String =
    providers.gradleProperty("camiguin.mediaWorkerUrl").getOrElse("")
val cloudinaryCloud: String =
    providers.gradleProperty("camiguin.cloudinaryCloud").getOrElse("vomz7adk")

android {
    namespace = "com.camiguinmarket"
    compileSdk = 35

    defaultConfig {
        // Must match the package name in app/google-services.json.
        applicationId = "com.camiguinmarket.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 6
        versionName = "3.3"

        buildConfigField("String", "MEDIA_WORKER_URL", "\"$mediaWorkerUrl\"")
        buildConfigField("String", "CLOUDINARY_CLOUD_NAME", "\"$cloudinaryCloud\"")
        buildConfigField("int", "MAX_PHOTOS_PER_LISTING", "5")
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("keystore/camiguin-release.jks")
            storePassword = "camiguinmarket"
            keyAlias = "camiguin"
            keyPassword = "camiguinmarket"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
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
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.coil.compose)

    debugImplementation(libs.androidx.compose.ui.tooling)
}
