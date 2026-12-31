package com.felixbrucker.simklcalendar.data.util

import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.extensions.cleanedForUseAsPath
import com.felixbrucker.simklcalendar.extensions.takeWords
import java.util.Locale

data class MediaFilenameMetadata(
    val releaseGroup: String? = null,
    val title: String? = null,
    val episodeName: String? = null,
    val season: Int? = null,
    val episodeNumber: Int? = null,
    val episodeNumberString: String? = null,
    val quality: String? = null,
    val source: String? = null,
    val format: String? = null,
    val encoder: String? = null,
    val encoderExtras: String? = null,
    val audioEncoder: String? = null,
    val language: String? = null,
    val year: Int? = null,
    val extension: String? = null
)

object MediaFilenameParser {
    private val QUALITY_P_REGEX = Regex("""(?:\b|(?<=\[|_))(2160p|1440p|1080p|1080i|720p|576p|480p)(?:\b|(?=\]|_))""", RegexOption.IGNORE_CASE)
    private val QUALITY_K_REGEX = Regex("""(?:\b|(?<=\[|_))(4k|8k|2k)(?:\b|(?=\]|_))""", RegexOption.IGNORE_CASE)
    private val QUALITY_RESOLUTION_REGEX = Regex("""(?:\b|(?<=\[|_|\())(3840x2160|1920x1080|1280x720)(?:\b|(?=\]|_|\)))""", RegexOption.IGNORE_CASE)

    private val ENCODER_REGEX = Regex("""(?:\b|(?<=\[|_))(hevc|x265|h\.?265|avc|x264|h\.?264|av1|vp9|vp8|xvid|divx|vc-?1)(?:\b|(?=\]|_))""", RegexOption.IGNORE_CASE)
    private val AUDIO_ENCODER_REGEX = Regex(
        """(?<![A-Za-z0-9])((?:dts-?hd(?:[._ -]?(?:ma|hra))?|dts-?x|dts|truehd|e-?ac-?3|ddp|ac-?3|aac|flac|alac|opus|lpcm|pcm|mp[23]|vorbis|ogg)(?:[._ -]?(?:7\.1|5\.1|2\.1|2\.0|1\.0))?(?:[._ -]?atmos)?|dd(?:\+|[._ -]?(?:7\.1|5\.1|2\.1|2\.0|1\.0))(?:[._ -]?atmos)?|(?:7\.1|5\.1|2\.1|2\.0|1\.0))(?![A-Za-z0-9])""",
        RegexOption.IGNORE_CASE
    )

    private val STREAMING_SOURCES = listOf(
        "CR", "HIDIVE", "DSNP", "NF", "BILI", "ATVP", "AMZN", "HLU", "MAX", "HBO", "PCOK", "iT", "FUNI", "STAN", "IPTV", "iNTERNAL"
    )

    private val MEDIA_FORMATS = listOf(
        "WEB-DL", "WEBRip", "WEB-Rip", "WEB", "REMUX", "BluRay", "Blu-Ray", "BDRip", "BRRip", "DVDRip", "DVDR", "DVD", "HDTV", "PDTV", "Hybrid", "BD"
    )

    private val ENCODER_EXTRAS = listOf(
        "10Bit", "10bit", "10-bit", "Hi10p", "8bit", "HBR", "HDR10+", "HDR10Plus", "HDR10", "HDR", "DV", "DoVi"
    )

    private val KNOWN_LANG_CODES = setOf(
        "JPN", "ENG", "ITA", "GER", "FRE", "SPA", "RUS", "CHI", "ZHO", "KOR", "DUT", "POR", "POL"
    )

