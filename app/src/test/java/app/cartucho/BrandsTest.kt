package app.cartucho

import org.junit.Assert.assertEquals
import org.junit.Test

class BrandsTest {
    @Test fun `cada consola esta en una marca y solo en una`() =
        assertEquals(CONSOLES.indices.toList(), BRANDS.flatMap { it.consoles }.sorted())
}
