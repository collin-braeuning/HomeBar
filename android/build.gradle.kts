buildscript {
  dependencies {
    // AGP 9.5 ships built-in Kotlin pinned to KGP 2.2.10, and Kotlin metadata is not
    // forward compatible: Circuit 0.40.0 is compiled with 2.4.21, so 2.2.10 cannot read
    // it. Raise AGP's bundled KGP to match. Version catalog accessors are unavailable
    // inside `buildscript`, so this literal must stay in sync with `libs.versions.kotlin`.
    classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
  }
}

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.kotlin.parcelize) apply false
  alias(libs.plugins.ksp) apply false
  alias(libs.plugins.google.services) apply false
  alias(libs.plugins.firebase.crashlytics) apply false
}