    private val SINGLE_LANGUAGES = listOf(
        "Multiple Subtitle", "Multi-Subs", "MultiSub", "Multi-Sub", "Multi", "MSubs",
        "English Dub", "FuniDub", "ENG-SUB", "TRUEFRENCH", "SUBFRENCH", "Dual-Audio", "Dubbed", "DUAL",
        "JAPANESE", "ENGLISH", "ITALIAN", "GERMAN", "FRENCH", "SPANISH", "RUSSIAN", "CHINESE", "KOREAN", "DUTCH", "PORTUGUESE", "POLISH", "NORDIC",
        "JPN", "ENG", "ITA", "GER", "FRE", "SPA", "RUS", "CHI", "ZHO", "KOR", "DUT", "POR", "POL"
    )

    private val SCENE_FLAGS = setOf(
        "PROPER", "REPACK", "REAL", "READNFO", "INTERNAL", "LIMITED", "EXTENDED", "UNRATED",
        "DIRECTORS", "CUT", "DC", "REMASTERED", "STV", "WORKPRINT", "RETAIL", "REGRADE", "3D",
        "COMPLETE", "PAL", "NTSC", "IMAX", "ENHANCED", "OPEN", "MATTE", "SDR", "HYBRID"
    )

    private val SEASON_EPISODE_REGEX = Regex("""\b[Ss](\d{1,2})[\s._-]*[Ee](\d{1,4})(?:[Ee]\d{1,4})?\b""")
    private val EPISODE_X_REGEX = Regex("""\b(\d{1,2})x(\d{1,4})\b""", RegexOption.IGNORE_CASE)
    private val EPISODE_ONLY_REGEX = Regex("""\b[Ee](\d{1,4})\b""")
    private val ANIME_EPISODE_REGEX = Regex("""(?:[_\s]+-\s+(?:[A-Za-z]+\s+)?|\b[Ss]eason\s+\d+\s+-\s+|[_\s]+[Ss]\d+\s*-?\s*|\[|[_\s]+)(\d{1,4})v?\d*(?:[_\s(\[]|\b)""")
    private val YEAR_REGEX = Regex("""\b(19\d\d|20\d\d)\b""")

