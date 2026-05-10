package com.autocaretracker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnersManualRecommendationEngineTest {

    @Test
    fun `finds due now interval recommendations near current mileage`() {
        val extractedText = """
            Replace engine oil and oil filter every 5,000 miles.

            Rotate tires every 10,000 miles.
        """.trimIndent()

        val recommendations = OwnersManualRecommendationEngine.recommend(
            extractedText = extractedText,
            currentMileage = 75_000,
        )

        assertTrue(recommendations.any { it.maintenanceType == "Oil change" && it.dueState == OwnersManualDueState.DUE_NOW })
        assertTrue(recommendations.any { it.maintenanceType == "Oil filter replacement" && it.dueState == OwnersManualDueState.DUE_NOW })
    }

    @Test
    fun `finds milestone recommendations that are coming up`() {
        val extractedText = """
            Replace spark plugs at 75,000 miles.

            Change transmission fluid at 90,000 miles.
        """.trimIndent()

        val recommendations = OwnersManualRecommendationEngine.recommend(
            extractedText = extractedText,
            currentMileage = 74_200,
        )

        val sparkPlugs = recommendations.first { it.maintenanceType == "Spark plug replacement" }
        assertEquals(OwnersManualDueState.UPCOMING, sparkPlugs.dueState)
        assertEquals(75_000, sparkPlugs.referenceMileage)
    }
}
