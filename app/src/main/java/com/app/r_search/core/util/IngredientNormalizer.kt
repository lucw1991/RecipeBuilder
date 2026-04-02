package com.app.r_search.core.util

object IngredientNormalizer {

    // Common ingredient synonyms mapping
    private val synonyms = mapOf(
        "scallion" to "green onion",
        "scallions" to "green onion",
        "green onions" to "green onion",
        "spring onion" to "green onion",
        "spring onions" to "green onion",
        "capsicum" to "bell pepper",
        "coriander" to "cilantro",
        "aubergine" to "eggplant",
        "courgette" to "zucchini",
        "courgettes" to "zucchini",
        "prawns" to "shrimp",
        "mince" to "ground beef",
        "minced beef" to "ground beef",
        "beef mince" to "ground beef",
        "rocket" to "arugula",
        "gammon" to "ham",
        "caster sugar" to "sugar",
        "icing sugar" to "powdered sugar",
        "plain flour" to "flour",
        "self-raising flour" to "flour",
        "bicarbonate of soda" to "baking soda",
        "double cream" to "heavy cream",
        "single cream" to "light cream"
    )

    /*
       Plural endings to try removing.
       "oes", "ies", "ves" cover specific vowel-shift patterns (tomatoes, berries, leaves).
       "es" is guarded to only apply on sibilant-ending stems (box->boxes, church->churches)
       so words like "spices" fall through to the "s" rule and correctly become "spice".
       "s" is the general fallback.
    */
    private val pluralRules = listOf(
        "ies" to "y",    // berries -> berry
        "ves" to "f",    // leaves -> leaf
        "oes" to "o",    // tomatoes -> tomato
        "es" to "",      // boxes -> box, churches -> church (sibilant stems only)
        "s" to ""        // apples -> apple
    )

    // Stem endings that form their plural with "es"
    private val sibilantEndings = listOf("sh", "ch", "x", "ss", "z")

    /**
     * Normalize an ingredient string:
     * - lowercase
     * - trim whitespace
     * - basic singularization
     * - synonym mapping
     */
    fun normalize(ingredient: String): String {
        var result = ingredient.lowercase().trim()

        // Apply synonyms first, before singularization
        synonyms[result]?.let { return it }

        // Basic singularization
        result = singularize(result)

        // Check synonyms again after singularization
        return synonyms[result] ?: result
    }

    /**
     * Attempt to singularize a word using rule-based pattern matching.
     * Handles common English plural forms: -ies, -ves, -oes, -es (sibilants only), -s.
     * The "es" rule is guarded to only fire on sibilant-ending stems (sh, ch, x, ss, z)
     * so that words like "spices" reduce to "spice" via the "s" rule rather
     * than incorrectly to "spic".
     */
    private fun singularize(word: String): String {
        // Don't singularize very short words
        if (word.length <= 3) return word

        for ((plural, singular) in pluralRules) {
            if (word.endsWith(plural)) {
                val stem = word.dropLast(plural.length)
                if (stem.length >= 2) {
                    /*
                       Guard the bare "es" rule: only strip "es" when the stem ends
                       in a sibilant cluster — the patterns that actually form their
                       plural with "es". Otherwise fall through to the "s" rule.
                    */
                    if (plural == "es" && sibilantEndings.none { stem.endsWith(it) }) {
                        continue
                    }
                    return stem + singular
                }
            }
        }

        return word
    }

    /**
     * Normalize a list of ingredients, removing duplicates.
     */
    fun normalizeList(ingredients: List<String>): List<String> {
        return ingredients
            .map { normalize(it) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    /**
     * Check if two ingredient strings match after normalization.
     * Uses word-level subset matching so "beef" matches "ground beef"
     * (shared whole word), but "pea" does not match "peanut butter".
     */
    fun matches(ingredient1: String, ingredient2: String): Boolean {
        val norm1 = normalize(ingredient1)
        val norm2 = normalize(ingredient2)

        // Exact match
        if (norm1 == norm2) return true

        /*
           Split into word sets and check if either is a subset of the other.
           Prevents false positives like "ham" matching "hamburger".
        */
        val words1 = norm1.split(" ").toSet()
        val words2 = norm2.split(" ").toSet()
        if (words1.containsAll(words2) || words2.containsAll(words1))
            return true

        return false
    }

}