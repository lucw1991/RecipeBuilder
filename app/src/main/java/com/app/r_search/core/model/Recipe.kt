package com.app.r_search.core.model

data class Recipe(
    val id: String,
    val name: String,
    val thumbnailUrl: String,
    val category: String = "",
    val area: String = "",
    val instructions: String = "",
    val ingredients: List<IngredientWithMeasure> = emptyList(),
    val sourceUrl: String? = null,
    val youtubeUrl: String? = null,
    // Scoring
    val matchedIngredients: List<String> = emptyList(),
    val matchCount: Int = 0
)

data class IngredientWithMeasure(
    val ingredient: String,
    val measure: String
)