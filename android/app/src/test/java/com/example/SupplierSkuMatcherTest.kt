package com.example

import com.example.voice.SkuMatch
import com.example.voice.SupplierSkuAliases
import com.example.voice.SupplierSkuMatcher
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupplierSkuMatcherTest {
    private val matcher = SupplierSkuMatcher(SupplierSkuHoldout.candidates, SupplierSkuAliases.baseline)

    @Test
    fun frozenHoldoutBaselineReportsTopOneAndHardSubset() {
        assertEquals(SupplierSkuHoldout.FREEZE_DATE, "2026-12-12")
        assertEquals(30, SupplierSkuHoldout.holdout.size)
        assertEquals(4, SupplierSkuHoldout.trainOnly.size)
        assertTrue(SupplierSkuHoldout.holdout.map { it.id }.intersect(SupplierSkuHoldout.trainOnly.map { it.id }.toSet()).isEmpty())

        val actualHash = sha256(SupplierSkuHoldout.holdout.joinToString(separator = "", transform = {
            "${it.id}|${it.query}|${it.expectedSkuId ?: "ABSTAIN"}|${it.hard}\n"
        }))
        assertEquals("Holdout canonical SHA-256 changed; freeze a new version", SupplierSkuHoldout.CANONICAL_SHA256, actualHash)

        // The scoring input is exactly the frozen holdout; trainOnly is deliberately never read here.
        val results = SupplierSkuHoldout.holdout.map { row -> row to matcher.match(row.query) }
        val labeled = results.filter { it.first.expectedSkuId != null }
        val top1Correct = labeled.count { (row, result) -> result is SkuMatch.Accept && result.skuId == row.expectedSkuId }
        val decisionCorrect = results.count { (row, result) ->
            if (row.expectedSkuId == null) result is SkuMatch.Abstain
            else result is SkuMatch.Accept && result.skuId == row.expectedSkuId
        }
        val abstentions = results.count { it.second is SkuMatch.Abstain }
        val expectedAbstentions = results.count { (row, result) -> row.expectedSkuId == null && result is SkuMatch.Abstain }
        val unexpectedAbstentions = results.count { (row, result) -> row.expectedSkuId != null && result is SkuMatch.Abstain }
        val hardRows = results.filter { it.first.hard }
        val hardLabeled = hardRows.filter { it.first.expectedSkuId != null }
        val hardTop1Correct = hardLabeled.count { (row, result) -> result is SkuMatch.Accept && result.skuId == row.expectedSkuId }
        val hardUnexpectedAbstentions = hardLabeled.count { it.second is SkuMatch.Abstain }
        println("BENCHMARK version=${SupplierSkuHoldout.VERSION} date=${SupplierSkuHoldout.FREEZE_DATE} sha256=$actualHash")
        println("SKU_TOP1 correct=$top1Correct denominator=${labeled.size} abstentions=$abstentions expected_abstentions=$expectedAbstentions unexpected_abstentions=$unexpectedAbstentions")
        println("DECISION correct=$decisionCorrect denominator=${results.size} hard_sku_top1=$hardTop1Correct/${hardLabeled.size} hard_unexpected_abstentions=$hardUnexpectedAbstentions/${hardLabeled.size}")
        results.forEach { (row, result) -> println("${row.id} hard=${row.hard} expected=${row.expectedSkuId ?: "ABSTAIN"} result=$result") }
        assertEquals(30, results.size)
    }

    @Test
    fun baselineHasNoAliasesAndNormalizationIsDeterministic() {
        assertTrue(SupplierSkuAliases.baseline.isEmpty())
        assertEquals("सोनामसूरी 1 kg", SupplierSkuMatcher.normalize("  सोनामसूरी—1 KG "))
    }

    @Test
    fun ambiguousAndBlankInputsAbstain() {
        assertTrue(matcher.match(" ") is SkuMatch.Abstain)
        val vague = matcher.match("chai")
        assertTrue("Expected ambiguous tea pack size to abstain: $vague", vague is SkuMatch.Abstain)
    }

    @Test
    fun trainOnlyAndHoldoutIdsAreDisjoint() {
        assertFalse(SupplierSkuHoldout.trainOnly.map { it.id }.toSet().intersect(SupplierSkuHoldout.holdout.map { it.id }.toSet()).isNotEmpty())
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
