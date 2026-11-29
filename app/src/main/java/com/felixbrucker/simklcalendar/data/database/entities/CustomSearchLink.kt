package com.felixbrucker.simklcalendar.data.database.entities

import androidx.core.net.toUri
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.util.formatTwoDigits
import com.squareup.moshi.JsonClass

@Entity(
    tableName = "custom_search_links",
    indices = [
        Index(value = ["position"])
    ]
)
@JsonClass(generateAdapter = true)
data class CustomSearchLink(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val subtitle: String? = null,
    val urlTemplate: String,
    val associatedTypes: List<MediaType> = listOf(MediaType.TV, MediaType.ANIME, MediaType.MOVIE),
    @ColumnInfo(defaultValue = "0") val position: Int = 0
) {
    fun buildUrl(
        title: String,
        titleRomaji: String?,
        type: MediaType,
        season: Int? = null,
        episode: Int? = null,
    ): String {
        val encodedTitle = try {
            java.net.URLEncoder.encode(title, "UTF-8")
        } catch (_: Exception) {
            title
        }

        val rawRomajiTitle = titleRomaji?.takeIf { it.isNotBlank() } ?: title
        val encodedRomajiTitle = try {
            java.net.URLEncoder.encode(rawRomajiTitle, "UTF-8")
        } catch (_: Exception) {
            rawRomajiTitle
        }

        val seasonNumStr = season?.toString() ?: ""
        val episodeNumStr = episode?.toString() ?: ""

        val seasonSlugStr = if (type == MediaType.MOVIE) {
            ""
        } else if (season != null && season > 0) {
            "S${formatTwoDigits(season)}"
        } else {
            ""
        }

        val episodeSlugStr = if (type == MediaType.MOVIE) {
            ""
        } else if (season != null && episode != null) {
            "S${formatTwoDigits(season)}E${formatTwoDigits(episode)}"
        } else if (episode != null) {
            "E${formatTwoDigits(episode)}"
        } else {
            ""
        }

        val sb = StringBuilder(urlTemplate.length + 32)
        var i = 0
        val len = urlTemplate.length

        while (i < len) {
            val braceIndex = urlTemplate.indexOf('{', i)
            if (braceIndex == -1) {
                sb.append(urlTemplate, i, len)
                break
            }

            sb.append(urlTemplate, i, braceIndex)
            val closeBraceIndex = urlTemplate.indexOf('}', braceIndex + 1)
            if (closeBraceIndex == -1) {
                sb.append(urlTemplate, braceIndex, len)
                break
            }

            val placeholder = urlTemplate.substring(braceIndex + 1, closeBraceIndex)
            when (placeholder.uppercase()) {
                "TITLE_ROMAJI_URL_ENCODED" -> sb.append(encodedRomajiTitle)
                "TITLE_URL_ENCODED" -> sb.append(encodedTitle)
                "TITLE_ROMAJI" -> sb.append(rawRomajiTitle)
                "TITLE" -> sb.append(title)
                "EPISODE_SLUG" -> sb.append(episodeSlugStr)
                "SEASON_SLUG" -> sb.append(seasonSlugStr)
                "SEASON" -> sb.append(seasonNumStr)
                "EPISODE" -> sb.append(episodeNumStr)
                else -> sb.append(urlTemplate, braceIndex, closeBraceIndex + 1)
            }
            i = closeBraceIndex + 1
        }

        val trimmed = sb.toString().trim()
        return if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    fun extractDomain(): String {
        return try {
            val cleanUrl = if (urlTemplate.startsWith("http://", ignoreCase = true) || urlTemplate.startsWith("https://", ignoreCase = true)) {
                urlTemplate
            } else {
                "https://$urlTemplate"
            }
            val uri = cleanUrl.toUri()
            val host = uri.host ?: ""
            host.ifBlank { cleanUrl.substringBefore("/").substringBefore("?") }
        } catch (_: Exception) {
            urlTemplate.substringBefore("/").substringBefore("?")
        }
    }

    fun getFaviconUrl(): String {
        val domain = extractDomain()
        return "https://www.google.com/s2/favicons?domain=$domain&sz=64"
    }
}
