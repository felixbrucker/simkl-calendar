package com.felixbrucker.simklcalendar.extensions

import android.text.Html.FROM_HTML_MODE_LEGACY
import android.text.Html.fromHtml
import com.felixbrucker.simklcalendar.data.database.entities.ItemDownloadSettings
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.util.PosterSize

/**
 * Extension method on String to convert a Simkl poster fragment to a full poster URL.
 * The suffix is determined by [com.felixbrucker.simklcalendar.data.util.PosterSize] and the extension is always .webp.
 */
fun String?.toPosterUrl(size: PosterSize = PosterSize.COMPACT): String {
    if (this == null) {
        // No pic is a special case, it has only a few variations and uses .png
        val suffix = when(size) {
            PosterSize.COMPACT -> size.suffix
            else -> ""
        }
        return "https://simkl.in/poster_no_pic$suffix.png"
    }

    return "https://simkl.in/posters/${this}${size.suffix}.webp"
}

fun String.unescapeHtml(): String {
    return fromHtml(this, FROM_HTML_MODE_LEGACY).toString()
}

private val INVALID_CHARACTERS_FOR_PATH = listOf(
    ":",
    "|",
    "\"",
    "*",
    "/",
    "<",
    ">",
    "?",
)

private val MULTIPLE_WHITESPACES_REGEX = Regex("\\s+")

fun String.cleanedForUseAsPath(): String {
    var result = this
    for (invalidCharacter in INVALID_CHARACTERS_FOR_PATH) {
        result = result.replace(invalidCharacter, "")
    }

    return result.replace(MULTIPLE_WHITESPACES_REGEX, " ")
}

private val QUOTES_AND_BRACKETS_REGEX = Regex("""['"‘’“”`()\[\]{}⟨⟩「」『』【】〔〕（）«»]""")
private val NON_ALPHANUMERIC_SPACE_OR_DASH_REGEX = Regex("""[^\p{L}\p{N}\s\-\u2010\u2013\u2014\u2015]""")
private val WHITESPACE_REGEX = Regex("""\s+""")

private val JAPANESE_PARTICLES = setOf(
    "wa", "ga", "o", "wo", "ni", "de", "no", "to", "mo", "ka", "ha", "ya", "e",
    "kara", "made", "yori"
)

/**
 * Normalizes an anime title for search queries by:
 * - Omitting quotes and surrounding brackets/delimiters
 * - Stripping colons, tildes, slashes, exclamation marks, and other punctuation/symbols
 * - Preserving internal word hyphens/dashes while omitting standalone dashes
 * - Dropping common standalone Japanese particles
 * - Cleaning extra whitespace
 */
fun String.toNormalizedAnimeTitle(): String {
    val withoutQuotesOrBrackets = replace(QUOTES_AND_BRACKETS_REGEX, "")
    val replacedSpecialChars = withoutQuotesOrBrackets.replace(NON_ALPHANUMERIC_SPACE_OR_DASH_REGEX, " ")
    val words = replacedSpecialChars.split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
    if (words.isEmpty()) {
        return this.trim()
    }

    val wordTokens = words.filter { token -> token.any { it.isLetterOrDigit() } }

    val filteredWords = wordTokens.filter { word ->
        word.lowercase() !in JAPANESE_PARTICLES
    }

    val finalWords = filteredWords.ifEmpty { wordTokens.ifEmpty { words } }
    return finalWords.joinToString(" ")
}

fun String.asSearchTitleWithSeason(season: Int, type: MediaType, settings: ItemDownloadSettings?): String {
    val searchSeason = settings?.seasonOverrides?.get(season) ?: season
    return when(type) {
        MediaType.ANIME -> "$this ${searchSeason.toAnimeSeasonTokens()}"
        MediaType.TV -> "$this ${searchSeason.toTvSeasonTokens()}"
        MediaType.MOVIE -> this
    }
}

private val seasonSuffixRegex = Regex("""(?i)[\s:-]*(?:\(season\s+\d+\)|season\s+\d+)\s*$""")
fun String?.stripSeasonSuffix(): String? {
    if (isNullOrBlank()) return null

    return replace(seasonSuffixRegex, "")
        .trim()
        .ifBlank { null }
}
