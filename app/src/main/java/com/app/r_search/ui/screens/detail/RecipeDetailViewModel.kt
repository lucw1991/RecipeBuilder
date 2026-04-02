package com.app.r_search.ui.screens.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.app.r_search.core.model.Recipe
import com.app.r_search.data.repository.RecipeRepository
import com.app.r_search.domain.matcher.IngredientMatchResult
import com.app.r_search.domain.matcher.RecipeMatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RecipeDetailUiState(
    val recipe: Recipe? = null,
    val matchResult: IngredientMatchResult? = null,
    val userIngredients: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class RecipeDetailViewModel(
    private val repository: RecipeRepository = RecipeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeDetailUiState())
    val uiState: StateFlow<RecipeDetailUiState> = _uiState.asStateFlow()

    /**
     * Load a recipe for display. Uses the in-memory cached recipe when available
     * (normal navigation flow). If cachedRecipe is null, which happens after
     * Android kills and restores the process, re-fetches the full recipe from
     * the API using the saved mealId.
     */
    fun loadRecipe(mealId: String, cachedRecipe: Recipe?, userIngredients: List<String>) {
        if (cachedRecipe != null) {
            setRecipe(cachedRecipe, userIngredients)
            return
        }

        // Process death recovery: recipe is gone from memory, re-fetch by ID
        viewModelScope.launch {
            _uiState.value = RecipeDetailUiState(isLoading = true, userIngredients = userIngredients)
            repository.getRecipeById(mealId)
                .onSuccess { recipe ->
                    if (recipe != null) {
                        setRecipe(recipe, userIngredients)
                    } else {
                        _uiState.value = RecipeDetailUiState(
                            errorMessage = "Recipe not found.",
                            userIngredients = userIngredients
                        )
                    }
                }
                .onFailure {
                    _uiState.value = RecipeDetailUiState(
                        errorMessage = "Failed to load recipe. Please go back and try again.",
                        userIngredients = userIngredients
                    )
                }
        }
    }

    private fun setRecipe(recipe: Recipe, userIngredients: List<String>) {
        val matchResult = RecipeMatcher.computeIngredientMatch(recipe, userIngredients)
        _uiState.value = RecipeDetailUiState(
            recipe = recipe,
            matchResult = matchResult,
            userIngredients = userIngredients
        )
    }

    /**
     * Share the recipe via Android share sheet.
     */
    fun shareRecipe(context: Context) {
        val recipe = _uiState.value.recipe ?: return
        val matchResult = _uiState.value.matchResult
        val shareText = RecipeMatcher.generateShareText(recipe, matchResult)

        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_SUBJECT, recipe.name)
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }

        context.startActivity(Intent.createChooser(sendIntent, "Share Recipe"))
    }

    /**
     * Copy recipe to clipboard.
     */
    fun copyToClipboard(context: Context) {
        val recipe = _uiState.value.recipe ?: return
        val matchResult = _uiState.value.matchResult
        val shareText = RecipeMatcher.generateShareText(recipe, matchResult)

        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.setPrimaryClip(ClipData.newPlainText(recipe.name, shareText))
        Toast.makeText(context, "Recipe copied to clipboard", Toast.LENGTH_SHORT).show()
    }


    companion object {
        /**
         * Factory that accepts an externally provided repository so the ViewModel
         * can be constructed with a real or mock instance, enabling unit tests
         * without hitting the network.
         */
        fun factory(repository: RecipeRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                RecipeDetailViewModel(repository) as T
        }
    }

}