package com.homebar.scenario

import org.junit.Assert.assertThrows
import org.junit.Test

class ScenarioContractTest {

  @Test
  fun `a schema version other than 2 is refused`() {
    for (version in listOf(1, 3)) {
      assertThrows(ScenarioContractException::class.java) {
        ScenarioContract.parse("""{"schemaVersion": $version}""")
      }
    }
  }
}
