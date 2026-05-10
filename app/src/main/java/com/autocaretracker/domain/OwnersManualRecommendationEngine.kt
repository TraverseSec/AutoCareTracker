package com.autocaretracker.domain

import kotlin.math.abs
import kotlin.math.min

private const val DUE_WINDOW_MILES = 500
private const val UPCOMING_WINDOW_MILES = 1_500

data class OwnersManualRecommendation(
    val maintenanceType: String,
    val referenceMileage: Int,
    val dueState: OwnersManualDueState,
    val sourceText: String,
)

enum class OwnersManualDueState {
    DUE_NOW,
    UPCOMING,
}

object OwnersManualRecommendationEngine {
    private val maintenanceAliases = linkedMapOf(
        "Oil change" to listOf("oil change", "engine oil", "replace engine oil"),
        "Oil filter replacement" to listOf("oil filter", "replace oil filter"),
        "Tire rotation" to listOf("tire rotation", "rotate tires"),
        "Tire pressure check" to listOf("tire pressure", "check tire pressure"),
        "Brake inspection" to listOf("brake inspection", "inspect brakes", "check brakes"),
        "Brake pad replacement" to listOf("brake pad", "replace brake pads"),
        "Brake fluid change" to listOf("brake fluid", "change brake fluid"),
        "Engine air filter replacement" to listOf("engine air filter", "air cleaner filter"),
        "Cabin air filter replacement" to listOf("cabin air filter", "passenger compartment filter"),
        "Windshield wiper replacement" to listOf("wiper", "windshield wiper"),
        "Battery check/replacement" to listOf("battery", "battery inspection"),
        "Coolant check/flush" to listOf("coolant", "engine coolant", "coolant flush"),
        "Transmission fluid change" to listOf("transmission fluid", "automatic transmission fluid"),
        "Spark plug replacement" to listOf("spark plug", "replace spark plugs"),
        "Wheel alignment" to listOf("wheel alignment", "alignment"),
        "Tire replacement" to listOf("replace tires", "tire replacement", "new tires"),
        "Belt inspection/replacement" to listOf("drive belt", "serpentine belt", "belt inspection"),
        "Hose inspection/replacement" to listOf("hose inspection", "inspect hoses", "replace hoses"),
        "Power steering fluid check" to listOf("power steering fluid"),
        "Differential fluid change" to listOf("differential fluid"),
        "Transfer case fluid change" to listOf("transfer case fluid"),
        "Washer fluid refill" to listOf("washer fluid", "windshield washer fluid"),
        "Headlight/taillight bulb replacement" to listOf("headlight bulb", "taillight bulb", "replace bulbs"),
        "Fuel system cleaning" to listOf("fuel system", "fuel injector"),
        "Suspension inspection" to listOf("suspension inspection", "inspect suspension"),
        "AC service" to listOf("air conditioner", "a/c", "ac service", "climate control"),
    )

    private val mileageRegex = Regex("""\b(\d{1,3}(?:,\d{3})+|\d{4,6})\s*(?:miles?|mi)\b""", RegexOption.IGNORE_CASE)
    private val bareMileageRegex = Regex("""\b(\d{1,3}(?:,\d{3})+|\d{4,6})\b""")
    private val intervalHints = listOf("every", "each", "interval", "repeat")

    fun filterRelevantText(rawText: String): List<String> {
        val lines = rawText
            .replace('\r', '\n')
            .lines()
            .map(::normalizeWhitespace)
            .filter { it.length >= 12 }

        val relevantBlocks = linkedSetOf<String>()
        lines.forEachIndexed { index, line ->
            val nextLine = lines.getOrNull(index + 1)
            val window = listOfNotNull(line, nextLine).joinToString(" ")
            if (isRelevant(line)) {
                relevantBlocks += line
            }
            if (nextLine != null && isRelevant(window)) {
                relevantBlocks += window
            }
        }

        return relevantBlocks.toList()
    }

    fun recommend(
        extractedText: String,
        currentMileage: Int,
    ): List<OwnersManualRecommendation> {
        val blocks = extractedText
            .replace('\r', '\n')
            .split(Regex("\n\\s*\n"))
            .map(::normalizeWhitespace)
            .filter { it.isNotBlank() }

        val recommendations = blocks
            .flatMap(::extractRules)
            .mapNotNull { rule -> rule.toRecommendation(currentMileage) }
            .groupBy { it.maintenanceType }
            .values
            .mapNotNull { group ->
                group.minWithOrNull(
                    compareBy<OwnersManualRecommendation>(
                        { if (it.dueState == OwnersManualDueState.DUE_NOW) 0 else 1 },
                        { abs(it.referenceMileage - currentMileage) },
                    ),
                )
            }

        return recommendations.sortedWith(
            compareBy<OwnersManualRecommendation>(
                { if (it.dueState == OwnersManualDueState.DUE_NOW) 0 else 1 },
                { abs(it.referenceMileage - currentMileage) },
                { it.maintenanceType },
            ),
        )
    }

