package com.felixbrucker.simklcalendar.data.network

import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.torrent_search_api.ApiBayProvider
import com.felixbrucker.torrent_search_api.NekoBtProvider
import com.felixbrucker.torrent_search_api.NyaaProvider
import com.felixbrucker.torrent_search_api.TorrentProvider
import com.felixbrucker.torrent_search_api.TpbProvider

object TorrentProviderRegistry {
    const val ID_NYAA = "nyaa"
    const val ID_NEKOBT = "nekobt"
    const val ID_TPB = "tpb"
    const val ID_APIBAY = "apibay"

    data class ProviderInfo(
        val id: String,
        val displayName: String,
        val isAnimeOnly: Boolean,
        val hasConfiguration: Boolean,
        val defaultBaseUrl: String? = null,
        val availableBaseUrls: List<String> = emptyList()
    )

    val providersMap: Map<String, ProviderInfo> by lazy {
        listOf(
            ProviderInfo(
                id = ID_NYAA,
                displayName = "Nyaa",
                isAnimeOnly = true,
                hasConfiguration = false
            ),
            ProviderInfo(
                id = ID_NEKOBT,
                displayName = "NekoBT",
                isAnimeOnly = true,
                hasConfiguration = false
            ),
            ProviderInfo(
                id = ID_TPB,
                displayName = "The Pirate Bay",
                isAnimeOnly = false,
                hasConfiguration = true,
                defaultBaseUrl = TpbProvider.DEFAULT_BASE_URL,
                availableBaseUrls = listOf(TpbProvider.DEFAULT_BASE_URL) + TpbProvider.MIRRORS
            ),
            ProviderInfo(
                id = ID_APIBAY,
                displayName = "ApiBay",
                isAnimeOnly = false,
                hasConfiguration = true,
                defaultBaseUrl = ApiBayProvider.DEFAULT_BASE_URL,
                availableBaseUrls = listOf(ApiBayProvider.DEFAULT_BASE_URL)
            )
        ).associateBy { it.id }
    }

    val providers: List<ProviderInfo> get() = providersMap.values.toList()

    fun getProviderInfo(id: String): ProviderInfo? = providersMap[id]

    fun getAvailableProvidersForMediaType(mediaType: MediaType): List<ProviderInfo> {
        return if (mediaType == MediaType.ANIME) {
            providers
        } else {
            providers.filter { !it.isAnimeOnly }
        }
    }

    fun createProvider(id: String, customBaseUrl: String? = null, mediaType: MediaType? = null): TorrentProvider? {
        val info = getProviderInfo(id) ?: return null
        if (info.isAnimeOnly && mediaType != null && mediaType != MediaType.ANIME) {
            return null
        }
        val baseUrl = customBaseUrl?.trim()?.takeIf { it.isNotBlank() }
        return when (id) {
            ID_NYAA -> NyaaProvider()
            ID_NEKOBT -> NekoBtProvider()
            ID_TPB -> if (baseUrl != null) TpbProvider(baseUrl = baseUrl) else TpbProvider()
            ID_APIBAY -> if (baseUrl != null) ApiBayProvider(baseUrl = baseUrl) else ApiBayProvider()
            else -> null
        }
    }
}