    fun parse(filename: String): MediaFilenameMetadata {
        val extIndex = filename.lastIndexOf('.')
        val (stem, extension) = if (extIndex > 0 && extIndex < filename.length - 1) {
            Pair(filename.substring(0, extIndex), filename.substring(extIndex))
        } else {
            Pair(filename, null)
        }

        // 1. Release Group
        var releaseGroup: String? = null

        if (stem.startsWith("[")) {
            val firstCloseBrace = stem.indexOf(']')
            if (firstCloseBrace > 1) {
                val candidateGroup = stem.substring(1, firstCloseBrace).trim()
                if (!isKnownTag(candidateGroup)) {
                    releaseGroup = candidateGroup
                }
            }
        }

        if (releaseGroup == null) {
            val lastDashIndex = stem.lastIndexOf('-')
            if (lastDashIndex > 0 && lastDashIndex < stem.length - 1) {
                val endPart = stem.substring(lastDashIndex + 1).trim()
                if (!endPart.contains('[') && !endPart.contains(']') && endPart.matches(Regex("""[A-Za-z0-9_]+"""))) {
                    val upper = endPart.uppercase(Locale.ROOT)
                    val isQualityOrCodec = QUALITY_P_REGEX.matches(endPart) || QUALITY_K_REGEX.matches(endPart) || ENCODER_REGEX.matches(endPart) || AUDIO_ENCODER_REGEX.matches(endPart)
                    if (!isQualityOrCodec && upper !in MEDIA_FORMATS) {
                        releaseGroup = endPart
                    }
                }
            }
        }

        if (releaseGroup == null) {
            val tokens = stem.split(Regex("""[.\s\[\]()_]+""")).filter { it.isNotBlank() }
            for (i in tokens.indices.reversed()) {
                val token = tokens[i]
                if (isKnownTag(token)) {
                    continue
                }
                val hasMediaMetadataBefore = tokens.subList(0, i).any { isKnownTag(it) }
                if (hasMediaMetadataBefore && token.matches(Regex("""[A-Za-z0-9_]+"""))) {
                    releaseGroup = token
                    break
                }
            }
        }

        // 2. Season and Episode
        var season: Int? = null
        var episodeNumber: Int? = null
        var episodeNumberString: String? = null

        val seMatch = SEASON_EPISODE_REGEX.find(stem)
        val sxMatch = if (seMatch == null) EPISODE_X_REGEX.find(stem) else null

        if (seMatch != null) {
            season = seMatch.groupValues[1].toIntOrNull()
            episodeNumber = seMatch.groupValues[2].toIntOrNull()
            episodeNumberString = seMatch.groupValues[2]
        } else if (sxMatch != null) {
            season = sxMatch.groupValues[1].toIntOrNull()
            episodeNumber = sxMatch.groupValues[2].toIntOrNull()
            episodeNumberString = sxMatch.groupValues[2]
        } else {
            val epOnlyMatch = EPISODE_ONLY_REGEX.find(stem)
            if (epOnlyMatch != null) {
                episodeNumber = epOnlyMatch.groupValues[1].toIntOrNull()
                episodeNumberString = epOnlyMatch.groupValues[1]
            } else {
                val animeEpMatch = ANIME_EPISODE_REGEX.find(stem)
                if (animeEpMatch != null) {
                    val rawEp = animeEpMatch.groupValues[1]
                    episodeNumber = rawEp.toIntOrNull()
                    episodeNumberString = rawEp
                }
            }
        }

        // 3. Quality
        var quality: String? = null
        var qualityMatchRange: IntRange? = null

        val pQualityMatch = QUALITY_P_REGEX.find(stem)
        val resMatch = QUALITY_RESOLUTION_REGEX.find(stem)
        val kQualityMatch = QUALITY_K_REGEX.find(stem)

        if (pQualityMatch != null) {
            quality = pQualityMatch.value
            qualityMatchRange = pQualityMatch.range
        } else if (resMatch != null) {
            qualityMatchRange = resMatch.range
            quality = when (resMatch.value.lowercase(Locale.ROOT)) {
                "3840x2160" -> "2160p"
                "1920x1080" -> "1080p"
                "1280x720" -> "720p"
                else -> resMatch.value
            }
        } else if (kQualityMatch != null) {
            quality = kQualityMatch.value
            qualityMatchRange = kQualityMatch.range
        }

        // 4. Encoder
        val encoderMatch = ENCODER_REGEX.find(stem)
        val rawEncoder = encoderMatch?.value
        val encoder = when (rawEncoder?.lowercase(Locale.ROOT)) {
            "hevc", "x265", "h.265", "h265" -> "x265"
            "avc", "x264", "h.264", "h264" -> "x264"
            else -> rawEncoder
        }

        // 5. Encoder Extras
        val foundExtras = mutableListOf<Pair<IntRange, String>>()
        for (extraTag in ENCODER_EXTRAS) {
            val pattern = Regex("""(?:\b|(?<=\[|_))""" + Regex.escape(extraTag) + """(?:\b|(?=\]|_))""", RegexOption.IGNORE_CASE)
            val matches = pattern.findAll(stem)
            for (match in matches) {
                if (foundExtras.none { it.first.first <= match.range.last && match.range.first <= it.first.last }) {
                    foundExtras.add(Pair(match.range, match.value))
                }
            }
        }
        val encoderExtras = if (foundExtras.isNotEmpty()) {
            foundExtras.sortBy { it.first.first }
            foundExtras.joinToString(" ") { it.second }
        } else {
            null
        }

        // 5b. Audio Encoder
        val audioEncoder = AUDIO_ENCODER_REGEX.find(stem)?.value

        // 6. Source & Format
        var source: String? = null
        var format: String? = null

        for (srcTag in STREAMING_SOURCES) {
            if (releaseGroup != null && srcTag.equals(releaseGroup, ignoreCase = true)) {
                continue
            }
            val pattern = Regex("""(?:\b|(?<=\[|_))""" + Regex.escape(srcTag) + """(?:\b|(?=\]|_))""", RegexOption.IGNORE_CASE)
            val match = pattern.find(stem)
            if (match != null) {
                source = match.value
                break
            }
        }

        for (fmtTag in MEDIA_FORMATS) {
            val pattern = Regex("""(?:\b|(?<=\[|_))""" + Regex.escape(fmtTag) + """(?:\b|(?=\]|_))""", RegexOption.IGNORE_CASE)
            val match = pattern.find(stem)
            if (match != null) {
                val matched = match.value
                if (source != null && !matched.equals(source, ignoreCase = true)) {
                    format = matched
                } else if (source == null) {
                    format = matched
                }
                break
            }
        }

        // 7. Year
        var year: Int? = null
        val yearMatches = YEAR_REGEX.findAll(stem)
        for (match in yearMatches) {
            val candidateYear = match.value.toIntOrNull()
            if (candidateYear != null && (quality == null || !match.value.contains(quality))) {
                year = candidateYear
            }
        }

        // 8. Language
        var language: String? = null

        val compoundLangMatches = Regex("""\b([A-Za-z]{3}(?:\.[A-Za-z]{3})+)\b""").findAll(stem)
        for (match in compoundLangMatches) {
            val parts = match.value.split('.')
            if (parts.all { it.uppercase(Locale.ROOT) in KNOWN_LANG_CODES }) {
                language = match.value
                break
            }
        }

        if (language == null) {
            var minLangStart = Int.MAX_VALUE
            var maxMatchLength = 0
            for (lang in SINGLE_LANGUAGES) {
                val pattern = Regex("""(?:\b|(?<=\[|_))""" + Regex.escape(lang) + """(?:\b|(?=\]|_))""", RegexOption.IGNORE_CASE)
                val match = pattern.find(stem)
                if (match != null) {
                    if (match.range.first < minLangStart || (match.range.first == minLangStart && match.value.length > maxMatchLength)) {
                        minLangStart = match.range.first
                        maxMatchLength = match.value.length
                        language = match.value
                    }
                }
            }
        }

        // 9. Episode Name
        var episodeName: String? = null
        if (seMatch != null && qualityMatchRange != null) {
            val seEnd = seMatch.range.last + 1
            val qStart = qualityMatchRange.first
            if (qStart > seEnd) {
                val segmentBetween = stem.substring(seEnd, qStart).trim('.', ' ', '-')
                if (!segmentBetween.contains('[') && !segmentBetween.contains(']') && segmentBetween.isNotBlank() && !isKnownTag(segmentBetween)) {
                    val cleanSegment = segmentBetween.replace('.', ' ').replace('_', ' ').trim()
                    if (cleanSegment.isNotBlank() && !cleanSegment.matches(Regex("""\d{4}"""))) {
                        episodeName = cleanSegment
                    }
                }
            }
        }

        // 10. Title
        var title: String? = null
        if (releaseGroup != null && stem.startsWith("[$releaseGroup]")) {
            val afterGroup = stem.substring("[$releaseGroup]".length).trim()
            if (afterGroup.startsWith("[")) {
                val closeBracket = afterGroup.indexOf(']')
                if (closeBracket > 1) {
                    val candidateTitle = afterGroup.substring(1, closeBracket).trim()
                    if (!isKnownTag(candidateTitle)) {
                        title = candidateTitle.replace('_', ' ')
                    }
                }
            }
            if (title == null) {
                val animeEpIndex = ANIME_EPISODE_REGEX.find(afterGroup)?.range?.first ?: -1
                val seIndex = SEASON_EPISODE_REGEX.find(afterGroup)?.range?.first ?: -1
                val bracketIndex = afterGroup.indexOf('[')
                val parenIndex = afterGroup.indexOf('(')
                val cutIndex = listOf(animeEpIndex, seIndex, bracketIndex, parenIndex).filter { it >= 0 }.minOrNull() ?: -1

                var rawTitle = if (cutIndex > 0) {
                    afterGroup.substring(0, cutIndex).trim(' ', '-', '_', '.')
                } else {
                    afterGroup.trim(' ', '-', '_', '.')
                }
                rawTitle = rawTitle.replace(Regex("""\s*\([Mm]ovie\s+\d{4}\)"""), "")
                if (rawTitle.isNotBlank()) {
                    title = rawTitle.replace('.', ' ').replace('_', ' ').trim()
                }
            }
        } else {
            val candidates = mutableListOf<Int>()
            if (seMatch != null) candidates.add(seMatch.range.first)
            if (sxMatch != null) candidates.add(sxMatch.range.first)
            val epOnlyMatch = EPISODE_ONLY_REGEX.find(stem)
            if (epOnlyMatch != null) candidates.add(epOnlyMatch.range.first)
            if (qualityMatchRange != null) candidates.add(qualityMatchRange.first)
            if (year != null) {
                val yearMatch = YEAR_REGEX.find(stem)
                if (yearMatch != null) {
                    candidates.add(yearMatch.range.first)
                }
            }
            if (releaseGroup != null && !stem.startsWith("[$releaseGroup]")) {
                val rgIndex = stem.lastIndexOf(releaseGroup)
                if (rgIndex > 0) {
                    candidates.add(rgIndex)
                }
            }

            val cutIndex = candidates.filter { it > 0 }.minOrNull() ?: -1

            if (cutIndex > 0) {
                val rawTitle = stem.substring(0, cutIndex).trim('.', ' ', '_', '-')
                title = rawTitle.replace('.', ' ').replace('_', ' ').trim()
            } else {
                title = stem.replace('.', ' ').replace('_', ' ').trim()
            }
        }

        return MediaFilenameMetadata(
            releaseGroup = releaseGroup,
            title = title,
            episodeName = episodeName,
            season = season,
            episodeNumber = episodeNumber,
            episodeNumberString = episodeNumberString,
            quality = quality,
            source = source,
            format = format,
            encoder = encoder,
            encoderExtras = encoderExtras,
            audioEncoder = audioEncoder,
            language = language,
            year = year,
            extension = extension
        )
    }

