package com.example.data.seed

import com.example.data.model.CefrLevel
import com.example.data.model.LessonInfo
import com.example.data.model.PlacementQuestion
import com.example.data.model.PronunciationDrill
import com.example.data.model.UnitInfo
import com.example.data.model.VocabItem

object CurriculumRepository {
    val allVocab: List<VocabItem> by lazy {
        SeedA0Curriculum.vocab + SeedA1Curriculum.vocab + SeedHigherLevelsAndExtras.extraVocab
    }

    val allUnits: List<UnitInfo> by lazy {
        SeedA0Curriculum.units + SeedA1Curriculum.units + SeedHigherLevelsAndExtras.higherUnits
    }

    val placementQuestions: List<PlacementQuestion>
        get() = SeedHigherLevelsAndExtras.placementQuestions

    val pronunciationDrills: List<PronunciationDrill>
        get() = SeedHigherLevelsAndExtras.pronunciationDrills

    fun unitsForLevel(level: CefrLevel): List<UnitInfo> =
        allUnits.filter { it.levelId == level.code }.sortedBy { it.orderIndex }

    fun lessonById(lessonId: String): LessonInfo? =
        allUnits.asSequence().flatMap { it.lessons.asSequence() }.firstOrNull { it.id == lessonId }

    fun vocabById(vocabId: String): VocabItem? =
        allVocab.firstOrNull { it.id == vocabId }

    fun lookupWord(rawToken: String): VocabItem? {
        val cleaned = rawToken.lowercase().replace(Regex("[^a-z]"), "").trim()
        if (cleaned.isBlank()) return null
        return allVocab.firstOrNull { item ->
            item.word.lowercase().split(" ", "/").any { part ->
                part.replace(Regex("[^a-z]"), "") == cleaned
            }
        } ?: fallbackCommonWord(cleaned)
    }

    private fun fallbackCommonWord(cleaned: String): VocabItem? {
        val quickDict = mapOf(
            "university" to Triple("جامعة", "/ˌjuːnɪˈvɜːrsəti/", "حرف u الأول ينطق يو."),
            "english" to Triple("اللغة الإنجليزية", "/ˈɪŋɡlɪʃ/", "sh تنطق ش."),
            "egypt" to Triple("مصر", "/ˈiːdʒɪpt/", "g تنطق ج معطشة."),
            "cairo" to Triple("القاهرة", "/ˈkaɪroʊ/", "تبدأ بصوت K."),
            "morning" to Triple("صباح", "/ˈmɔːrnɪŋ/", "g الأخيرة خفيفة جداً."),
            "tea" to Triple("شاي", "/tiː/", "مد طويل لحرف الياء."),
            "blue" to Triple("أزرق", "/bluː/", "e الأخيرة صامتة."),
            "good" to Triple("جيد", "/ɡʊd/", "ضمة خفيفة وسريعة."),
            "meet" to Triple("يقابل", "/miːt/", "ee مد طويل."),
            "speak" to Triple("يتحدث", "/spiːk/", "ابدأ بـ sp مباشرة دون كسرة قبلها."),
            "practice" to Triple("يمارس / تدريب", "/ˈpræktɪs/", "ركز على هواء الـ P."),
            "fluently" to Triple("بطلاقة", "/ˈfluːəntli/", "u تنطق مثل الواو الممدودة."),
        )
        val hit = quickDict[cleaned] ?: return null
        return VocabItem(
            id = "dict_$cleaned",
            word = cleaned.replaceFirstChar { it.uppercase() },
            ipa = hit.second,
            meaningAr = hit.first,
            exampleEn = "Practice using \"$cleaned\" in a short sentence.",
            exampleAr = "تدرب على استخدام \"$cleaned\" في جملة قصيرة.",
            soundTipAr = hit.third,
            emoji = "🔤",
            levelId = "A1",
            unitId = "dict",
        )
    }

    fun evaluatePlacementLevel(correctCount: Int, highestLevelPassed: CefrLevel): CefrLevel {
        return when {
            correctCount >= 7 && highestLevelPassed.orderIndex >= CefrLevel.B2.orderIndex -> CefrLevel.B1
            correctCount >= 5 && highestLevelPassed.orderIndex >= CefrLevel.B1.orderIndex -> CefrLevel.A2
            correctCount >= 3 && highestLevelPassed.orderIndex >= CefrLevel.A1.orderIndex -> CefrLevel.A1
            else -> CefrLevel.A0
        }
    }
}
