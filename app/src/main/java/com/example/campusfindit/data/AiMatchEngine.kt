package com.example.campusfindit.data

import kotlin.math.abs

data class AiMatchResult(
    val item: ReportedItem,
    val score: Int, // 0 to 100
    val matchLevel: String, // "EXCELLENT MATCH", "HIGH MATCH", etc.
    val explanation: String,
    val matchingKeywords: List<String>
)

object AiMatchEngine {

    fun findMatches(
        targetItem: ReportedItem,
        candidateItems: List<ReportedItem>
    ): List<AiMatchResult> {
        // Compare target item against candidate items of the opposite report type
        val candidates = candidateItems.filter { candidate ->
            candidate.id != targetItem.id &&
                    candidate.userId != targetItem.userId &&
                    candidate.type != targetItem.type
        }

        val targetText = "${targetItem.title} ${targetItem.itemType} ${targetItem.location} ${targetItem.description}".lowercase()
        val targetKeywords = extractKeywords(targetText)

        return candidates.mapNotNull { candidate ->
            val candidateText = "${candidate.title} ${candidate.itemType} ${candidate.location} ${candidate.description}".lowercase()
            val candidateKeywords = extractKeywords(candidateText)

            var score = 0
            val matchedKeywords = mutableListOf<String>()

            // 1. Category Matching (Max 25 pts)
            if (targetItem.itemType.isNotBlank() && targetItem.itemType.equals(candidate.itemType, ignoreCase = true)) {
                score += 25
                matchedKeywords.add("Category: ${targetItem.itemType}")
            }

            // 2. Title & Text Keyword Overlap (Max 45 pts)
            val sharedKeywords = targetKeywords.intersect(candidateKeywords)
            if (sharedKeywords.isNotEmpty()) {
                val overlapScore = (sharedKeywords.size * 12).coerceAtMost(45)
                score += overlapScore
                matchedKeywords.addAll(sharedKeywords.take(4))
            }

            // 3. Location Overlap (Max 20 pts)
            val locTarget = targetItem.location.lowercase()
            val locCand = candidate.location.lowercase()
            if (locTarget.isNotBlank() && locCand.isNotBlank()) {
                val locWords = locTarget.split(" ", ",", "/").filter { it.length > 2 }
                val matchesLoc = locWords.any { locCand.contains(it) }
                if (matchesLoc || locTarget.contains(locCand) || locCand.contains(locTarget)) {
                    score += 20
                    matchedKeywords.add("Location Area")
                }
            }

            // 4. Time Proximity (Max 10 pts)
            val timeDiffDays = abs(targetItem.timestamp - candidate.timestamp) / (1000 * 60 * 60 * 24)
            if (timeDiffDays <= 3) {
                score += 10
            } else if (timeDiffDays <= 7) {
                score += 5
            }

            score = score.coerceIn(0, 98)

            if (score < 25) return@mapNotNull null

            val matchLevel = when {
                score >= 80 -> "EXCELLENT MATCH"
                score >= 60 -> "HIGH MATCH"
                score >= 40 -> "MODERATE MATCH"
                else -> "POSSIBLE MATCH"
            }

            val explanation = generateExplanation(targetItem, candidate, score, matchedKeywords)

            AiMatchResult(
                item = candidate,
                score = score,
                matchLevel = matchLevel,
                explanation = explanation,
                matchingKeywords = matchedKeywords.distinct()
            )
        }.sortedByDescending { it.score }
    }

    private fun extractKeywords(text: String): Set<String> {
        val stopWords = setOf(
            "the", "a", "an", "and", "or", "but", "in", "on", "at", "to", "for", "with", "by", "from",
            "is", "was", "are", "were", "it", "this", "that", "my", "your", "has", "have", "had", "near"
        )
        return text.split(Regex("[\\s,.-]+"))
            .map { it.trim().lowercase() }
            .filter { it.length > 2 && !stopWords.contains(it) }
            .toSet()
    }

    private fun generateExplanation(
        target: ReportedItem,
        candidate: ReportedItem,
        score: Int,
        matchedKeywords: List<String>
    ): String {
        val kwString = if (matchedKeywords.isNotEmpty()) {
            "Matched features: ${matchedKeywords.joinToString(", ")}."
        } else ""

        return when {
            score >= 80 -> "AI highly predicts this ${candidate.type.lowercase()} report matches your '${target.title}'. Both reference similar items and location details around ${candidate.location}. $kwString"
            score >= 60 -> "AI identified strong correlation between '${target.title}' and this ${candidate.type.lowercase()} report at ${candidate.location}. $kwString"
            else -> "Potential similarity detected in category and location details for ${candidate.title}."
        }
    }
}
