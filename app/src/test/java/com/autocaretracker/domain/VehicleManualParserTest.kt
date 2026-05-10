package com.autocaretracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class VehicleManualParserTest {

    @Test
    fun `parses year make and model from owners manual filename`() {
        val parsed = VehicleManualParser.parse(
            displayName = "2019 Toyota Highlander Owner's Manual.pdf",
            fullText = "",
        )

        assertNotNull(parsed)
        assertEquals(2019, parsed?.year)
        assertEquals("Toyota", parsed?.make)
        assertEquals("Highlander", parsed?.model)
    }

    @Test
    fun `captures trim when manual text includes it`() {
        val parsed = VehicleManualParser.parse(
            displayName = "owner-manual.pdf",
            fullText = "2020 Honda Civic Sport Owner's Manual",
        )

        assertNotNull(parsed)
        assertEquals(2020, parsed?.year)
        assertEquals("Honda", parsed?.make)
        assertEquals("Civic", parsed?.model)
        assertEquals("Sport", parsed?.trim)
    }
}
