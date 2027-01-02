import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.kotlin.parcelize)
  alias(libs.plugins.ksp)
}

// The config file stays out of the repository, and the Google services plugin fails
// without it, so both plugins are applied only when it is there.
val firebaseConfig = file("google-services.json")
val hasFirebaseConfig = firebaseConfig.exists()

// -PreportingTest adds "Test crash" and "Test error" to Settings. No committed file sets it (SCI-064).
val reportingTest = providers.gradleProperty("reportingTest").isPresent
if (hasFirebaseConfig) {
  apply(plugin = libs.plugins.google.services.get().pluginId)
  apply(plugin = libs.plugins.firebase.crashlytics.get().pluginId)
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
    buildConfigField("boolean", "REPORTING_TEST", "$reportingTest")
  }

  buildTypes {
    release {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Signed with the debug key so that it installs. Release signing is not set up yet.
      if (reportingTest) signingConfig = signingConfigs.getByName("debug")
      // SCI-063: Crashlytics needs each release's mapping file. CI only checks that the app builds.
      if (hasFirebaseConfig) {
        configure<CrashlyticsExtension> {
          mappingFileUploadEnabled = !providers.environmentVariable("CI").isPresent
        }
      }
    }
  }

  buildFeatures {
    compose = true
    // Debug-only launch extra (see MainActivity) gates on BuildConfig.DEBUG.
    buildConfig = true
  }

  testOptions {
    unitTests {
      // Compose's recomposer logs through android.util.Log, which is a stub in JVM
      // unit tests. Presenter tests are pure JVM, so let the stubs no-op. Robolectric
      // tests are unaffected: its sandbox supplies real implementations in place of the
      // stub jar, so this only governs the plain presenter suites.
      isReturnDefaultValues = true
      // Robolectric needs real resources to inflate anything, including the strings the
      // semantics assertions read back.
      isIncludeAndroidResources = true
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

// The reporting test build sends real crashes and reports, so it can't be made without the file (SCI-064).
if (reportingTest && !hasFirebaseConfig) {
  throw GradleException("android/app/google-services.json is missing, and the reporting test build needs it.")
}

// A release made without the file sends no reports, which should not happen by accident.
if (!hasFirebaseConfig) {
  val warnWithoutFirebase =
    tasks.register("warnReleaseWithoutFirebase") {
      val name = "android/app/google-services.json"
      doLast { logger.warn("WARNING: $name is missing, so this release build sends no crash or error reports.") }
    }
  tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(warnWithoutFirebase) }
}

// SCI-026 (why: 005 research R8): screenshot renders are their own command (`make android-screenshots`,
// -Pscreenshots), not part of the ordinary unit-test run, and should not slow it down.
tasks.withType<Test>().configureEach {
  if (project.hasProperty("screenshots")) {
    systemProperty(
      "homebar.screenshotDir",
      System.getenv("HOMEBAR_SCREENSHOT_DIR")
        ?: File(rootDir.parentFile, ".build/screenshots/android").absolutePath,
    )
    // Roborazzi only writes a file when told to record (its Gradle plugin, not applied here,
    // is what normally sets this); a unit test reads system properties, not Gradle properties.
    systemProperty("roborazzi.test.record", "true")
  } else {
    exclude("com/homebar/screenshots/**")
  }
}

dependencies {
  implementation(platform(libs.compose.bom))

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.compose.material3)
  implementation(libs.compose.material3.adaptive.navigation.suite)
  implementation(libs.compose.material3.adaptive)
  implementation(libs.compose.material3.adaptive.layout)
  implementation(libs.androidx.window)
  implementation(libs.compose.ui)
  implementation(libs.compose.ui.tooling.preview)
  debugImplementation(libs.compose.ui.tooling)

  implementation(libs.compose.material.icons.core)
  implementation(libs.circuit.foundation)
  implementation(libs.circuit.runtime)
  implementation(libs.kotlinx.serialization.json)
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.crashlytics)
  implementation(libs.room.runtime)
  ksp(libs.room.compiler)

  testImplementation(platform(libs.compose.bom))
  testImplementation(libs.circuit.test)
  testImplementation(libs.turbine)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.junit)
  testImplementation(libs.robolectric)
  testImplementation(libs.compose.ui.test.junit4)
  debugImplementation(libs.compose.ui.test.manifest)

  // Test-only (research R3): renders screenshot scenarios on the existing Robolectric setup.
  // The Roborazzi Gradle plugin is deliberately not applied; see research.md R3.
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
}
