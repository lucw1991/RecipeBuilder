package com.app.r_search.domain.matcher

import com.app.r_search.core.model.Recipe
import com.app.r_search.core.util.IngredientNormalizer


/**
 * Helper object for computing ingredient matches between
 * user's ingredients and recipe ingredients.
 */
object RecipeMatcher {

    /**
     * Compute which of the user's ingredients are in the recipe,
     * and which recipe ingredients are missing from the user's list.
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
                // Check if either contains the other (handles partial matches)
                // e.g., "chicken" matches "chicken breast"
                normalizedRecipeIngredient.contains(userIngredient) ||
                        userIngredient.contains(normalizedRecipeIngredient)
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