    private fun isKnownTag(tag: String): Boolean {
        val upper = tag.uppercase(Locale.ROOT)
        return upper in STREAMING_SOURCES ||
            upper in MEDIA_FORMATS ||
            upper in ENCODER_EXTRAS ||
            upper in SCENE_FLAGS ||
            QUALITY_P_REGEX.matches(tag) ||
            QUALITY_K_REGEX.matches(tag) ||
            QUALITY_RESOLUTION_REGEX.matches(tag) ||
            ENCODER_REGEX.matches(tag) ||
            AUDIO_ENCODER_REGEX.matches(tag) ||
            tag.matches(Regex("""[0-9A-Fa-f]{8}""")) ||
            YEAR_REGEX.matches(tag) ||
            SEASON_EPISODE_REGEX.matches(tag) ||
            EPISODE_X_REGEX.matches(tag) ||
            EPISODE_ONLY_REGEX.matches(tag) ||
            upper in KNOWN_LANG_CODES ||
            upper in SINGLE_LANGUAGES.map { it.uppercase(Locale.ROOT) }
    }
}

object MediaFilenameFormatter {
    fun formatCompletedFilename(
        template: String,
        metadata: MediaFilenameMetadata,
        mediaType: MediaType,
        useDotsInsteadOfSpaces: Boolean,
        dbTitle: String? = null,
        dbTitleRomaji: String? = null,
        dbSeason: Int? = null,
        dbEpisodeNumber: Int? = null,
        dbEpisodeTitle: String? = null,
        dbYear: Int? = null
    ): String {
        val title = (dbTitle?.ifBlank { null } ?: metadata.title ?: "").cleanedForUseAsPath().trim()
        val titleRomaji = (dbTitleRomaji?.ifBlank { null } ?: dbTitle?.ifBlank { null } ?: metadata.title ?: "").cleanedForUseAsPath().trim()

        val fullResult = formatCompletedFilenameInternal(
            template = template,
            metadata = metadata,
            mediaType = mediaType,
            useDotsInsteadOfSpaces = useDotsInsteadOfSpaces,
            titleVal = title,
            titleRomajiVal = titleRomaji,
            dbSeason = dbSeason,
            dbEpisodeNumber = dbEpisodeNumber,
            dbEpisodeTitle = dbEpisodeTitle,
            dbYear = dbYear
        )

        val hasTitleEllipsed = template.contains("{TITLE_ELLIPSED}")
        val hasRomajiEllipsed = template.contains("{TITLE_ROMAJI_ELLIPSED}")

        if ((!hasTitleEllipsed && !hasRomajiEllipsed) || fullResult.length <= 127) {
            return fullResult
        }

        var bestResult = fullResult
        var currentTitleVal = title

        if (hasTitleEllipsed && title.isNotEmpty()) {
            for (len in title.length - 1 downTo 1) {
                val candidateTitle = title.take(len).trimEnd('.', ' ', '…') + "…"
                val candidateResult = formatCompletedFilenameInternal(
                    template = template,
                    metadata = metadata,
                    mediaType = mediaType,
                    useDotsInsteadOfSpaces = useDotsInsteadOfSpaces,
                    titleVal = candidateTitle,
                    titleRomajiVal = titleRomaji,
                    dbSeason = dbSeason,
                    dbEpisodeNumber = dbEpisodeNumber,
                    dbEpisodeTitle = dbEpisodeTitle,
                    dbYear = dbYear
                )
                bestResult = candidateResult
                currentTitleVal = candidateTitle
                if (candidateResult.length <= 127) {
                    break
                }
            }
        }

        if (hasRomajiEllipsed && titleRomaji.isNotEmpty() && bestResult.length > 127) {
            for (len in titleRomaji.length - 1 downTo 1) {
                val candidateRomaji = titleRomaji.take(len).trimEnd('.', ' ', '…') + "…"
                val candidateResult = formatCompletedFilenameInternal(
                    template = template,
                    metadata = metadata,
                    mediaType = mediaType,
                    useDotsInsteadOfSpaces = useDotsInsteadOfSpaces,
                    titleVal = currentTitleVal,
                    titleRomajiVal = candidateRomaji,
                    dbSeason = dbSeason,
                    dbEpisodeNumber = dbEpisodeNumber,
                    dbEpisodeTitle = dbEpisodeTitle,
                    dbYear = dbYear
                )
                bestResult = candidateResult
                if (candidateResult.length <= 127) {
                    break
                }
            }
        }

        return bestResult
    }

