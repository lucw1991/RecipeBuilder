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

    // Plural endings to try removing. Maybe will need more added.
    private val pluralRules = listOf(
        "ies" to "y",    // berries -> berry
        "ves" to "f",    // leaves -> leaf
        "oes" to "o",    // tomatoes -> tomato
        "es" to "",      // tomatoes -> tomato (fallback)
        "s" to ""        // apples -> apple
    )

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
     * Attempt to singularize a word using basic rules.
     */
    private fun singularize(word: String): String {
        // Don't singularize very short words
        if (word.length <= 3) return word

        // Try each plural rule
        for ((plural, singular) in pluralRules) {
            if (word.endsWith(plural)) {
                val stem = word.dropLast(plural.length)
                // Make sure we're not left with too short a word
                if (stem.length >= 2) {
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
     * Check if two ingredient strings match (after normalization).
     */
    fun matches(ingredient1: String, ingredient2: String): Boolean {
        val norm1 = normalize(ingredient1)
        val norm2 = normalize(ingredient2)

        // Exact match
        if (norm1 == norm2) return true

        // Partial match (one contains the other)
        if (norm1.contains(norm2) || norm2.contains(norm1)) return true

        return false
    }

}