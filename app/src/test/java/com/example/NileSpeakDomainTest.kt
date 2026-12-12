package com.example

import com.example.data.model.CefrLevel
import com.example.data.model.ReviewItem
import com.example.data.seed.CurriculumRepository
import com.example.domain.PronunciationScorer
import com.example.domain.Sm2Scheduler
import com.example.domain.WordMatchStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NileSpeakDomainTest {

    @Test
    fun sm2Scheduler_progressesAndResetsCorrectly() {
        val baseItem = ReviewItem(
            id = "rev_1",
            userId = "u1",
            vocabId = "v1",
            word = "Hello",
            easeFactor = 2.5,
            intervalDays = 0L,
            repetitions = 0L,
        )

        val now = 1_700_000_000_000L
        val firstGood = Sm2Scheduler.schedule(baseItem, quality = 4, nowMillis = now)
        assertEquals(1L, firstGood.repetitions)
        assertEquals(1L, firstGood.intervalDays)
        assertEquals(0L, firstGood.wrongCountDelta)

        val afterFirst = baseItem.copy(
            easeFactor = firstGood.easeFactor,
            intervalDays = firstGood.intervalDays,
            repetitions = firstGood.repetitions,
        )
        val secondGood = Sm2Scheduler.schedule(afterFirst, quality = 5, nowMillis = now)
        assertEquals(2L, secondGood.repetitions)
        assertEquals(6L, secondGood.intervalDays)

        val afterSecond = afterFirst.copy(
            easeFactor = secondGood.easeFactor,
            intervalDays = secondGood.intervalDays,
            repetitions = secondGood.repetitions,
        )
        val lapsed = Sm2Scheduler.schedule(afterSecond, quality = 1, nowMillis = now)
        assertEquals(0L, lapsed.repetitions)
        assertEquals(0L, lapsed.intervalDays)
        assertEquals(1L, lapsed.wrongCountDelta)
        assertTrue(lapsed.dueAtMillis > now)
    }

    @Test
    fun pronunciationScorer_identifiesMatchedCloseAndMissedWords() {
        val exact = PronunciationScorer.evaluate(
            targetSentence = "Good morning my friend",
            spokenText = "Good morning my friend",
        )
        assertEquals(100, exact.score)
        assertTrue(exact.passed)
        assertTrue(exact.wordFeedback.all { it.status == WordMatchStatus.MATCHED })

        val partial = PronunciationScorer.evaluate(
            targetSentence = "I study English at university",
            spokenText = "I study at",
        )
        assertFalse(partial.passed)
        assertTrue(partial.wordFeedback.any { it.targetWord == "english" && it.status == WordMatchStatus.MISSED })
        assertTrue(partial.wordFeedback.any { it.targetWord == "study" && it.status == WordMatchStatus.MATCHED })
    }

    @Test
    fun curriculumRepository_providesCompleteCurriculumAndDictionaryLookup() {
        val a0Units = CurriculumRepository.unitsForLevel(CefrLevel.A0)
        val a1Units = CurriculumRepository.unitsForLevel(CefrLevel.A1)
        assertTrue(a0Units.size >= 2)
        assertTrue(a1Units.size >= 4)
        assertTrue(a0Units.sumOf { it.lessons.size } >= 7)
        assertTrue(a1Units.sumOf { it.lessons.size } >= 8)
        assertTrue(CurriculumRepository.allVocab.isNotEmpty())
        assertTrue(CurriculumRepository.placementQuestions.size == 8)
        assertTrue(CurriculumRepository.pronunciationDrills.isNotEmpty())

        assertNotNull(CurriculumRepository.lookupWord("university"))
        assertEquals(CefrLevel.A0, CurriculumRepository.evaluatePlacementLevel(1, CefrLevel.A0))
        assertEquals(CefrLevel.A1, CurriculumRepository.evaluatePlacementLevel(4, CefrLevel.A1))
        assertEquals(CefrLevel.A2, CurriculumRepository.evaluatePlacementLevel(6, CefrLevel.B1))
        assertEquals(CefrLevel.B1, CurriculumRepository.evaluatePlacementLevel(8, CefrLevel.B2))
    }
}
