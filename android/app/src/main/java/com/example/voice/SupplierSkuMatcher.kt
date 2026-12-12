package com.example.voice

import java.text.Normalizer
import java.util.Locale
import kotlin.math.sqrt

/** Small deterministic character n-gram matcher. Alias suggestions are supplied by the caller. */
class SupplierSkuMatcher(
    private val candidates: List<SkuCandidate>,
    private val aliasesBySku: Map<String, List<String>> = emptyMap(),
    private val minimumScore: Double = DEFAULT_MINIMUM_SCORE,
    private val minimumMargin: Double = DEFAULT_MINIMUM_MARGIN
) {
    init {
        require(candidates.isNotEmpty()) { "At least one SKU candidate is required" }
        require(candidates.map { it.id }.distinct().size == candidates.size) { "SKU IDs must be unique" }
    }

    fun match(raw: String): SkuMatch {
        val query = normalize(raw)
        if (query.isBlank()) return SkuMatch.Abstain("blank input")
        val scored = candidates.map { sku ->
            val variants = listOf(sku.name) + aliasesBySku[sku.id].orEmpty()
            sku to variants.maxOf { cosine(charNgrams(query), charNgrams(normalize(it))) }
        }.sortedWith(compareByDescending<Pair<SkuCandidate, Double>> { it.second }.thenBy { it.first.id })
        val best = scored.first()
        val runnerUp = scored.getOrNull(1)?.second ?: 0.0
        if (best.second < minimumScore) return SkuMatch.Abstain("score below threshold", best.second, runnerUp)
        if (best.second - runnerUp < minimumMargin) return SkuMatch.Abstain("ambiguous margin", best.second, runnerUp)
        return SkuMatch.Accept(best.first.id, best.second, runnerUp)
    }

    companion object {
        const val DEFAULT_MINIMUM_SCORE = 0.30
        const val DEFAULT_MINIMUM_MARGIN = 0.035

        fun normalize(value: String): String {
            val folded = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFKC)
            return folded.replace(Regex("[^\\p{L}\\p{M}\\p{N}]+"), " ")
                .trim().replace(Regex("\\s+"), " ")
        }

        private fun charNgrams(value: String): Map<String, Int> {
            val padded = "  $value  "
            val counts = mutableMapOf<String, Int>()
            for (size in 2..3) {
                for (i in 0..padded.length - size) {
                    val gram = padded.substring(i, i + size)
                    counts[gram] = (counts[gram] ?: 0) + 1
                }
            }
            return counts
        }

        private fun cosine(left: Map<String, Int>, right: Map<String, Int>): Double {
            val dot = left.entries.sumOf { (gram, count) -> count * (right[gram] ?: 0) }
            val leftNorm = sqrt(left.values.sumOf { it * it }.toDouble())
            val rightNorm = sqrt(right.values.sumOf { it * it }.toDouble())
            return if (leftNorm == 0.0 || rightNorm == 0.0) 0.0 else dot / (leftNorm * rightNorm)
        }
    }
}

data class SkuCandidate(val id: String, val name: String)

sealed class SkuMatch {
    data class Accept(val skuId: String, val score: Double, val runnerUpScore: Double) : SkuMatch()
    data class Abstain(val reason: String, val score: Double = 0.0, val runnerUpScore: Double = 0.0) : SkuMatch()
}
