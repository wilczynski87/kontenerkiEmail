package com.kontenery.service

object ClientGreeting {
    private val maleNamesEndingWithA = setOf(
        "kuba", "barnaba", "bonawentura", "kosma", "dyzma", "jarema", "zawisza", "lasota", "juda",
    )

    fun greeting(
        firstName: String?,
        pesel: String?,
        salutation: String?,
        companyName: String?,
    ): String {
        val stored = salutation?.trim().orEmpty()
        if (stored.startsWith("Panie ", ignoreCase = true) || stored.startsWith("Pani ", ignoreCase = true)) {
            return "Witam $stored,"
        }

        val name = firstName
            ?.trim()
            ?.substringBefore(" ")
            ?.takeIf { it.isNotBlank() }
        if (name != null) {
            val female = isFemale(name, pesel)
            val vocative = polishVocative(name, female)
            return if (female) "Witam Pani $vocative," else "Witam Panie $vocative,"
        }

        val company = companyName?.trim()?.takeIf { it.isNotBlank() }
        if (company != null) {
            return "Witam, $company,"
        }
        return "Drogi Kliencie,"
    }

    internal fun isFemale(firstName: String, pesel: String?): Boolean {
        val digits = pesel?.filter { it.isDigit() }.orEmpty()
        if (digits.length == 11) {
            return digits[9].digitToInt() % 2 == 0
        }
        val normalized = firstName.trim().lowercase()
        if (normalized in maleNamesEndingWithA) return false
        return normalized.endsWith("a")
    }

    internal fun polishVocative(firstName: String, female: Boolean): String {
        val trimmed = firstName.trim()
        if (trimmed.isEmpty()) return trimmed
        val lower = trimmed.lowercase()
        val vocativeLower = if (female) femaleVocative(lower) else maleVocative(lower)
        return restoreCapitalization(trimmed, vocativeLower)
    }

    private fun femaleVocative(name: String): String = when {
        name.endsWith("a") -> name.dropLast(1) + "o"
        else -> name
    }

    private fun maleVocative(name: String): String = when {
        name.endsWith("ek") && name.length > 2 -> name.dropLast(2) + "ku"
        name.endsWith("eł") -> name.dropLast(2) + "le"
        name.endsWith("ał") -> name.dropLast(2) + "ale"
        name.endsWith("a") -> name.dropLast(1) + "o"
        name.endsWith("r") -> name + "ze"
        name.endsWith("sz") || name.endsWith("cz") || name.endsWith("rz") ||
            name.endsWith("ż") || name.endsWith("dz") || name.endsWith("c") ||
            name.endsWith("k") || name.endsWith("g") || name.endsWith("j") -> name + "u"
        name.endsWith("ł") -> name.dropLast(1) + "le"
        else -> name + "e"
    }

    private fun restoreCapitalization(original: String, vocativeLower: String): String {
        if (original.all { !it.isLetter() || it.isUpperCase() }) {
            return vocativeLower.uppercase()
        }
        return vocativeLower.replaceFirstChar { it.uppercase() }
    }
}
