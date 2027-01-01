package com.homebar.catalog

import com.homebar.match.MatchEngine
import com.homebar.match.MatchGroup
import com.homebar.match.MatchOutcome
import com.homebar.pantry.FakePantryRepository
import com.homebar.pantry.PantryRepository
import com.homebar.preferences.FakeRecipePreferencesRepository
import com.homebar.preferences.RecipePreferencesRepository
import com.homebar.testing.awaitState
import com.homebar.units.DisplayUnit
import com.slack.circuit.test.CircuitReceiveTurbine
import com.slack.circuit.test.test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogPresenterTest {

  private fun presenter(
    fixture: String,
    diagnostics: Diagnostics,
    startRecipeId: String? = null,
    pantry: PantryRepository = FakePantryRepository(),
    preferences: RecipePreferencesRepository = FakeRecipePreferencesRepository(),
  ) = CatalogPresenter(
    FixtureLoader.sharedCatalog(fixture, diagnostics),
    pantry,
    preferences,
    openLink = {},
    startRecipeId,
  )

  /** Fails every collection of [observeOwned], unlike [FakePantryRepository], which emits once first. */
  private class FailingPantryRepository(private val failure: Throwable) : PantryRepository {
    override fun observeOwned(): Flow<Set<String>> = flow { throw failure }

    override suspend fun owned(): Set<String> = throw failure

    override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean = throw failure
  }

  /**
   * Emits nothing until told to (004 T016): a plain [FakePantryRepository] is backed by a hot
   * [kotlinx.coroutines.flow.MutableStateFlow], which hands a collector its current value the
   * instant collection starts, so it cannot represent "has not been read yet" in a test that
   * needs to observe that moment. This repository's flow stays suspended until [emit] is called.
   */
  private class ControllablePantryRepository : PantryRepository {
    private val channel = Channel<Set<String>>(Channel.UNLIMITED)

    suspend fun emit(owned: Set<String>) = channel.send(owned)

    override fun observeOwned(): Flow<Set<String>> = channel.receiveAsFlow()

    override suspend fun owned(): Set<String> = error("not used by CatalogPresenter")

    override suspend fun setOwned(ingredientId: String, owned: Boolean): Boolean = error("not used by CatalogPresenter")
  }

  private val daiquiri = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
  private val negroni = "1b4e28ba-2fa1-11d2-883f-0016d3cca427"
  private val skippedBroken = "2c9e6679-7425-40de-944b-e07fc1f90ae7"

  @Test
  fun `starts loaded when the shared load has finished`() = runTest {
    val catalog = FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics())
    catalog.load()
    CatalogPresenter(
      catalog,
      FakePantryRepository(),
      FakeRecipePreferencesRepository(),
      openLink = {},
    ).test {
      assertEquals(2, (awaitItem() as CatalogScreen.State.Loaded).recipes.size)
      cancelAndIgnoreRemainingEvents() // the owned set may arrive as a second Loaded
    }
  }

  @Test
  fun `successful load populates recipes after loading`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("valid-minimal.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(2, loaded.recipes.size)
      assertTrue(diagnostics.skips.isEmpty())
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `empty catalog reaches the empty state not the error state`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("empty-catalog.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Empty, awaitItem())
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `unreadable catalog reaches the error state and is reported`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("does-not-exist.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `invalid JSON reaches the error state and is reported`() = runTest {
    // Covered in CatalogRepositoryTest too, but the state layer is where the error has to
    // surface as a state rather than an exception, so expectations.md's row is proven here.
    val diagnostics = RecordingDiagnostics()
    presenter("not-json.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `unknown schema version reaches the error state`() = runTest {
    presenter("unknown-schema-version.json", RecordingDiagnostics()).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
    }
  }

  @Test
  fun `a malformed entry reaches neither empty nor error and reports exactly one skip`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("one-malformed-entry.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertTrue(awaitItem() is CatalogScreen.State.Loaded)
      assertEquals(1, diagnostics.skips.size)
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `lines render as measure name preparation with absent parts omitted`() {
    val names = mapOf("a" to "Bourbon", "b" to "Orange", "c" to "Sugar", "d" to "Mint")
    fun line(id: String, amount: Int?, unit: LineUnit?, preparation: String?) =
      RecipeIngredientLine(id, amount?.times(4), unit, preparation).displayText(names, DisplayUnit.ML, null)
    assertEquals("60 ml Bourbon", line("a", 60, LineUnit.ML, null))
    assertEquals("Orange peel", line("b", null, null, "peel"))
    assertEquals("1 Sugar cube", line("c", 1, null, "cube"))
    assertEquals("8 Mint leaves", line("d", 8, null, "leaves"))
    assertEquals("Bourbon", line("a", null, null, null))
  }

  @Test
  fun `v1 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v1-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `v2 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v2-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `line-fields-v3 shows two recipes and reports each bad one by line field`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("line-fields-v3.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("Every Shape", "Bad Optional"), loaded.recipes.map { it.name })
      assertEquals(listOf(false, false), loaded.recipes[1].ingredients.map { it.optional })
      assertEquals(listOf(2, 3, 4), diagnostics.skips.map { it.index })
      assertEquals(
        listOf(
          listOf(
            "ingredients[0].amount",
            "ingredients[1].amount",
            "ingredients[2].amount",
            "ingredients[3].amount",
          ),
          listOf("ingredients[0].unit", "ingredients[1].unit"),
          listOf("ingredients[0].measure"),
        ),
        diagnostics.skips.map { it.field },
      )
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `v3 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v3-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `v4 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v4-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `v5 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v5-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `v6 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v6-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `v7 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v7-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `v8 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v8-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `v9 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v9-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `v10 document reaches the error state not a read of its recipes`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("v10-document.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Error, awaitItem())
      assertEquals(1, diagnostics.failures.size)
    }
  }

  @Test
  fun `liquors shows its recipe and reports nothing (CAT-076)`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("liquors.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("Every Spirit"), loaded.recipes.map { it.name })
      assertTrue(diagnostics.skips.isEmpty())
      assertTrue(diagnostics.ingredientSkips.isEmpty())
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `line-choices shows the good recipe and reports each bad one (CAT-072)`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("line-choices.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("Every Choice"), loaded.recipes.map { it.name })
      assertEquals((1..7).toList(), diagnostics.skips.map { it.index })
      assertEquals(listOf(7), diagnostics.ingredientSkips.map { it.index })
      assertEquals(listOf(2, 8).map { "ingredients[$it].alternatives" }, diagnostics.dropped.map { it.field })
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `ingredient-colors shows the recipe of good colors and reports each bad one (CAT-071)`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("ingredient-colors.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("Three Good Colors"), loaded.recipes.map { it.name })
      assertEquals((3..11).toList(), diagnostics.ingredientSkips.map { it.index })
      assertEquals(listOf(1), diagnostics.skips.map { it.index })
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `look-fields shows fifteen recipes and reports each bad look`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("look-fields.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(
        listOf(
          "Full Look",
          "No Garnish",
          "No Look",
          "Unknown Key",
          "No Ice",
          "Cubed Ice",
          "One Large Cube",
          "Crushed Ice",
          "Empty List",
          "Peels",
          "Slices",
          "Grapefruit and Passion Fruit",
          "Cherry Pineapple Berry",
          "Mint Celery Salt",
          "Sugar Rim",
        ),
        loaded.recipes.map { it.name },
      )
      assertEquals((4..14).toList() + (26..38).toList(), diagnostics.skips.map { it.index })
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `line-fields-iba shows one recipe and reports each bad one by line field`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("line-fields-iba.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("Every Shape"), loaded.recipes.map { it.name })
      assertEquals((1..7).toList(), diagnostics.skips.map { it.index })
      val amount = listOf("ingredients[0].amount")
      val unit = listOf("ingredients[0].unit")
      assertEquals(
        listOf(amount, amount, amount, amount, unit, unit, amount + unit),
        diagnostics.skips.map { it.field },
      )
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `source-fields shows three recipes and reports each bad one once`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("source-fields.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("All Fields", "Null Edition", "No Source"), loaded.recipes.map { it.name })
      assertEquals(listOf(3, 4, 5, 6, 7), diagnostics.skips.map { it.index })
      assertEquals(
        listOf(
          listOf("source"),
          listOf("source.name"),
          listOf("source.collection", "source.edition"),
          listOf("name"),
          listOf("source.url"),
        ),
        diagnostics.skips.map { it.field },
      )
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `a dangling reference skips one recipe and shows no error`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("dangling-reference.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("Daiquiri"), loaded.recipes.map { it.name })
      assertEquals(7, loaded.ingredientNames.size)
      assertEquals(listOf(listOf("ingredients[1].ingredientId")), diagnostics.skips.map { it.field })
      assertTrue(diagnostics.ingredientSkips.isEmpty())
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `every failing field of a skipped recipe reaches diagnostics sorted`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("multiple-failures.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(1, loaded.recipes.size)
      assertEquals(
        listOf(
          listOf("ingredients[0].ingredientId", "ingredients[1].amount", "steps[1]"),
          listOf("ingredients[10].amount", "ingredients[2].amount"),
        ),
        diagnostics.skips.map { it.field },
      )
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `absent metadata keys reach diagnostics as their own names`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("absent-metadata-key.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(1, loaded.recipes.size)
      assertEquals(
        listOf(listOf("deletedAt"), listOf("deletedAt", "ownerId")),
        diagnostics.skips.map { it.field },
      )
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `accumulation edges reach both diagnostics channels`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("accumulation-edges.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(1, loaded.recipes.size)
      assertEquals(
        listOf(listOf("category", "name"), listOf("category", "id"), listOf("category")),
        diagnostics.ingredientSkips.map { it.field },
      )
      assertEquals(
        listOf(
          listOf("ingredients", "name"),
          listOf("ingredients", "name"),
          listOf("ingredients", "name"),
          listOf("descriptor", "id"),
        ),
        diagnostics.skips.map { it.field },
      )
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `unreadable-entries reports each entry, id, line, steps and timestamp that cannot be read`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("unreadable-entries.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("Cold Gin"), loaded.recipes.map { it.name })
      assertEquals(listOf(1, 2, 3), diagnostics.ingredientSkips.map { it.index })
      assertEquals(
        listOf(listOf("ingredient"), listOf("id"), listOf("name")),
        diagnostics.ingredientSkips.map { it.field },
      )
      assertEquals(listOf(1, 2, 3, 4, 5, 6), diagnostics.skips.map { it.index })
      assertEquals(
        listOf(
          listOf("recipe"),
          listOf("id"),
          listOf(
            "ingredients[0]",
            "ingredients[1].ingredientId",
            "ingredients[2].ingredientId",
            "ingredients[3].preparation",
          ),
          listOf("steps"),
          listOf("updatedAt"),
          listOf("updatedAt"),
        ),
        diagnostics.skips.map { it.field },
      )
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `mixed-case-ids reaches the ingredient channel as one duplicate id`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("mixed-case-ids.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(1, loaded.recipes.size)
      assertEquals(listOf(listOf("id")), diagnostics.ingredientSkips.map { it.field })
      assertTrue(diagnostics.skips.isEmpty())
    }
  }

  @Test
  fun `a malformed ingredient is reported on its own channel and cascades`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("malformed-ingredient.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(listOf("Gin and Vermouth"), loaded.recipes.map { it.name })
      assertEquals(listOf(listOf("category")), diagnostics.ingredientSkips.map { it.field })
      assertEquals(1, diagnostics.skips.size)
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `an unreferenced ingredient loads without complaint`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("unreferenced-ingredient.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      val loaded = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(1, loaded.recipes.size)
      assertTrue(loaded.ingredientNames.containsValue("Orgeat"))
      assertTrue(diagnostics.skips.isEmpty())
      assertTrue(diagnostics.ingredientSkips.isEmpty())
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `no ingredients means every recipe is skipped and the state is empty not error`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("empty-ingredients.json", diagnostics).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertEquals(CatalogScreen.State.Empty, awaitItem())
      assertEquals(2, diagnostics.skips.size)
      assertTrue(diagnostics.failures.isEmpty())
    }
  }

  @Test
  fun `selection starts null`() = runTest {
    presenter("valid-minimal.json", RecordingDiagnostics()).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      assertNull((awaitItem() as CatalogScreen.State.Loaded).selectedRecipeId)
    }
  }

  private fun CatalogScreen.State.Loaded.select(id: String) = eventSink(CatalogScreen.Event.Select(id))

  @Test
  fun `selecting sets the id and the open recipe`() = runTest {
    presenter("valid-minimal.json", RecordingDiagnostics()).test {
      awaitLoaded().select(daiquiri)
      val selected = awaitLoaded { it.selectedRecipeId == daiquiri }
      assertEquals("Daiquiri", selected.openRecipe?.recipe?.name)
      assertEquals(1, selected.openRecipe?.quantity)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a start recipe in the catalog opens once loaded, at its start quantity`() = runTest {
    CatalogPresenter(
      FixtureLoader.sharedCatalog("valid-minimal.json", RecordingDiagnostics()),
      FakePantryRepository(),
      FakeRecipePreferencesRepository(),
      openLink = {},
      daiquiri,
      startQuantity = 3,
    ).test {
      val started = awaitLoaded { it.selectedRecipeId == daiquiri }
      assertEquals(daiquiri, started.openRecipe?.recipe?.id)
      assertEquals(3, started.openRecipe?.quantity)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `no start recipe selects nothing`() = runTest {
    presenter("valid-minimal.json", RecordingDiagnostics()).test {
      val loaded = awaitLoaded()
      assertNull(loaded.selectedRecipeId)
      assertNull(loaded.openRecipe)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `an unknown start recipe falls back to the list with nothing open`() = runTest {
    val unknown = "00000000-0000-4000-8000-000000000000"
    presenter("valid-minimal.json", RecordingDiagnostics(), unknown).test {
      val loaded = awaitLoaded()
      // The next emission, if the seed had selected anything, would be that selection.
      loaded.select(negroni)
      assertEquals(negroni, awaitLoaded { it.selectedRecipeId != null }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `selecting the selected recipe again changes nothing, its quantity included`() = runTest {
    presenter("valid-minimal.json", RecordingDiagnostics()).test {
      awaitLoaded().select(daiquiri)
      awaitLoaded { it.selectedRecipeId == daiquiri }.eventSink(CatalogScreen.Event.QuantityIncreased)
      val two = awaitLoaded { it.openRecipe?.quantity == 2 }
      two.select(daiquiri)
      // An unrelated change, to get the next emission.
      two.tapHeart(negroni)
      val after = awaitLoaded { negroni in it.favorites }
      assertEquals(daiquiri, after.selectedRecipeId)
      assertEquals(2, after.openRecipe?.quantity)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `selecting another recipe replaces the selection at a quantity of 1`() = runTest {
    presenter("valid-minimal.json", RecordingDiagnostics()).test {
      awaitLoaded().select(daiquiri)
      awaitLoaded { it.selectedRecipeId == daiquiri }.eventSink(CatalogScreen.Event.QuantityIncreased)
      awaitLoaded { it.openRecipe?.quantity == 2 }.select(negroni)
      val other = awaitLoaded { it.selectedRecipeId == negroni }
      assertEquals(negroni, other.openRecipe?.recipe?.id)
      assertEquals(1, other.openRecipe?.quantity)
      other.select(daiquiri)
      assertEquals(1, awaitLoaded { it.selectedRecipeId == daiquiri }.openRecipe?.quantity)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `deselecting resets the selection to null`() = runTest {
    presenter("valid-minimal.json", RecordingDiagnostics()).test {
      awaitLoaded().select(daiquiri)
      awaitLoaded { it.selectedRecipeId == daiquiri }.eventSink(CatalogScreen.Event.Deselect)
      assertNull(awaitLoaded { it.selectedRecipeId == null }.openRecipe)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `a skipped or unknown id can never become the selection`() = runTest {
    val diagnostics = RecordingDiagnostics()
    presenter("one-malformed-entry.json", diagnostics).test {
      val loaded = awaitLoaded()
      assertEquals(listOf(skippedBroken), diagnostics.skips.map { it.recipeId })
      assertTrue(loaded.recipes.none { it.id == skippedBroken })

      loaded.select(skippedBroken)
      loaded.select("not-a-recipe-at-all")
      // A valid selection afterwards proves the sink is alive and the refusals were deliberate.
      loaded.select(negroni)
      assertEquals(negroni, awaitLoaded { it.selectedRecipeId != null }.selectedRecipeId)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `an unreadable catalog leaves nothing selected, even with a start recipe`() = runTest {
    presenter("not-json.json", RecordingDiagnostics(), daiquiri).test {
      assertTrue(awaitItem() is CatalogScreen.State.Loading)
      // The error state has no selection to hold, and nothing follows it.
      assertEquals(CatalogScreen.State.Error, awaitItem())
      expectNoEvents()
    }
  }

  // ---- REC-018, REC-042: every card follows the saved unit (008 US2) ----

  @Test
  fun `cards are in oz before any choice and follow a choice made elsewhere`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter("valid-minimal.json", RecordingDiagnostics(), preferences = preferences).test {
      awaitItem() // Loading
      var state = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(DisplayUnit.OZ, state.unit)

      preferences.setUnit(DisplayUnit.PARTS)
      while (state.unit != DisplayUnit.PARTS) state = awaitItem() as CatalogScreen.State.Loaded
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- REC-022 to REC-026: favorites and the favorites filter (008 US3) ----

  private suspend fun CircuitReceiveTurbine<CatalogScreen.State>.awaitLoaded(
    expected: (CatalogScreen.State.Loaded) -> Boolean = { true },
  ) = awaitState<CatalogScreen.State.Loaded>(expected)

  private fun CatalogScreen.State.Loaded.tapHeart(id: String) = eventSink(CatalogScreen.Event.FavoriteTapped(id))

  /** Turns the Favorites filter on or off through the sheet, as a person does. */
  private fun CatalogScreen.State.Loaded.toggleFilter() {
    eventSink(CatalogScreen.Event.FiltersOpened)
    eventSink(CatalogScreen.Event.FavoritesChoiceToggled)
    eventSink(CatalogScreen.Event.ShowTapped)
  }

  private suspend fun favoritesOf(vararg ids: String) =
    FakeRecipePreferencesRepository().apply { ids.forEach { setFavorite(it, true) } }

  private fun MatchOutcome.ids(group: MatchGroup) = group(group).map { it.recipeId }

  @Test
  fun `a heart on a row changes the favorite at once and writes once`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    val gate = CompletableDeferred<Unit>().also { preferences.dao.gates.add(it) }
    presenter("valid-minimal.json", RecordingDiagnostics(), preferences = preferences).test {
      awaitLoaded().tapHeart(daiquiri)
      awaitLoaded { daiquiri in it.favorites }
      assertTrue(preferences.dao.favoriteRows.isEmpty()) // still in flight
      gate.complete(Unit)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(listOf("favorite $daiquiri"), preferences.dao.writes)
  }

  @Test
  fun `two quick taps on a heart end where they started`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    presenter("valid-minimal.json", RecordingDiagnostics(), preferences = preferences).test {
      val loaded = awaitLoaded()
      // Both from the same state, as two taps in one frame are.
      loaded.tapHeart(daiquiri)
      loaded.tapHeart(daiquiri)
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(emptySet<String>(), preferences.favorites())
    assertEquals(2, preferences.dao.writes.size)
  }

  @Test
  fun `of two favorites in flight the one that fails stays shown`() = runTest {
    val preferences = FakeRecipePreferencesRepository()
    val first = CompletableDeferred<Unit>().also { preferences.dao.gates.add(it) }
    val second = CompletableDeferred<Unit>().also { preferences.dao.gates.add(it) }
    presenter("valid-minimal.json", RecordingDiagnostics(), preferences = preferences).test {
      val loaded = awaitLoaded()
      loaded.tapHeart(daiquiri)
      loaded.tapHeart(negroni)
      awaitLoaded { it.favorites == setOf(daiquiri, negroni) }

      first.completeExceptionally(IllegalStateException("disk"))
      second.complete(Unit)
      cancelAndIgnoreRemainingEvents()
    }
    // Waits for both writes, then: the failed one is still shown, only the other one saved.
    preferences.setFavorite(negroni, true)
    assertEquals(setOf(daiquiri, negroni), preferences.current()?.favorites)
    assertEquals(setOf(negroni), preferences.favorites())
  }

  @Test
  fun `the filter lists an unsaved favorite and not an unsaved unfavorite`() = runTest {
    val preferences = favoritesOf(negroni)
    preferences.dao.writeFailure = IllegalStateException("disk")
    presenter("valid-minimal.json", RecordingDiagnostics(), preferences = preferences).test {
      val loaded = awaitLoaded { negroni in it.favorites }
      loaded.tapHeart(daiquiri)
      loaded.tapHeart(negroni)
      awaitLoaded { it.favorites == setOf(daiquiri) }.toggleFilter()

      val narrowed = awaitLoaded { it.filter.favoritesOnly }
      assertEquals(listOf(daiquiri), narrowed.recipes.map { it.id })
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(setOf(negroni), preferences.favorites())
  }

  @Test
  fun `the filter narrows each group in its order and leaves the next bottles alone`() = runTest {
    val shipped = shippedLoaded()
    val owned = setOf("Gin", "Sweet vermouth", "Dry vermouth", "Bourbon").mapTo(HashSet()) { shipped.idFor(it) }
    val all = MatchEngine.match(shipped.ingredients, shipped.recipes, owned)
    // Every other recipe of the two near-miss groups, so order within a group can be checked.
    val chosen =
      (all.ids(MatchGroup.ONE_AWAY) + all.ids(MatchGroup.TWO_AWAY)).filterIndexed { i, _ -> i % 2 == 0 }.toSet()
    val preferences = favoritesOf(*chosen.toTypedArray())
    val pantry = FakePantryRepository(owned)
    CatalogPresenter(shippedCatalog(), pantry, preferences, openLink = {}).test {
      awaitLoaded { it.match != null }.toggleFilter()
      val narrowed = awaitLoaded { it.filter.favoritesOnly }
      val match = narrowed.match!!
      MatchGroup.entries.forEach { group ->
        assertEquals(all.ids(group).filter { it in chosen }, match.ids(group))
      }
      assertTrue(match.group(MatchGroup.READY).isEmpty())
      assertTrue(all.nextBottles.isNotEmpty())
      assertEquals(all.nextBottles, match.nextBottles)
      assertNull(narrowed.nothingListed)

      narrowed.toggleFilter()
      assertEquals(all, awaitLoaded { !it.filter.favoritesOnly }.match)
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `before the pantry is read the filter narrows the ungrouped list`() = runTest {
    val preferences = favoritesOf(negroni)
    presenter(
      "valid-minimal.json",
      RecordingDiagnostics(),
      pantry = ControllablePantryRepository(),
      preferences = preferences,
    ).test {
      awaitLoaded().toggleFilter()
      val narrowed = awaitLoaded { it.filter.favoritesOnly }
      assertNull(narrowed.match)
      assertEquals(listOf(negroni), narrowed.recipes.map { it.id })
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `with no favorites the filter still reports the next bottles`() = runTest {
    val shipped = shippedLoaded()
    val owned = setOf(shipped.idFor("Gin"), shipped.idFor("Sweet vermouth"))
    val all = MatchEngine.match(shipped.ingredients, shipped.recipes, owned)
    CatalogPresenter(
      shippedCatalog(),
      FakePantryRepository(owned),
      FakeRecipePreferencesRepository(),
      openLink = {},
    )
      .test {
        awaitLoaded { it.match != null }.toggleFilter()
        val narrowed = awaitLoaded { it.filter.favoritesOnly }
        assertEquals(NothingListed.NO_FAVORITES, narrowed.nothingListed)
        assertTrue(all.nextBottles.isNotEmpty())
        assertEquals(all.nextBottles, narrowed.match!!.nextBottles)
        cancelAndIgnoreRemainingEvents()
      }
  }

  @Test
  fun `the filter with only unknown favorites shows the empty note`() = runTest {
    val preferences = favoritesOf(skippedBroken, "00000000-0000-4000-8000-000000000000")
    presenter("valid-minimal.json", RecordingDiagnostics(), preferences = preferences).test {
      val loaded = awaitLoaded()
      assertNull(loaded.nothingListed) // the filter is off at launch
      loaded.toggleFilter()
      val narrowed = awaitLoaded { it.filter.favoritesOnly }
      assertEquals(NothingListed.NO_FAVORITES, narrowed.nothingListed)
      assertTrue(narrowed.recipes.isEmpty())
      cancelAndIgnoreRemainingEvents()
    }
    assertEquals(2, preferences.favorites().size) // ignored, not deleted
  }

  @Test
  fun `unfavoriting the selected recipe with the filter on keeps the selection`() = runTest {
    val preferences = favoritesOf(daiquiri)
    presenter("valid-minimal.json", RecordingDiagnostics(), preferences = preferences).test {
      awaitLoaded().toggleFilter()
      awaitLoaded { it.filter.favoritesOnly }.eventSink(CatalogScreen.Event.Select(daiquiri))
      awaitLoaded { it.selectedRecipeId == daiquiri }.tapHeart(daiquiri)
      val after = awaitLoaded { it.favorites.isEmpty() }
      assertEquals(daiquiri, after.selectedRecipeId)
      assertEquals(NothingListed.NO_FAVORITES, after.nothingListed)
      // Not listed, and still open.
      assertEquals(daiquiri, after.openRecipe?.recipe?.id)
      cancelAndIgnoreRemainingEvents()
    }
  }

  // ---- REC-007, REC-008, MAT-024: the owned set drives derived match state (004 US1/US2, T016, T023) ----

  private fun shippedLoaded(): CatalogLoadResult.Loaded = FixtureLoader.loadShipped() as CatalogLoadResult.Loaded

  private fun shippedCatalog() = SharedCatalog(CatalogRepository(FixtureLoader.shipped()), RecordingDiagnostics())

  private fun CatalogLoadResult.Loaded.idFor(name: String): String = ingredients.single { it.name == name }.id

  @Test
  fun `the owned set not yet read shows no match, then groups once it arrives`() = runTest {
    val shipped = shippedLoaded()
    val owned = setOf(shipped.idFor("Gin"), shipped.idFor("Campari"), shipped.idFor("Sweet vermouth"))
    val pantry = ControllablePantryRepository()
    CatalogPresenter(shippedCatalog(), pantry, FakeRecipePreferencesRepository(), openLink = {})
      .test {
        awaitItem() // Loading
        val ungrouped = awaitItem() as CatalogScreen.State.Loaded
        assertNull(ungrouped.match)
        assertFalse(ungrouped.pantryNotice)

        pantry.emit(owned)
        val grouped = awaitItem() as CatalogScreen.State.Loaded
        assertEquals(MatchEngine.match(shipped.ingredients, shipped.recipes, owned), grouped.match)
        assertTrue(grouped.match!!.ready.isNotEmpty())
      }
  }

  @Test
  fun `a failed read of the owned set shows the notice and leaves the list ungrouped`() = runTest {
    val pantry = FailingPantryRepository(IllegalStateException("boom"))
    presenter("valid-minimal.json", RecordingDiagnostics(), pantry = pantry).test {
      awaitItem() // Loading
      var loaded = awaitItem() as CatalogScreen.State.Loaded
      // The catalog load and the pantry failure are independent coroutines; either can settle
      // first, so there may be one Loaded emission already carrying the notice, or two.
      if (!loaded.pantryNotice) loaded = awaitItem() as CatalogScreen.State.Loaded
      assertNull(loaded.match)
      assertTrue(loaded.pantryNotice)
      assertTrue(loaded.recipes.isNotEmpty()) // the catalog itself stays usable
    }
  }

  @Test
  fun `a later failed read keeps the groups and shows the notice`() = runTest {
    // Emits the owned set, then throws: a store that was readable and then is not.
    val pantry = FakePantryRepository().apply { observeFailure = IllegalStateException("boom") }
    presenter("valid-minimal.json", RecordingDiagnostics(), pantry = pantry).test {
      var state = awaitItem()
      while (state !is CatalogScreen.State.Loaded || !state.pantryNotice) state = awaitItem()
      val match = state.match!!
      assertEquals(state.recipes.size, MatchGroup.entries.sumOf { match.group(it).size })
      cancelAndIgnoreRemainingEvents()
    }
  }

  @Test
  fun `the owned set changing recomputes the match and keeps the selection`() = runTest {
    val shipped = shippedLoaded()
    val s1 = setOf(shipped.idFor("Gin"))
    val s2 = setOf(shipped.idFor("Gin"), shipped.idFor("Campari"), shipped.idFor("Sweet vermouth"))
    val pantry = ControllablePantryRepository()
    CatalogPresenter(shippedCatalog(), pantry, FakeRecipePreferencesRepository(), openLink = {}).test {
      awaitItem() // Loading
      val firstLoad = awaitItem() as CatalogScreen.State.Loaded
      val selected = firstLoad.recipes.first().id
      firstLoad.eventSink(CatalogScreen.Event.Select(selected))
      assertEquals(selected, (awaitItem() as CatalogScreen.State.Loaded).selectedRecipeId)

      pantry.emit(s1)
      val withS1 = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(selected, withS1.selectedRecipeId)

      pantry.emit(s2)
      val withS2 = awaitItem() as CatalogScreen.State.Loaded
      assertEquals(selected, withS2.selectedRecipeId)
      assertNotEquals(withS1.match, withS2.match)
      assertEquals(MatchEngine.match(shipped.ingredients, shipped.recipes, s2), withS2.match)
    }
  }

  // ---- REC-008, MAT-021: near-miss order follows the engine (004 US2, T025) ----

  @Test
  fun `near-miss rows follow engine order and name what is missing`() = runTest {
    val shipped = shippedLoaded()
    val owned =
      setOf(
        shipped.idFor("Gin"),
        shipped.idFor("Sweet vermouth"),
        shipped.idFor("Dry vermouth"),
        shipped.idFor("Bourbon"),
      )
    val pantry = ControllablePantryRepository()
    CatalogPresenter(shippedCatalog(), pantry, FakeRecipePreferencesRepository(), openLink = {})
      .test {
        awaitItem() // Loading
        awaitItem() // ungrouped
        pantry.emit(owned)
        val loaded = awaitItem() as CatalogScreen.State.Loaded
        val expected = MatchEngine.match(shipped.ingredients, shipped.recipes, owned)
        assertEquals(expected.oneAway.map { it.recipeId }, loaded.match!!.oneAway.map { it.recipeId })
        assertEquals(expected.twoAway.map { it.recipeId }, loaded.match.twoAway.map { it.recipeId })
        assertTrue(expected.oneAway.isNotEmpty())
      }
  }
}
