package com.example

/** Frozen fictional benchmark v1.0, dated 2026-12-12. IDs and declarations are disjoint from training. */
object SupplierSkuHoldout {
    data class Row(val id: String, val query: String, val expectedSkuId: String?, val hard: Boolean)

    // Frozen before score: candidates, normalization, char 2–3 gram cosine, score >= .30,
    // top/runner-up margin >= .035. Null expected labels are intentional abstention cases.
    val candidates = listOf(
        com.example.voice.SkuCandidate("sku_rice_5kg", "sona masoori rice 5 kg"),
        com.example.voice.SkuCandidate("sku_rice_1kg", "sona masoori rice 1 kg"),
        com.example.voice.SkuCandidate("sku_tur_dal_1kg", "tur dal 1 kg"),
        com.example.voice.SkuCandidate("sku_moong_dal_1kg", "moong dal 1 kg"),
        com.example.voice.SkuCandidate("sku_sugar_1kg", "sugar 1 kg"),
        com.example.voice.SkuCandidate("sku_jaggery_500g", "jaggery 500 g"),
        com.example.voice.SkuCandidate("sku_chai_250g", "assam tea 250 g"),
        com.example.voice.SkuCandidate("sku_chai_500g", "assam tea 500 g"),
        com.example.voice.SkuCandidate("sku_mustard_oil_1l", "mustard oil 1 l"),
        com.example.voice.SkuCandidate("sku_sunflower_oil_1l", "sunflower oil 1 l"),
        com.example.voice.SkuCandidate("sku_besan_1kg", "besan 1 kg"),
        com.example.voice.SkuCandidate("sku_atta_2kg", "whole wheat atta 2 kg"),
        com.example.voice.SkuCandidate("sku_atta_500g", "whole wheat atta 500 g"),
        com.example.voice.SkuCandidate("sku_atta_1kg", "whole wheat atta 1 kg"),
        com.example.voice.SkuCandidate("sku_bath_soap_100g", "neem bath soap 100 g"),
        com.example.voice.SkuCandidate("sku_dish_soap_500ml", "lemon dish soap 500 ml")
    )

    // Train-only examples are fictional and must never be passed to the scoring function.
    val trainOnly = listOf(
        Row("train-001", "sona masuri chawal 5 kilo", "sku_rice_5kg", false),
        Row("train-002", "arhar ki daal 1 kilo", "sku_tur_dal_1kg", false),
        Row("train-003", "sarson ka tel 1 liter", "sku_mustard_oil_1l", false),
        Row("train-004", "gehu ka atta 2 kilo", "sku_atta_2kg", false)
    )

    // SHA-256 is over UTF-8 rows joined as id|query|expectedSkuId-or-ABSTAIN|hard, newline terminated.
    val holdout = listOf(
        Row("hold-001", "sonamasuri chawal paanch kilo", "sku_rice_5kg", true),
        Row("hold-002", "सोना मसूरी राइस ५ kg", "sku_rice_5kg", true),
        Row("hold-003", "sona masoori chaval 1 kilo", "sku_rice_1kg", true),
        Row("hold-004", "sona masuri rice", null, true),
        Row("hold-005", "arhar daal ek kilo", "sku_tur_dal_1kg", true),
        Row("hold-006", "तूर दाल 1 किलो", "sku_tur_dal_1kg", true),
        Row("hold-007", "moong ki daal 1kg", "sku_moong_dal_1kg", true),
        Row("hold-008", "मूंग दाल एक किलो", "sku_moong_dal_1kg", true),
        Row("hold-009", "chini ek kilo", "sku_sugar_1kg", false),
        Row("hold-010", "चीनी 1 kg", "sku_sugar_1kg", false),
        Row("hold-011", "gur aadha kilo", "sku_jaggery_500g", true),
        Row("hold-012", "गुड़ 500 gram", "sku_jaggery_500g", true),
        Row("hold-013", "assam chai 250 gram", "sku_chai_250g", true),
        Row("hold-014", "असम चाय ढाई सौ ग्राम", "sku_chai_250g", true),
        Row("hold-015", "assam tea aadha kilo", "sku_chai_500g", true),
        Row("hold-016", "chai 500g", "sku_chai_500g", false),
        Row("hold-017", "sarson tel ek liter", "sku_mustard_oil_1l", true),
        Row("hold-018", "सरसों का तेल 1 l", "sku_mustard_oil_1l", true),
        Row("hold-019", "surajmukhi oil 1 litre", "sku_sunflower_oil_1l", true),
        Row("hold-020", "sunflower tel ek liter", "sku_sunflower_oil_1l", true),
        Row("hold-021", "besan ek kilo", "sku_besan_1kg", false),
        Row("hold-022", "बेसन 1 किलो", "sku_besan_1kg", false),
        Row("hold-023", "gehun atta do kilo", "sku_atta_2kg", true),
        Row("hold-024", "गेहूं का आटा 2 kg", "sku_atta_2kg", true),
        Row("hold-025", "neem sabun 100 gram", "sku_bath_soap_100g", true),
        Row("hold-026", "नीम वाला साबुन 100g", "sku_bath_soap_100g", true),
        Row("hold-027", "nimbu bartan liquid 500 ml", "sku_dish_soap_500ml", true),
        Row("hold-028", "नींबू dishwash 500ml", "sku_dish_soap_500ml", true),
        // v1.1 frozen supplemental pack-size contrast, before any matcher evaluation.
        Row("hold-029", "gehun atta aadha kilo", "sku_atta_500g", true),
        Row("hold-030", "गेहूं आटा एक किलो", "sku_atta_1kg", true)
    )

    const val VERSION = "1.1"
    const val FREEZE_DATE = "2026-12-12"
    const val CANONICAL_SHA256 = "63a0d2920d323d0ae0eea3dc3225d2646df765ec52b8fb94d67a83d40f629d37"
}
