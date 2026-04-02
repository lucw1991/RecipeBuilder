package com.app.r_search.domain.matcher

import com.app.r_search.core.model.Recipe
import com.app.r_search.core.util.IngredientNormalizer


/**
 * Helper object for computing ingredient matches between
 * user's ingredients and recipe ingredients.
 */
object RecipeMatcher {

    /**
     * Compute which of the user's ingredients are present in the recipe
     * and which are missing. Matching is done at the word level after
     * normalization, "chicken" matches "chicken breast" because "chicken"
     * is a whole word in the recipe ingredient, but "ham" does not match
     * "hamburger" because "ham" is not a standalone word there.
     */
    fun computeIngredientMatch(
        recipe: Recipe,
        userIngredients: List<String>
    ): IngredientMatchResult {
        val normalizedUserIngredients = IngredientNormalizer.normalizeList(userIngredients).toSet()

        val matched = mutableListOf<String>()
        val missing = mutableListOf<String>()

        recipe.ingredients.forEach { item ->
            val normalizedRecipeIngredient = IngredientNormalizer.normalize(item.ingredient)

            val isMatched = normalizedUserIngredients.any { userIngredient ->
                /*
                   Split both into word sets and check if either is a subset of the other.
                   This allows "chicken" to match "chicken breast" (shared whole word),
                   while preventing "ham" from falsely matching "hamburger".
                */
                val recipeWords = normalizedRecipeIngredient.split(" ").toSet()
                val userWords = userIngredient.split(" ").toSet()
                recipeWords.containsAll(userWords) || userWords.containsAll(recipeWords)
            }

            if (isMatched) {
                matched.add(item.ingredient)
            } else {
                missing.add(item.ingredient)
            }
        }

        val totalIngredients = recipe.ingredients.size
        val matchPercentage = if (totalIngredients > 0) {
            (matched.size.toFloat() / totalIngredients * 100).toInt()
        } else {
            0
        }

        return IngredientMatchResult(
            matchedIngredients = matched,
            missingIngredients = missing,
            matchCount = matched.size,
            totalIngredients = totalIngredients,
            matchPercentage = matchPercentage
        )
    }

    /**
     * Generate a formatted text summary for sharing.
     */
    fun generateShareText(
        recipe: Recipe,
        matchResult: IngredientMatchResult? = null
    ): String {
        return buildString {
            appendLine("# ${recipe.name}")
            appendLine()

            if (recipe.category.isNotBlank() || recipe.area.isNotBlank()) {
                appendLine("**Category:** ${recipe.category}")
                appendLine("**Cuisine:** ${recipe.area}")
                appendLine()
            }

            appendLine("## Ingredients")
            recipe.ingredients.forEach { item ->
                val measure = item.measure.trim()
                if (measure.isNotBlank()) {
                    appendLine("- $measure ${item.ingredient}")
                } else {
                    appendLine("- ${item.ingredient}")
                }
            }
            appendLine()

            // Add match info if available
            matchResult?.let { result ->
                if (result.matchedIngredients.isNotEmpty()) {
                    appendLine("**You have:** ${result.matchedIngredients.joinToString(", ")}")
                }
                if (result.missingIngredients.isNotEmpty()) {
                    appendLine("**You need:** ${result.missingIngredients.joinToString(", ")}")
                }
                appendLine()
            }

            appendLine("## Instructions")
            appendLine(recipe.instructions)

            // Add source link if available
            if (!recipe.sourceUrl.isNullOrBlank()) {
                appendLine()
                appendLine("**Source:** ${recipe.sourceUrl}")
            }

            // Add YouTube link if available
            if (!recipe.youtubeUrl.isNullOrBlank()) {
                appendLine("**Video:** ${recipe.youtubeUrl}")
            }
        }
    }
}

/**
 * Result of matching user ingredients against a recipe.
 */
data class IngredientMatchResult(
    val matchedIngredients: List<String>,
    val missingIngredients: List<String>,
    val matchCount: Int,
    val totalIngredients: Int,
    val matchPercentage: Int
)