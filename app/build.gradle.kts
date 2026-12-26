import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

val keystoreProperties = Properties().apply {
  val propsFile = rootProject.file("keystore.properties")
  if (propsFile.isFile) {
    propsFile.inputStream().use { load(it) }
  }
}

fun signingProp(envKey: String, propKey: String): String? =
  System.getenv(envKey)?.takeIf { it.isNotBlank() }
    ?: keystoreProperties.getProperty(propKey)?.takeIf { it.isNotBlank() }

android {
  namespace = "com.duebook.app"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.duebook.app"
    minSdk = 24
    targetSdk = 37
    versionCode = 3
    versionName = "2.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      val keystorePath = signingProp("KEYSTORE_PATH", "storeFile") ?: "my-upload-key.jks"
      val resolvedKeystore = rootProject.file(keystorePath)
      if (resolvedKeystore.isFile) {
        storeFile = resolvedKeystore
      }
      storePassword = signingProp("STORE_PASSWORD", "storePassword")
      keyAlias = signingProp("KEY_ALIAS", "keyAlias") ?: "upload"
      keyPassword = signingProp("KEY_PASSWORD", "keyPassword")
      enableV1Signing = false
      enableV2Signing = true
    }
  }

  buildTypes {
    release {
      isCrunchPngs = true
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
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
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

gradle.taskGraph.whenReady {
  val isReleasePackage = allTasks.any {
    it.path in setOf(":app:packageRelease", ":app:assembleRelease", ":app:bundleRelease")
  }
  if (isReleasePackage) {
    val rel = android.signingConfigs.getByName("release")
    if (rel.storeFile == null || !rel.storeFile!!.isFile) {
      throw GradleException(
        "Release keystore missing. Put my-upload-key.jks in project root or set storeFile in keystore.properties / KEYSTORE_PATH env var."
      )
    }
    if (rel.storePassword.isNullOrBlank() || rel.keyPassword.isNullOrBlank()) {
      throw GradleException(
        "Release signing passwords missing. Copy keystore.properties.example to keystore.properties, or run .\\build-release.ps1, or set STORE_PASSWORD and KEY_PASSWORD env vars."
      )
    }
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material3)
  implementation(libs.composeunstyled.button)
  implementation(libs.composeunstyled.dialog)
  implementation(libs.composeunstyled.dropdown.menu)
  implementation(libs.composeunstyled.modal.bottom.sheet)
  implementation(libs.composeunstyled.text.field)
  implementation(libs.haze)
  implementation(libs.haze.blur)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.play.services.auth)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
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
}
