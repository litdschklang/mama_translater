package com.example.mama_translater.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TranslationDirectionTest {
    @Test
    fun testDirectionLanguages() {
        val zhToDe = TranslationDirection.CHINESE_TO_GERMAN
        assertEquals(Language.CHINESE, zhToDe.sourceLanguage)
        assertEquals(Language.GERMAN, zhToDe.targetLanguage)

        val deToZh = TranslationDirection.GERMAN_TO_CHINESE
        assertEquals(Language.GERMAN, deToZh.sourceLanguage)
        assertEquals(Language.CHINESE, deToZh.targetLanguage)
    }

    @Test
    fun testReverse() {
        assertEquals(TranslationDirection.GERMAN_TO_CHINESE, TranslationDirection.CHINESE_TO_GERMAN.reverse())
        assertEquals(TranslationDirection.CHINESE_TO_GERMAN, TranslationDirection.GERMAN_TO_CHINESE.reverse())
    }
}
