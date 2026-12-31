package com.felixbrucker.simklcalendar

import com.felixbrucker.simklcalendar.data.model.MediaType
import com.felixbrucker.simklcalendar.data.network.TorrentProviderRegistry
import com.felixbrucker.simklcalendar.data.preferences.AutoDownloadPreferences
import com.felixbrucker.simklcalendar.data.preferences.TorrentProviderConfig
import com.felixbrucker.simklcalendar.data.preferences.defaultAnimeProviderConfigs
import com.felixbrucker.simklcalendar.data.preferences.defaultMovieProviderConfigs
import com.felixbrucker.simklcalendar.data.preferences.defaultTvProviderConfigs
import com.felixbrucker.torrent_search_api.ApiBayProvider
import com.felixbrucker.torrent_search_api.NekoBtProvider
import com.felixbrucker.torrent_search_api.NyaaProvider
import com.felixbrucker.torrent_search_api.TpbProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TorrentProviderConfigurationTest {

    @Test
    fun `registry stores providers in ID based map for O1 lookup`() {
        assertNotNull(TorrentProviderRegistry.getProviderInfo("tpb"))
        assertNotNull(TorrentProviderRegistry.getProviderInfo("apibay"))
        assertNotNull(TorrentProviderRegistry.getProviderInfo("nyaa"))
        assertNotNull(TorrentProviderRegistry.getProviderInfo("nekobt"))
        assertNull(TorrentProviderRegistry.getProviderInfo("unknown_provider"))

        assertEquals("The Pirate Bay", TorrentProviderRegistry.providersMap["tpb"]?.displayName)
        assertEquals(true, TorrentProviderRegistry.providersMap["nyaa"]?.isAnimeOnly)
        assertEquals(false, TorrentProviderRegistry.providersMap["apibay"]?.isAnimeOnly)
    }

    @Test
    fun `anime only providers are excluded from TV and MOVIE media types`() {
        val tvProviders = TorrentProviderRegistry.getAvailableProvidersForMediaType(MediaType.TV)
        val movieProviders = TorrentProviderRegistry.getAvailableProvidersForMediaType(MediaType.MOVIE)
        val animeProviders = TorrentProviderRegistry.getAvailableProvidersForMediaType(MediaType.ANIME)

        assertTrue(tvProviders.none { it.isAnimeOnly })
        assertTrue(movieProviders.none { it.isAnimeOnly })
        assertEquals(4, animeProviders.size)
    }

    @Test
    fun `createProvider instantiates providers with custom base URL`() {
        val tpbDefault = TorrentProviderRegistry.createProvider("tpb") as? TpbProvider
        assertNotNull(tpbDefault)

        val customUrl = "https://custom-tpb-mirror.org"
        val tpbCustom = TorrentProviderRegistry.createProvider("tpb", customBaseUrl = customUrl) as? TpbProvider
        assertNotNull(tpbCustom)
        assertEquals(customUrl, tpbCustom?.baseUrl)
    }

    @Test
    fun `createProvider prevents creating anime providers for non-anime media type`() {
        val nyaaTv = TorrentProviderRegistry.createProvider("nyaa", mediaType = MediaType.TV)
        assertNull(nyaaTv)

        val nyaaAnime = TorrentProviderRegistry.createProvider("nyaa", mediaType = MediaType.ANIME)
        assertTrue(nyaaAnime is NyaaProvider)
    }

    @Test
    fun `default preferences maintain current default setup`() {
        val prefs = AutoDownloadPreferences()

        assertEquals(defaultTvProviderConfigs, prefs.tvProviderConfigs)
        assertEquals(defaultAnimeProviderConfigs, prefs.animeProviderConfigs)
        assertEquals(defaultMovieProviderConfigs, prefs.movieProviderConfigs)

        // TV default has 2 enabled providers
        assertEquals(2, prefs.tvProviderConfigs.filter { it.enabled }.size)

        // Anime default has 2 enabled anime providers and 2 disabled general providers
        val enabledAnime = prefs.animeProviderConfigs.filter { it.enabled }
        assertEquals(2, enabledAnime.size)
        assertEquals(listOf("nyaa", "nekobt"), enabledAnime.map { it.id })
    }

    @Test
    fun `reordering providers persists custom provider order`() {
        val reorderedTv = listOf(
            TorrentProviderConfig(id = "apibay", enabled = true),
            TorrentProviderConfig(id = "tpb", enabled = true)
        )
        val prefs = AutoDownloadPreferences(tvProviderConfigs = reorderedTv)
        assertEquals(listOf("apibay", "tpb"), prefs.tvProviderConfigs.map { it.id })
    }
}
