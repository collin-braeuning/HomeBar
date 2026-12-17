plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.parcelize)
}

android {
  namespace = "com.homebar"
  compileSdk = 37
  compileSdkMinor = 2

  defaultConfig {
    applicationId = "com.homebar"
    minSdk = 31
    targetSdk = 37
    versionCode = 1
    versionName = "0.1.0"
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  buildFeatures {
    compose = true
  }

  testOptions {
    unitTests {
      // Compose's recomposer logs through android.util.Log, which is a stub in JVM
      // unit tests. Presenter tests are pure JVM, so let the stubs no-op.
      isReturnDefaultValues = true
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    allWarningsAsErrors.set(true)
  }
}

dependencies {
  implementation(platform(libs.compose.bom))

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.compose.material3)
  implementation(libs.compose.ui)
  implementation(libs.compose.ui.tooling.preview)
  debugImplementation(libs.compose.ui.tooling)

  implementation(libs.compose.material.icons.core)
  implementation(libs.circuit.foundation)
  implementation(libs.circuit.runtime)
  implementation(libs.kotlinx.serialization.json)

  testImplementation(platform(libs.compose.bom))
  testImplementation(libs.circuit.test)
  testImplementation(libs.turbine)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.junit)
}
