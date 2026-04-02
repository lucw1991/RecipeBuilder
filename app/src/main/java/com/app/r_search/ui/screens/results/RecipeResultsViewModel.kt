package com.app.r_search.ui.screens.results


import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.r_search.core.model.Recipe
import com.app.r_search.core.model.SearchMode
import com.app.r_search.data.repository.RecipeRepository
import com.app.r_search.domain.matcher.RecipeMatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch


sealed interface RecipeResultsUiState {
    data object Idle : RecipeResultsUiState
    data object Loading : RecipeResultsUiState
    data class Success(val recipes: List<Recipe>) : RecipeResultsUiState
    data class Empty(val message: String) : RecipeResultsUiState
    data class Error(val message: String) : RecipeResultsUiState
}

class RecipeResultsViewModel(
    private val repository: RecipeRepository = RecipeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<RecipeResultsUiState>(RecipeResultsUiState.Idle)
    val uiState: StateFlow<RecipeResultsUiState> = _uiState.asStateFlow()

    private var currentIngredients: List<String> = emptyList()
    private var currentSearchMode: SearchMode = SearchMode.SIMILAR
    private var hasSearched = false

    companion object {
        // For "Exact" mode: maximum number of missing ingredients allowed
        private const val MAX_MISSING_INGREDIENTS = 5

        // Common meat/protein keywords for prioritization
        private val MEAT_KEYWORDS = setOf(
            "chicken", "beef", "pork", "lamb", "turkey", "fish", "salmon", "tuna",
            "shrimp", "prawns", "bacon", "sausage", "ham", "steak", "ground beef",
            "mince", "veal", "duck", "crab", "lobster", "scallop", "meatball"
        )
    }

    /**
     * Search for recipes matching the given ingredients.
     */
    fun searchRecipes(ingredients: List<String>, searchMode: SearchMode = SearchMode.SIMILAR) {
        // Avoid re-searching if already searched with same ingredients
        if (hasSearched && ingredients == currentIngredients && searchMode == currentSearchMode) {
            return
        }

        currentIngredients = ingredients
        currentSearchMode = searchMode
        hasSearched = true
        performSearch()
    }

    /**
     * Retry the last search.
     */
    fun retry() {
        performSearch()
    }

    /**
     * Perform the actual search operation.
     */
    private fun performSearch() {
        if (currentIngredients.isEmpty()) {
            _uiState.value = RecipeResultsUiState.Empty("No ingredients provided.")
            return
        }

        viewModelScope.launch {
            _uiState.value = RecipeResultsUiState.Loading

            repository.searchByIngredients(currentIngredients)
                .onSuccess { recipes ->
                    val filteredRecipes = when (currentSearchMode) {
                        SearchMode.SIMILAR -> filterAndSortSimilar(recipes, currentIngredients)
                        SearchMode.EXACT -> filterExactRecipes(recipes, currentIngredients)
                    }

                    _uiState.value = if (filteredRecipes.isEmpty()) {
                        val message = when (currentSearchMode) {
                            SearchMode.SIMILAR -> "No recipes found matching your ingredients.\nTry adding different ingredients."
                            SearchMode.EXACT -> "No recipes found that you can make with at most $MAX_MISSING_INGREDIENTS extra ingredients.\nTry adding more ingredients or use 'Find Similar Recipes'."
                        }
                        RecipeResultsUiState.Empty(message)
                    } else {
                        RecipeResultsUiState.Success(filteredRecipes)
                    }
                }
                .onFailure { error ->
                    _uiState.value = RecipeResultsUiState.Error(
                        error.message ?: "An unexpected error occurred. Please try again."
                    )
                }
        }
    }

    /**
     * For SIMILAR mode: Prioritize recipes that contain the user's primary ingredient (meat first, or first ingredient).
     * Sort by: primary ingredient match first, then by total match count.
     */
    private fun filterAndSortSimilar(recipes: List<Recipe>, userIngredients: List<String>): List<Recipe> {
        val primaryIngredient = findPrimaryIngredient(userIngredients)

        return recipes.sortedWith(
            compareByDescending<Recipe> { recipe ->
                // First priority: contains primary ingredient
                val matchResult = RecipeMatcher.computeIngredientMatch(recipe, listOf(primaryIngredient))
                if (matchResult.matchCount > 0) 1 else 0
            }.thenByDescending { recipe ->
                // Second priority: total match count
                RecipeMatcher.computeIngredientMatch(recipe, userIngredients).matchCount
            }.thenByDescending { recipe ->
                // Third priority: match percentage (fewer missing ingredients)
                RecipeMatcher.computeIngredientMatch(recipe, userIngredients).matchPercentage
            }
        )
    }

    /**
     * For EXACT mode: Show recipes where the user is missing at most MAX_MISSING_INGREDIENTS.
     * This makes it practical - "I can almost make this with what I have."
     */
    private fun filterExactRecipes(recipes: List<Recipe>, userIngredients: List<String>): List<Recipe> {
        return recipes
            .map { recipe ->
                recipe to RecipeMatcher.computeIngredientMatch(recipe, userIngredients)
            }
            .filter { (_, matchResult) ->
                matchResult.missingIngredients.size <= MAX_MISSING_INGREDIENTS
            }
            .sortedWith(
                compareBy<Pair<Recipe, com.app.r_search.domain.matcher.IngredientMatchResult>> { (_, matchResult) ->
                    // Primary sort: fewer missing ingredients is better
                    matchResult.missingIngredients.size
                }.thenByDescending { (_, matchResult) ->
                    // Secondary sort: higher match percentage
                    matchResult.matchPercentage
                }
            )
            .map { it.first }
    }

    /**
     * Find the primary ingredient to prioritize in search.
     * Returns the first meat/protein found, or the first ingredient if no meat.
     */
    private fun findPrimaryIngredient(ingredients: List<String>): String {
        val lowerIngredients = ingredients.map { it.lowercase() }

        // Look for meat/protein first
        for (ingredient in lowerIngredients) {
            if (MEAT_KEYWORDS.any { meat -> ingredient.contains(meat) || meat.contains(ingredient) }) {
                return ingredient
            }
        }

        // No meat found, return first ingredient
        return ingredients.firstOrNull() ?: ""
    }

    /**
     * Reset search state (useful when navigating back and changing ingredients).
     */
    fun resetSearch() {
        hasSearched = false
        currentIngredients = emptyList()
        currentSearchMode = SearchMode.SIMILAR
        _uiState.value = RecipeResultsUiState.Idle
    }
}