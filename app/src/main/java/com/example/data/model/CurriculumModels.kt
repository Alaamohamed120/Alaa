package com.example.data.model

enum class CefrLevel(
    val code: String,
    val titleEn: String,
    val titleAr: String,
    val descriptionAr: String,
    val arabicRatioHint: String,
    val orderIndex: Int,
) {
    A0(
        code = "A0",
        titleEn = "Absolute Beginner",
        titleAr = "من الصفر — الحروف والأصوات",
        descriptionAr = "نطق الحروف والأصوات الصعبة وأول كلمات وجمل الحياة اليومية.",
        arabicRatioHint = "شرح عربي كامل",
        orderIndex = 0,
    ),
    A1(
        code = "A1",
        titleEn = "Beginner",
        titleAr = "المبتدئ — الجامعة والحياة اليومية",
        descriptionAr = "التعارف، الأرقام والوقت، العائلة، الروتين اليومي، والأكل والمشتريات.",
        arabicRatioHint = "عربي + إنجليزي بسيط",
        orderIndex = 1,
    ),
    A2(
        code = "A2",
        titleEn = "Elementary",
        titleAr = "الأساسي — السفر والصحة والاتجاهات",
        descriptionAr = "وصف الاتجاهات، المواصلات، الحالات الصحية، والماضي البسيط.",
        arabicRatioHint = "توازن عربي وإنجليزي",
        orderIndex = 2,
    ),
    B1(
        code = "B1",
        titleEn = "Intermediate",
        titleAr = "المتوسط — العمل والمكالمات والمناقشة",
        descriptionAr = "الحياة الجامعية، كتابة السيرة الذاتية، المكالمات الهاتفية، والتعبير عن الرأي.",
        arabicRatioHint = "إنجليزي أكثر + تلميحات عربية",
        orderIndex = 3,
    ),
    B2(
        code = "B2",
        titleEn = "Upper Intermediate",
        titleAr = "فوق المتوسط — الطلاقة الأكاديمية",
        descriptionAr = "النقاشات المتقدمة، الإنجليزية الأكاديمية للجامعة، وأساسيات IELTS و TOEFL.",
        arabicRatioHint = "إنجليزي شبه كامل",
        orderIndex = 4,
    );

    companion object {
        fun fromCode(code: String): CefrLevel =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: A0
    }
}

enum class ExerciseType {
    VOCAB_CARD,
    LISTEN_CHOOSE,
    LISTEN_TYPE,
    SPEAK_SENTENCE,
    FILL_BLANK,
    ORDER_WORDS,
    MATCH_PAIRS,
    TRANSLATE_EN_AR,
    TRANSLATE_AR_EN,
    MINI_DIALOGUE,
    COMPREHENSION,
}

data class VocabItem(
    val id: String,
    val word: String,
    val ipa: String,
    val meaningAr: String,
    val exampleEn: String,
    val exampleAr: String,
    val soundTipAr: String,
    val emoji: String,
    val levelId: String,
    val unitId: String,
)

data class MatchPair(
    val english: String,
    val arabic: String,
)

data class DialogueLine(
    val speaker: String,
    val textEn: String,
    val meaningAr: String,
    val userTurn: Boolean = false,
)

data class ExerciseItem(
    val id: String,
    val type: ExerciseType,
    val promptAr: String,
    val promptEn: String = "",
    val audioText: String = "",
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val acceptedVariants: List<String> = emptyList(),
    val wordBank: List<String> = emptyList(),
    val pairs: List<MatchPair> = emptyList(),
    val dialogueLines: List<DialogueLine> = emptyList(),
    val passageEn: String = "",
    val passageAr: String = "",
    val vocabRef: VocabItem? = null,
    val grammarTipAr: String = "",
)

data class LessonInfo(
    val id: String,
    val unitId: String,
    val levelId: String,
    val titleEn: String,
    val titleAr: String,
    val subtitleAr: String,
    val estimatedMinutes: Int,
    val microFriendly: Boolean = true,
    val unitReview: Boolean = false,
    val xpReward: Int = 25,
    val exercises: List<ExerciseItem>,
)

data class UnitInfo(
    val id: String,
    val levelId: String,
    val titleEn: String,
    val titleAr: String,
    val topicTag: String,
    val orderIndex: Int,
    val trackName: String? = null,
    val lessons: List<LessonInfo>,
)

data class PlacementQuestion(
    val id: String,
    val targetLevel: CefrLevel,
    val promptAr: String,
    val promptEn: String,
    val audioText: String? = null,
    val speakingTarget: String? = null,
    val options: List<String> = emptyList(),
    val correctOption: String = "",
)

data class PronunciationDrill(
    val id: String,
    val soundTitle: String,
    val ipaSymbol: String,
    val contrastHintAr: String,
    val mouthTipAr: String,
    val practiceWords: List<Pair<String, String>>,
    val practiceSentence: String,
    val practiceSentenceAr: String,
)

data class BadgeInfo(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val iconEmoji: String,
    val unlocked: Boolean,
)
