package com.homebar.screenshots

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.homebar.HomeBarGraph
import com.homebar.HomeBarRoot
import com.homebar.catalog.CatalogFailure
import com.homebar.catalog.Diagnostics
import com.homebar.catalog.FixtureLoader
import com.homebar.catalog.IngredientSkipRecord
import com.homebar.catalog.SkipRecord
import com.homebar.ingredients.IngredientsScreen
import com.homebar.rememberRootState
import com.homebar.scenario.AndroidWindowSize
import com.homebar.scenario.Appearance
import com.homebar.scenario.Scenario
import com.homebar.scenario.ScenarioContract
import com.homebar.scenario.ScenarioLoader
import com.homebar.scenario.SizeKey
import com.homebar.theme.HomeBarTheme
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.EventListener
import com.slack.circuit.runtime.CircuitUiState
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.AfterClass
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders every scenario × size the shared contract names (SCI-026, SCI-027): the real app
 * root, over a graph built from [ScenarioLoader]'s inputs, drawn with Roborazzi's native
 * graphics instead of an emulator (why: 005 research R3). This is generation only (SCI-003; why: 005 R2): nothing here
 * compares a rendered image with a committed one or can fail on a difference.
 *
 * Excluded from the ordinary unit-test run (research R8); `android/app/build.gradle.kts` only
 * includes this package when the `screenshots` Gradle property is set.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ScenarioScreenshotTest(private val scenario: Scenario, private val size: SizeKey) {

  // Outside the compose rule, so they are set before it launches the activity, whose window
  // background comes from XML resources. Robolectric resets them after each test.
  @get:Rule(order = 0)
  val qualifiers =
    object : ExternalResource() {
      override fun before() {
        val windowSize = windowSize(size)
        val night = if (scenario.appearance == Appearance.DARK) "night" else "notnight"
        // Android's qualifier order: width, height, night mode, density.
        RuntimeEnvironment.setQualifiers(
          "w${windowSize.width}dp-h${windowSize.height}dp-$night-${windowSize.density}",
        )
      }
    }

  @get:Rule(order = 1)
  val compose = createComposeRule()

  private val diagnostics =
    object : Diagnostics {
      override fun recipeSkipped(record: SkipRecord) {}

      override fun ingredientSkipped(record: IngredientSkipRecord) {}

      override fun catalogFailed(failure: CatalogFailure) {}
    }

  @OptIn(ExperimentalRoborazziApi::class)
  @Test
  fun render() {
    val inputs =
      ScenarioLoader.inputs(scenario, contract, FixtureLoader.shipped(), FixtureLoader.fixtures())
    val graph =
      HomeBarGraph(
        inputs.catalogSource,
        diagnostics,
        inputs.pantry,
        inputs.preferences,
        openLink = {},
        initialRecipeId = inputs.initialRecipeId,
        initialCriteria = inputs.initialCriteria,
        initialFilter = inputs.initialFilter,
        initialQuantity = inputs.initialQuantity,
        initialSheetQuery = inputs.initialSheetQuery,
        initialSearch = inputs.initialSearch,
        // Fixed, so the Settings images don't go out of date with each release.
        version = "1.0.0",
      )

    // The ingredient list's latest state, whose `eventSink` takes the after-load events.
    var latest: IngredientsScreen.State? = null
    val listener =
      object : EventListener {
        override fun onState(state: CircuitUiState) {
          latest = state as IngredientsScreen.State
        }
      }
    val circuit =
      graph.circuit
        .newBuilder()
        .eventListenerFactory { screen, _ ->
          if (screen is IngredientsScreen) listener else EventListener.NONE
        }
        .build()

    compose.setContent {
      HomeBarTheme {
        CircuitCompositionLocals(circuit) { HomeBarRoot(rememberRootState(inputs.startDestination)) }
      }
    }
    compose.waitForIdle()
    // The catalog loads off the composition thread (research R10), so `waitForIdle` alone can
    // return while it is still in flight: nothing is pending to recompose yet, only a coroutine
    // elsewhere waiting to deliver a result. A `pending` catalog never settles by design (SCI-011,
    // SCI-019) and is captured as soon as the first frame renders; every other scenario waits
    // until the "Loading recipes"/"Loading ingredients" label — the one sign every screen shows
    // no other way, since `CatalogLoading`/`IngredientsLoading` clear the spinner's own
    // semantics (CatalogStateUi.kt) — is gone.
    if (scenario.variant != "loading") {
      compose.waitUntil(10_000) {
        compose.onAllNodesWithContentDescription("Loading", substring = true).fetchSemanticsNodes().isEmpty()
      }
    }

    for (event in inputs.afterLoadEvents) {
      compose.runOnUiThread { (latest as IngredientsScreen.State.Loaded).eventSink(event) }
      compose.waitForIdle()
    }

    val image = File(outputDir, fileName(windowSize(size).width)).absolutePath
    // The filter sheet has a window of its own, which the root does not hold.
    if (inputs.initialSheetQuery != null) {
      captureScreenRoboImage(image)
    } else {
      compose.onRoot().captureRoboImage(image)
    }
  }

  private fun windowSize(size: SizeKey): AndroidWindowSize = when (size) {
    SizeKey.COMPACT -> contract.sizes.compact
    SizeKey.EXPANDED -> contract.sizes.expanded
  }

  private fun fileName(width: Int): String {
    val variantSuffix = scenario.variant?.let { "-$it" } ?: ""
    return "android_${width}dp_${scenario.screen.wire}-${size.wire}$variantSuffix.png"
  }

  companion object {
    /** `android/gradle/libs.versions.toml` is the source of truth; keep this in step with it. */
    private const val ROBORAZZI_VERSION = "1.82.0"
    private const val ROBOLECTRIC_SDK = 35

    private val contract = ScenarioContract.parse(FixtureLoader.scenariosFile.readText())
    private val moduleDir = File(System.getProperty("user.dir") ?: error("user.dir is unset"))

    private val outputDir: File by lazy {
      val configured = System.getProperty("homebar.screenshotDir")
      (if (configured != null) File(configured) else File(moduleDir, "../../.build/screenshots/android"))
        .apply { mkdirs() }
    }

    @JvmStatic
    @ParameterizedRobolectricTestRunner.Parameters(name = "{0}-{1}")
    fun parameters(): List<Array<Any>> =
      contract.scenarios.flatMap { scenario -> scenario.sizes.map { size -> arrayOf<Any>(scenario, size) } }

    @JvmStatic
    @AfterClass
    fun writeManifest() {
      val files = outputDir.listFiles { file -> file.extension == "png" }?.map { it.name }?.sorted().orEmpty()
      val manifest =
        JsonObject(
          mapOf(
            "robolectricSdk" to JsonPrimitive(ROBOLECTRIC_SDK),
            "roborazzi" to JsonPrimitive(ROBORAZZI_VERSION),
            "files" to JsonArray(files.map { JsonPrimitive(it) }),
          ),
        )
      File(outputDir, "manifest-android.json").writeText(manifest.toString())
    }
  }
}
