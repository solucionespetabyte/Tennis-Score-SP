package com.example.data.model

import java.text.Collator
import java.util.Locale

data class CountryOption(
    val code: String,
    val name: String,
    val flagEmoji: String,
)

private val VALID_ISO_COUNTRIES: Set<String> by lazy {
    Locale.getISOCountries().map { it.uppercase(Locale.US) }.toSet()
}

fun normalizeCountryCode(raw: String?): String? {
    val clean = raw?.trim()?.uppercase(Locale.US) ?: return null
    if (clean.length != 2) return null
    return clean.takeIf { it in VALID_ISO_COUNTRIES }
}

fun countryCodeToFlagEmoji(rawCode: String?): String? {
    val code = normalizeCountryCode(rawCode) ?: return null
    val first = Character.codePointAt(code, 0) - 'A'.code + 0x1F1E6
    val second = Character.codePointAt(code, 1) - 'A'.code + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

fun countryDisplayName(rawCode: String?, locale: Locale = Locale.getDefault()): String? {
    val code = normalizeCountryCode(rawCode) ?: return null
    val name = Locale.Builder().setRegion(code).build().getDisplayCountry(locale)
    return name.takeIf { it.isNotBlank() && !it.equals(code, ignoreCase = true) } ?: code
}

fun getLocalizedCountries(locale: Locale = Locale.getDefault()): List<CountryOption> {
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
    return Locale.getISOCountries()
        .mapNotNull { raw ->
            val code = normalizeCountryCode(raw) ?: return@mapNotNull null
            val flag = countryCodeToFlagEmoji(code) ?: return@mapNotNull null
            val name = countryDisplayName(code, locale) ?: code
            CountryOption(code = code, name = name, flagEmoji = flag)
        }
        .sortedWith { a, b -> collator.compare(a.name, b.name) }
}
