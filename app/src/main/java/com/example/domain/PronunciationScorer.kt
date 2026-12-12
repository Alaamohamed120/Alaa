package com.example.domain

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class WordMatchStatus {
    MATCHED,
    CLOSE,
    MISSED,
}

data class WordFeedback(
    val targetWord: String,
    val status: WordMatchStatus,
)

data class PronunciationResult(
    val score: Int,
    val recognizedText: String,
    val wordFeedback: List<WordFeedback>,
    val passed: Boolean,
    val feedbackAr: String,
)

object PronunciationScorer {
    fun evaluate(targetSentence: String, spokenText: String): PronunciationResult {
        val targetWords = tokenize(targetSentence)
        val spokenWords = tokenize(spokenText)

        if (targetWords.isEmpty()) {
            return PronunciationResult(100, spokenText, emptyList(), true, "ممتاز!")
        }
        if (spokenWords.isEmpty()) {
            return PronunciationResult(
                score = 0,
                recognizedText = spokenText,
                wordFeedback = targetWords.map { WordFeedback(it, WordMatchStatus.MISSED) },
                passed = false,
                feedbackAr = "لم نتمكن من سماع صوتك بوضوح. قرّب المايك وحاول مرة تانية.",
            )
        }

        val feedbackList = mutableListOf<WordFeedback>()
        var totalPoints = 0.0

        targetWords.forEachIndexed { idx, target ->
            val bestSim = spokenWords.mapIndexed { sIdx, spoken ->
                val baseSim = wordSimilarity(target, spoken)
                // Slight bonus if word appears near expected position
                val positionPenalty = if (kotlin.math.abs(idx - sIdx) <= 2) 0.0 else 0.05
                (baseSim - positionPenalty).coerceAtLeast(0.0)
            }.maxOrNull() ?: 0.0

            val status = when {
                bestSim >= 0.85 -> {
                    totalPoints += 1.0
                    WordMatchStatus.MATCHED
                }
                bestSim >= 0.58 -> {
                    totalPoints += 0.65
                    WordMatchStatus.CLOSE
                }
                else -> {
                    WordMatchStatus.MISSED
                }
            }
            feedbackList += WordFeedback(targetWord = target, status = status)
        }

        val score = ((totalPoints / targetWords.size.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        val passed = score >= 70
        val missedWords = feedbackList.filter { it.status == WordMatchStatus.MISSED }.map { it.targetWord }
        val feedbackAr = when {
            score >= 90 -> "نطق ممتاز وواضح جداً! عاش يا بطل."
            score >= 70 -> "نطق جيد جداً! لاحظ نطق الكلمات الملونة بالأصفر وحاول تحسّنها."
            missedWords.isNotEmpty() -> "قرّبت! ركّز على نطق: ${missedWords.joinToString("، ")} وجرّب مرة تانية."
            else -> "حاول تتكلم بصوت أوضح وبسرعة هادئة."
        }

        return PronunciationResult(
            score = score,
            recognizedText = spokenText,
            wordFeedback = feedbackList,
            passed = passed,
            feedbackAr = feedbackAr,
        )
    }

    private fun tokenize(input: String): List<String> =
        input.lowercase()
            .replace(Regex("[^a-z0-9'\\s]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim('\'') }
            .filter { it.isNotBlank() }

    private fun wordSimilarity(a: String, b: String): Double {
        if (a == b) return 1.0
        // Handle common speech recognizer phonetic confusions for Arabic learners
        val normA = phoneticNormalize(a)
        val normB = phoneticNormalize(b)
        if (normA == normB) return 0.90
        val maxLen = max(a.length, b.length)
        if (maxLen == 0) return 1.0
        val dist = levenshtein(a, b)
        return 1.0 - (dist.toDouble() / maxLen.toDouble())
    }

    private fun phoneticNormalize(word: String): String =
        word.replace("ph", "f")
            .replace("ck", "k")
            .replace("c", "k")
            .replace("ee", "i")
            .replace("ea", "i")

    private fun levenshtein(lhs: String, rhs: String): Int {
        val m = lhs.length
        val n = rhs.length
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in 0..m) dp[i][0] = i
        for (j in 0..n) dp[0][j] = j
        for (i in 1..m) {
            for (j in 1..n) {
                val cost = if (lhs[i - 1] == rhs[j - 1]) 0 else 1
                dp[i][j] = min(min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost)
            }
        }
        return dp[m][n]
    }
}