    private fun formatCompletedFilenameInternal(
        template: String,
        metadata: MediaFilenameMetadata,
        mediaType: MediaType,
        useDotsInsteadOfSpaces: Boolean,
        titleVal: String,
        titleRomajiVal: String,
        dbSeason: Int? = null,
        dbEpisodeNumber: Int? = null,
        dbEpisodeTitle: String? = null,
        dbYear: Int? = null
    ): String {
        val titleShort = titleVal.takeWords(5)
        val titleRomajiShort = titleRomajiVal.takeWords(5)

        val season = (dbSeason ?: metadata.season)?.toString() ?: ""
        val epNum = dbEpisodeNumber ?: metadata.episodeNumber
        val episodeNumber = if (epNum != null) {
            if (epNum < 10 && metadata.episodeNumberString != null && metadata.episodeNumberString.length >= 2) {
                metadata.episodeNumberString
            } else {
                String.format(Locale.US, "%02d", epNum)
            }
        } else {
            metadata.episodeNumberString ?: ""
        }

        val sInt = dbSeason ?: metadata.season
        val eInt = dbEpisodeNumber ?: metadata.episodeNumber
        val seasonEpisodeSlug = if (sInt != null && eInt != null) {
            String.format(Locale.US, "S%02dE%02d", sInt, eInt)
        } else if (eInt != null) {
            String.format(Locale.US, "E%02d", eInt)
        } else {
            ""
        }

        val episodeName = (dbEpisodeTitle?.ifBlank { null } ?: metadata.episodeName ?: "").cleanedForUseAsPath().trim()
        val year = (dbYear ?: metadata.year)?.toString() ?: ""
        val releaseGroup = (metadata.releaseGroup?.ifBlank { null } ?: "Unknown").cleanedForUseAsPath().trim()
        val quality = (metadata.quality ?: "").cleanedForUseAsPath().trim()
        val source = (metadata.source ?: "").cleanedForUseAsPath().trim()
        val format = (metadata.format ?: "").cleanedForUseAsPath().trim()

        val rawEncoder = metadata.encoder ?: ""
        val mappedEncoder = when (rawEncoder.lowercase(Locale.ROOT)) {
            "hevc", "x265", "h.265", "h265" -> "x265"
            "avc", "x264", "h.264", "h264" -> "x264"
            else -> rawEncoder
        }
        val encoderDisplay = when (mappedEncoder) {
            "x264" -> if (mediaType == MediaType.ANIME) "AVC" else "x264"
            "x265" -> if (mediaType == MediaType.ANIME) "HEVC" else "x265"
            else -> mappedEncoder
        }.cleanedForUseAsPath().trim()

        val encoderExtras = (metadata.encoderExtras ?: "").cleanedForUseAsPath().trim()
        val audioEncoder = (metadata.audioEncoder ?: "").cleanedForUseAsPath().trim()
        val language = (metadata.language ?: "").cleanedForUseAsPath().trim()

        var result = template
            .replace("{RELEASE_GROUP}", releaseGroup)
            .replace("{TITLE_ELLIPSED}", titleVal)
            .replace("{TITLE}", titleVal)
            .replace("{TITLE_SHORT}", titleShort)
            .replace("{TITLE_ROMAJI_ELLIPSED}", titleRomajiVal)
            .replace("{TITLE_ROMAJI}", titleRomajiVal)
            .replace("{TITLE_ROMAJI_SHORT}", titleRomajiShort)
            .replace("{SEASON}", season)
            .replace("{EPISODE_NUMBER}", episodeNumber)
            .replace("{SEASON_EPISODE_SLUG}", seasonEpisodeSlug)
            .replace("{EPISODE_NAME}", episodeName)
            .replace("{QUALITY}", quality)
            .replace("{SOURCE}", source)
            .replace("{FORMAT}", format)
            .replace("{ENCODER}", encoderDisplay)
            .replace("{ENCODER_EXTRAS}", encoderExtras)
            .replace("{AUDIO_ENCODER}", audioEncoder)
            .replace("{LANGUAGE}", language)
            .replace("{YEAR}", year)

        // Clean up empty bracket pairs or extra spaces inside brackets/parens
        result = Regex("""\[\s*]""").replace(result, "")
        result = Regex("""\[\s+""").replace(result, "[")
        result = Regex("""\s+]""").replace(result, "]")
        result = Regex("""\(\s*\)""").replace(result, "")
        result = Regex("""\(\s+""").replace(result, "(")
        result = Regex("""\s+\)""").replace(result, ")")

        // Clean up consecutive dots, spaces, or dangling hyphens
        result = Regex("""\s+""").replace(result, " ")
        result = Regex("""\.\.+""").replace(result, ".")
        result = Regex("""\.\s*-\s*\.""").replace(result, "-")
        result = Regex("""\.-""").replace(result, "-")
        result = Regex("""-\.""").replace(result, "-")
        result = result.trim(' ', '.')

        if (useDotsInsteadOfSpaces) {
            result = result.replace(' ', '.')
            result = Regex("""\.\.+""").replace(result, ".")
        }

        val ext = metadata.extension ?: ""
        return result + ext
    }
}
