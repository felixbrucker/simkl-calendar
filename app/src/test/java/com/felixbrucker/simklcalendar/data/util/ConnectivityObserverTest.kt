package com.felixbrucker.simklcalendar.data.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectivityObserverTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var contextMock: Context
    private lateinit var connectivityManagerMock: ConnectivityManager

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        contextMock = mockk(relaxed = true)
        connectivityManagerMock = mockk(relaxed = true)
        every { contextMock.getSystemService(Context.CONNECTIVITY_SERVICE) } returns connectivityManagerMock
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testIsOnlineReturnsFalseWhenNoActiveNetwork() {
        every { connectivityManagerMock.activeNetwork } returns null

        val observer = ConnectivityObserver(contextMock, testScope)
        assertFalse(observer.isOnline)
        assertFalse(observer.isOnlineFlow.value)
    }

    @Test
    fun testIsOnlineReturnsTrueWhenInternetCapabilityPresent() {
        val network = mockk<Network>()
        val capabilities = mockk<NetworkCapabilities>()
        every { connectivityManagerMock.activeNetwork } returns network
        every { connectivityManagerMock.getNetworkCapabilities(network) } returns capabilities
        every { capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) } returns true

        val observer = ConnectivityObserver(contextMock, testScope)
        assertTrue(observer.isOnline)
        assertTrue(observer.isOnlineFlow.value)
    }
}
