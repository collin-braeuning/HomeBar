package com.homebar.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

/** The four source-line rows of the Copy in specs/areas/recipes.md (REC-056), visible and spoken. */
class RecipeSourceTest {

  private fun assertLine(source: RecipeSource, visible: String, spoken: String) {
    assertEquals(visible, source.displayText("Source"))
    assertEquals(spoken, source.spokenText("Source"))
  }

  @Test
  fun `a name alone`() = assertLine(RecipeSource("HomeBar", null, null), "Source: HomeBar", "Source, HomeBar")

  @Test
  fun `a name and an edition`() = assertLine(
    RecipeSource("IBA Official Cocktails", "2023", null),
    "Source: IBA Official Cocktails (2023)",
    "Source, IBA Official Cocktails, 2023",
  )

  @Test
  fun `a name and a collection`() = assertLine(
    RecipeSource("IBA Official Cocktails", null, "New Era Drinks"),
    "Source: IBA Official Cocktails \u00B7 New Era Drinks",
    "Source, IBA Official Cocktails, New Era Drinks",
  )

  @Test
  fun `all three fields`() = assertLine(
    RecipeSource("IBA Official Cocktails", "2023", "The Unforgettables"),
    "Source: IBA Official Cocktails (2023) \u00B7 The Unforgettables",
    "Source, IBA Official Cocktails, 2023, The Unforgettables",
  )
}
