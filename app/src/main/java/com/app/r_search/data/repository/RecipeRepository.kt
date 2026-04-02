package com.app.r_search.data.repository

import com.app.r_search.core.model.IngredientWithMeasure
import com.app.r_search.core.model.Recipe
import com.app.r_search.core.util.Constants
import com.app.r_search.core.util.IngredientNormalizer
import com.app.r_search.data.remote.MealDbApi
import com.app.r_search.data.remote.dto.MealDetailDto
import com.app.r_search.data.remote.dto.MealSummaryDto
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit


class RecipeRepository(
    private val api: MealDbApi = MealDbApi()
) {

    // Limit concurrent API requests to avoid spamming
    private val semaphore = Semaphore(Constants.MAX_CONCURRENT_REQUESTS)

    /**
     * Search for recipes by a list of user ingredients.
     *
     * Strategy:
     * 1. For each ingredient, call the filter API (concurrent, rate-limited)
     * 2. Aggregate results by meal ID, tracking which ingredients matched
     * 3. Rank by match count (descending)
     * 4. Fetch full details for top N meals
     */
    suspend fun searchByIngredients(userIngredients: List<String>): Result<List<Recipe>> {
        val normalizedIngredients = IngredientNormalizer.normalizeList(userIngredients)

        if (normalizedIngredients.isEmpty()) {
            return Result.success(emptyList())
        }

        return runCatching {
            // Maps to track meal matches
            val mealIdToMatchedIngredients = mutableMapOf<String, MutableSet<String>>()
            val mealIdToSummary = mutableMapOf<String, MealSummaryDto>()

            // Step 1: Filter by each ingredient concurrently
            coroutineScope {
                normalizedIngredients.map { ingredient ->
                    async {
                        semaphore.withPermit {
                            val response = api.filterByIngredient(ingredient)
                            response.getOrNull()?.meals?.forEach { meal ->
                                synchronized(mealIdToMatchedIngredients) {
                                    mealIdToMatchedIngredients
                                        .getOrPut(meal.idMeal) { mutableSetOf() }
                                        .add(ingredient)
                                    mealIdToSummary[meal.idMeal] = meal
                                }
                            }
                        }
                    }
                }.awaitAll()
            }

            // Step 2: Rank by match count, take top N
            val rankedMealIds = mealIdToMatchedIngredients.entries
                .sortedByDescending { it.value.size }
                .take(Constants.MAX_DETAIL_FETCHES)
                .map { it.key }

            if (rankedMealIds.isEmpty()) {
                return@runCatching emptyList()
            }

            // Step 3: Fetch full details for top meals (concurrent, rate-limited)
            val detailedRecipes = coroutineScope {
                rankedMealIds.map { mealId ->
                    async {
                        semaphore.withPermit {
                            val detailResult = api.lookupMealById(mealId)
                            val detail = detailResult.getOrNull()?.meals?.firstOrNull()
                            val matchedIngredients = mealIdToMatchedIngredients[mealId]?.toList() ?: emptyList()
                            detail?.let { mapToRecipe(it, matchedIngredients) }
                        }
                    }
                }.awaitAll().filterNotNull()
            }

            // Return sorted by matchCount descending
            detailedRecipes.sortedByDescending { it.matchCount }
        }
    }

    /**
     * Get full details for a single recipe by ID.
     */
    suspend fun getRecipeById(mealId: String): Result<Recipe?> {
        return runCatching {
            val response = api.lookupMealById(mealId)
            response.getOrNull()?.meals?.firstOrNull()?.let {
                mapToRecipe(it, emptyList())
            }
        }
    }

    /**
     * Map API DTO to domain model.
     */
    private fun mapToRecipe(dto: MealDetailDto, matchedIngredients: List<String>): Recipe {
        val ingredients = dto.getAllIngredients()
        val measures = dto.getAllMeasures()

        val ingredientList = ingredients.mapIndexed { index, ingredient ->
            IngredientWithMeasure(
                ingredient = ingredient,
                measure = measures.getOrElse(index) { "" }
            )
        }

        return Recipe(
            id = dto.idMeal,
            name = dto.strMeal,
            thumbnailUrl = dto.strMealThumb ?: "",
            category = dto.strCategory ?: "",
            area = dto.strArea ?: "",
            instructions = dto.strInstructions ?: "",
            ingredients = ingredientList,
            sourceUrl = dto.strSource,
            youtubeUrl = dto.strYoutube,
            matchedIngredients = matchedIngredients,
            matchCount = matchedIngredients.size
        )
    }

}