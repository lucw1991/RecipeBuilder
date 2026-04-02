package com.app.r_search.ui.screens.results


import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.app.r_search.core.model.Recipe
import com.app.r_search.core.model.SearchMode
import com.app.r_search.core.util.IngredientNormalizer
import com.app.r_search.core.util.IngredientNormalizer.normalize
import com.app.r_search.data.repository.RecipeRepository
import com.app.r_search.domain.matcher.IngredientMatchResult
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

        /**
         * Factory that accepts an externally provided repository so the ViewModel
         * can be constructed with a real or mock instance, enabling unit tests
         * without hitting the network.
         */
        fun factory(repository: RecipeRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                RecipeResultsViewModel(repository) as T
        }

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


    private fun filterAndSortSimilar(recipes: List<Recipe>, userIngredients: List<String>): List<Recipe> {
        val primaryIngredient = findPrimaryIngredient(userIngredients)

        /*
           Pre-compute both match results per recipe once, so the sort comparator
           can reference cached values. primaryMatch checks only the main ingredient (meat/protein
           or first ingredient); fullMatch checks all user ingredients.
        */
        return recipes
            .map { recipe ->
                val primaryMatch = RecipeMatcher.computeIngredientMatch(recipe, listOf(primaryIngredient))
                val fullMatch = RecipeMatcher.computeIngredientMatch(recipe, userIngredients)
                Triple(recipe, primaryMatch, fullMatch)
            }
            .sortedWith(
                /*
                   Sort priority: primary ingredient match first, then total matched count,
                   then match percentage as a tiebreaker.
                */
                compareByDescending<Triple<Recipe, IngredientMatchResult, IngredientMatchResult>> { (_, primaryMatch, _)
                    ->
                    if (primaryMatch.matchCount > 0) 1 else 0
                }.thenByDescending { (_, _, fullMatch) ->
                    fullMatch.matchCount
                }.thenByDescending { (_, _, fullMatch) ->
                    fullMatch.matchPercentage
                }
            )
            .map { it.first }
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
     * Find the primary ingredient to prioritize in search results.
     * Normalizes each ingredient through IngredientNormalizer before checking
     * against MEAT_KEYWORDS so that regional synonyms are resolved before the comparison.
     * Returns the original (un-normalized) ingredient string so that computeIngredientMatch
     * can apply its own normalization downstream. Falls back to the first
     * ingredient if no meat or protein is found.
     */
    private fun findPrimaryIngredient(ingredients: List<String>): String {
        for (ingredient in ingredients) {
            val normalized = normalize(ingredient)
            if (MEAT_KEYWORDS.any { meat -> normalized.contains(meat) || meat.contains(normalized) }) {
                return ingredient
            }
        }

        // No meat or protein found, fall back to first ingredient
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