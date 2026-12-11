package com.example

import com.example.data.FpsOption
import com.example.data.NetworkPingStats
import com.example.data.PerformanceMode
import com.example.data.RamStats
import com.example.data.StoredBoosterPreferences
import com.example.data.ThermalState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `ram stats compute gb and avail mb accurately`() {
        val total = 8L * 1024L * 1024L * 1024L
        val avail = 3L * 1024L * 1024L * 1024L
        val used = total - avail
        val stats = RamStats(
            totalBytes = total,
            availBytes = avail,
            usedBytes = used,
            usagePercent = (used.toFloat() / total.toFloat()) * 100f,
        )

        assertEquals(8.0f, stats.totalGb, 0.01f)
        assertEquals(5.0f, stats.usedGb, 0.01f)
        assertEquals(3072L, stats.availMb)
    }

    @Test
    fun `performance modes expose distinct telemetry and lock behaviors`() {
        assertTrue(PerformanceMode.PRO_GAMING.prefersMaxRefreshRate)
        assertTrue(PerformanceMode.PRO_GAMING.prefersLowLatencyWifi)
        assertFalse(PerformanceMode.BALANCED.prefersMaxRefreshRate)
        assertFalse(PerformanceMode.THERMAL_GUARD.prefersMaxRefreshRate)
        assertTrue(PerformanceMode.PRO_GAMING.telemetryIntervalMs < PerformanceMode.BALANCED.telemetryIntervalMs)
    }

    @Test
    fun `default ping endpoints include valid hosts and ports`() {
        val endpoints = NetworkPingStats.DEFAULT_ENDPOINTS
        assertTrue(endpoints.size >= 3)
        assertTrue(endpoints.all { it.host.isNotBlank() && it.port > 0 })
    }

    @Test
    fun `thermal severity increases monotonically`() {
        assertTrue(ThermalState.NONE.severityIndex < ThermalState.LIGHT.severityIndex)
        assertTrue(ThermalState.LIGHT.severityIndex < ThermalState.MODERATE.severityIndex)
        assertTrue(ThermalState.MODERATE.severityIndex < ThermalState.SEVERE.severityIndex)
        assertTrue(ThermalState.SEVERE.severityIndex < ThermalState.CRITICAL.severityIndex)
    }

    @Test
    fun `fps option preserves hardware support flag`() {
        val unsupported = FpsOption(
            targetFps = 120,
            displayModeId = null,
            actualRefreshRateHz = 60f,
            isHardwareSupported = false,
            statusBadge = "UNSUPPORTED (60 Hz Max)",
            detailText = "Panel limit",
        )
        assertFalse(unsupported.isHardwareSupported)
    }

    @Test
    fun `symbolic key defaults to locked with V40E preset`() {
        val prefs = StoredBoosterPreferences()
        assertFalse(prefs.isSymbolicKeyUnlocked)
        assertEquals("V40E-PRO-KEY", prefs.symbolicKeyLabel)
    }
}
