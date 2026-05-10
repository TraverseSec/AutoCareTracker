package com.autocaretracker.domain

import java.util.Locale

data class ParsedVehicleInfo(
    val year: Int? = null,
    val make: String = "",
    val model: String = "",
    val trim: String = "",
    val suggestedNickname: String = "",
)

object VehicleManualParser {
    private val stopWords = setOf(
        "owner",
        "owners",
        "owner's",
        "manual",
        "guide",
        "supplement",
        "warranty",
        "quick",
        "reference",
        "maintenance",
        "schedule",
        "navigation",
        "system",
        "pdf",
    )

    private val trimHints = setOf(
        "base", "dx", "ex", "ex-l", "gt", "gti", "gx", "l", "le", "limited", "lt", "ltz",
        "lx", "platinum", "premium", "s", "se", "sel", "sl", "sport", "sr", "sv", "sx",
        "touring", "trd", "ultimate", "x", "xe", "xl", "xle", "xlt", "xse", "denali",
    )

    private val yearRegex = Regex("""\b(19\d{2}|20\d{2})\b""")
    private val canonicalMakes = linkedMapOf(
        "Mercedes-Benz" to listOf("mercedes-benz", "mercedes benz"),
        "Land Rover" to listOf("land rover"),
        "Alfa Romeo" to listOf("alfa romeo"),
        "Aston Martin" to listOf("aston martin"),
        "General Motors" to listOf("general motors"),
        "Volkswagen" to listOf("volkswagen", "vw"),
        "Chevrolet" to listOf("chevrolet", "chevy"),
        "Toyota" to listOf("toyota"),
        "Honda" to listOf("honda"),
        "Ford" to listOf("ford"),
        "Nissan" to listOf("nissan"),
        "Hyundai" to listOf("hyundai"),
        "Kia" to listOf("kia"),
        "Subaru" to listOf("subaru"),
        "Mazda" to listOf("mazda"),
        "Lexus" to listOf("lexus"),
        "Acura" to listOf("acura"),
        "Audi" to listOf("audi"),
        "BMW" to listOf("bmw"),
        "GMC" to listOf("gmc"),
        "Ram" to listOf("ram"),
        "Jeep" to listOf("jeep"),
        "Dodge" to listOf("dodge"),
        "Chrysler" to listOf("chrysler"),
        "Volvo" to listOf("volvo"),
        "Mini" to listOf("mini"),
        "Infiniti" to listOf("infiniti"),
        "Genesis" to listOf("genesis"),
        "Tesla" to listOf("tesla"),
        "Buick" to listOf("buick"),
        "Cadillac" to listOf("cadillac"),
        "Lincoln" to listOf("lincoln"),
        "Porsche" to listOf("porsche"),
        "Jaguar" to listOf("jaguar"),
        "Mitsubishi" to listOf("mitsubishi"),
        "Fiat" to listOf("fiat"),
    )

    fun parse(
        displayName: String,
        fullText: String,
    ): ParsedVehicleInfo? {
        val candidates = buildList {
            add(displayName.substringBeforeLast('.'))
            fullText
                .lines()
                .map(::normalizeLine)
                .filter { it.isNotBlank() }
                .take(20)
                .forEach(::add)
        }

        return candidates
            .mapNotNull(::parseCandidate)
            .maxByOrNull { score(it) }
    }

    private fun parseCandidate(candidate: String): ParsedVehicleInfo? {
        val normalized = normalizeLine(candidate)
        if (normalized.isBlank()) return null

        val year = yearRegex.find(normalized)?.value?.toIntOrNull()
        val lowercase = normalized.lowercase(Locale.US)
        val matchedMake = canonicalMakes.entries.firstOrNull { entry ->
            entry.value.any { alias ->
                Regex("""\b${Regex.escape(alias)}\b""").containsMatchIn(lowercase)
            }
        } ?: return null

        val makeAlias = matchedMake.value.first { alias ->
            Regex("""\b${Regex.escape(alias)}\b""").containsMatchIn(lowercase)
        }
        val suffix = lowercase.substringAfter(makeAlias, "")
        val cleanedTokens = suffix
            .replace(Regex("""[^a-z0-9\-/ ]"""), " ")
            .split(Regex("""\s+"""))
            .filter { token -> token.isNotBlank() }
            .takeWhile { token -> token !in stopWords }
            .take(4)

        if (cleanedTokens.isEmpty()) {
            return ParsedVehicleInfo(
                year = year,
                make = matchedMake.key,
                suggestedNickname = listOfNotNull(year?.toString(), matchedMake.key).joinToString(" ").trim(),
            )
        }

        val (modelTokens, trim) = splitModelAndTrim(cleanedTokens)
        val model = modelTokens.joinToString(" ") { it.toDisplayToken() }.trim()
        if (model.isBlank()) return null

        val suggestedNickname = listOfNotNull(
            year?.toString(),
            matchedMake.key,
            model,
        ).joinToString(" ").trim()

        return ParsedVehicleInfo(
            year = year,
            make = matchedMake.key,
            model = model,
            trim = trim,
            suggestedNickname = suggestedNickname,
        )
    }

    private fun splitModelAndTrim(tokens: List<String>): Pair<List<String>, String> {
        if (tokens.size <= 1) return tokens to ""

        val lastToken = tokens.last()
        return if (lastToken in trimHints || looksLikeTrim(lastToken)) {
            tokens.dropLast(1) to lastToken.toDisplayToken()
        } else {
            tokens to ""
        }
    }

    private fun looksLikeTrim(token: String): Boolean {
        return token.length <= 4 && token.any(Char::isLetter) && token.any(Char::isDigit).not()
    }

    private fun score(info: ParsedVehicleInfo): Int {
        var score = 0
        if (info.year != null) score += 3
        if (info.make.isNotBlank()) score += 3
        if (info.model.isNotBlank()) score += 4
        if (info.trim.isNotBlank()) score += 1
        return score
    }

    private fun normalizeLine(value: String): String =
        value
            .replace('_', ' ')
            .replace('-', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
}

private fun String.toDisplayToken(): String =
    split('/')
        .joinToString("/") { piece ->
            when {
                piece.length <= 3 -> piece.uppercase(Locale.US)
                else -> piece.replaceFirstChar { char ->
                    if (char.isLowerCase()) char.titlecase(Locale.US) else char.toString()
                }
            }
        }
