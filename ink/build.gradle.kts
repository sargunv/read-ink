import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.library)
  alias(libs.plugins.kotlin.android)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.roborazzi)
}

android {
  namespace = "dev.sargunv.ink"
  resourcePrefix = "ink_"
  compileSdk = 36

  defaultConfig {
    minSdk = 23
    consumerProguardFiles("consumer-rules.pro")
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }

  buildFeatures {
    compose = true
    buildConfig = false
  }

  testOptions { unitTests { isIncludeAndroidResources = true } }
}

kotlin {
  explicitApi()
  compilerOptions { jvmTarget = JvmTarget.JVM_11 }
}

dependencies {
  // The app's Compose BOM, so ink compiles and is tested against the Compose the app ships.
  api(platform(libs.compose.bom.alpha))
  api(libs.compose.foundation)
  api(libs.compose.runtime)
  api(libs.compose.ui)
  implementation(libs.core.ktx)
  implementation(libs.compose.ui.tooling.preview)
  debugImplementation(libs.compose.ui.tooling)

  // The SDK's EAC helpers use fastjson2; ink never calls them, so keep it off the classpath.
  implementation(libs.onyxsdk.device) { exclude(group = "com.alibaba.fastjson2") }
  // Lets the SDK reach the panel's hidden framework methods from a normal (non-system) app.
  implementation(libs.hiddenapibypass)

  testImplementation(platform(libs.compose.bom.alpha))
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  testImplementation(libs.compose.ui.test.junit4)
  testImplementation(libs.androidx.ui.test.manifest)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
}