    private fun isRelevant(block: String): Boolean {
        val normalized = block.lowercase()
        val hasMaintenanceKeyword = maintenanceAliases.values.flatten().any(normalized::contains)
        val hasMileage = mileageRegex.containsMatchIn(normalized) ||
            (intervalHints.any(normalized::contains) && bareMileageRegex.containsMatchIn(normalized))
        return hasMaintenanceKeyword && hasMileage
    }

    private fun extractRules(block: String): List<ManualRule> {
        val normalized = normalizeWhitespace(block).lowercase()
        val mileages = mileageRegex.findAll(normalized)
            .map { it.groupValues[1].replace(",", "").toInt() }
            .toList()
            .ifEmpty {
                bareMileageRegex.findAll(normalized)
                    .map { it.groupValues[1].replace(",", "").toInt() }
                    .filter { it >= 1_000 }
                    .toList()
            }

        if (mileages.isEmpty()) {
            return emptyList()
        }

        val matchedTypes = maintenanceAliases
            .filterValues { aliases -> aliases.any(normalized::contains) }
            .keys

        if (matchedTypes.isEmpty()) {
            return emptyList()
        }

        val looksLikeInterval = intervalHints.any(normalized::contains)
        val rules = mutableListOf<ManualRule>()

        matchedTypes.forEach { maintenanceType ->
            mileages.forEach { mileage ->
                val kind = if (looksLikeInterval && mileage <= 20_000) {
                    ManualRuleKind.INTERVAL
                } else {
                    ManualRuleKind.MILESTONE
                }
                rules += ManualRule(
                    maintenanceType = maintenanceType,
                    mileage = mileage,
                    kind = kind,
                    sourceText = block.trim(),
                )
            }
        }

        return rules
    }
}

private data class ManualRule(
    val maintenanceType: String,
    val mileage: Int,
    val kind: ManualRuleKind,
    val sourceText: String,
)

private enum class ManualRuleKind {
    INTERVAL,
    MILESTONE,
}

private fun ManualRule.toRecommendation(currentMileage: Int): OwnersManualRecommendation? {
    return when (kind) {
        ManualRuleKind.INTERVAL -> intervalRecommendation(currentMileage)
        ManualRuleKind.MILESTONE -> milestoneRecommendation(currentMileage)
    }
}

private fun ManualRule.intervalRecommendation(currentMileage: Int): OwnersManualRecommendation? {
    if (mileage <= 0) return null

    if (currentMileage < mileage) {
        val distance = mileage - currentMileage
        return if (distance <= UPCOMING_WINDOW_MILES) {
            buildRecommendation(
                referenceMileage = mileage,
                dueState = OwnersManualDueState.UPCOMING,
            )
        } else {
            null
        }
    }

    val remainder = currentMileage % mileage
    val previousDueMileage = currentMileage - remainder
    val nextDueMileage = if (remainder == 0) currentMileage else currentMileage + (mileage - remainder)
    val nearestDueMileage = if (remainder <= mileage - remainder) previousDueMileage else nextDueMileage
    val distanceToNearestMileage = min(remainder, mileage - remainder)

    return when {
        distanceToNearestMileage <= DUE_WINDOW_MILES -> buildRecommendation(
            referenceMileage = nearestDueMileage,
            dueState = OwnersManualDueState.DUE_NOW,
        )

        mileage - remainder <= UPCOMING_WINDOW_MILES -> buildRecommendation(
            referenceMileage = nextDueMileage,
            dueState = OwnersManualDueState.UPCOMING,
        )

        remainder <= UPCOMING_WINDOW_MILES -> buildRecommendation(
            referenceMileage = previousDueMileage,
            dueState = OwnersManualDueState.DUE_NOW,
        )

        else -> null
    }
}

private fun ManualRule.milestoneRecommendation(currentMileage: Int): OwnersManualRecommendation? {
    val distance = abs(mileage - currentMileage)
    return when {
        distance <= DUE_WINDOW_MILES -> buildRecommendation(
            referenceMileage = mileage,
            dueState = OwnersManualDueState.DUE_NOW,
        )

        currentMileage > mileage && distance <= UPCOMING_WINDOW_MILES -> buildRecommendation(
            referenceMileage = mileage,
            dueState = OwnersManualDueState.DUE_NOW,
        )

        currentMileage < mileage && distance <= UPCOMING_WINDOW_MILES -> buildRecommendation(
            referenceMileage = mileage,
            dueState = OwnersManualDueState.UPCOMING,
        )

        else -> null
    }
}

private fun ManualRule.buildRecommendation(
    referenceMileage: Int,
    dueState: OwnersManualDueState,
): OwnersManualRecommendation = OwnersManualRecommendation(
    maintenanceType = maintenanceType,
    referenceMileage = referenceMileage,
    dueState = dueState,
    sourceText = sourceText.truncateTo(160),
)

private fun normalizeWhitespace(text: String): String =
    text.replace(Regex("\\s+"), " ").trim()

private fun String.truncateTo(maxLength: Int): String =
    if (length <= maxLength) this else take(maxLength - 3).trimEnd() + "..."
