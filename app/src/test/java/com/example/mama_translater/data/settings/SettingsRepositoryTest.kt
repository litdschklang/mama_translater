package com.example.mama_translater.data.settings

import com.example.mama_translater.core.model.TranslationMode
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsRepositoryTest {

    @Test
    fun testDefaultValues() {
        assertEquals(28, SettingsRepository.DEFAULT_TEXT_SIZE)
        assertEquals(1.0f, SettingsRepository.DEFAULT_SPEED)
        assertEquals(TranslationMode.ONLINE, SettingsRepository.DEFAULT_MODE)
    }

    @Test
    fun testTextSizeBounds() {
        assertEquals(20, SettingsRepository.MIN_TEXT_SIZE)
        assertEquals(48, SettingsRepository.MAX_TEXT_SIZE)
    }

    @Test
    fun testNormalizeTextSize() {
        // Test rounding to nearest step of 2
        assertEquals(28, SettingsRepository.normalizeTextSize(27.6f))
        assertEquals(28, SettingsRepository.normalizeTextSize(28.4f))
        assertEquals(30, SettingsRepository.normalizeTextSize(29.1f))
        
        // Test bounds
        assertEquals(20, SettingsRepository.normalizeTextSize(15f))
        assertEquals(48, SettingsRepository.normalizeTextSize(100f))
        
        // Test specific steps
        assertEquals(20, SettingsRepository.normalizeTextSize(20f))
        assertEquals(22, SettingsRepository.normalizeTextSize(21f))
        assertEquals(22, SettingsRepository.normalizeTextSize(22f))
    }
}
