package com.app.r_search.ui.screens.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.ViewModel
import com.app.r_search.core.model.Recipe
import com.app.r_search.domain.matcher.IngredientMatchResult
import com.app.r_search.domain.matcher.RecipeMatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RecipeDetailUiState(
    val recipe: Recipe? = null,
    val matchResult: IngredientMatchResult? = null,
    val userIngredients: List<String> = emptyList()
)

class RecipeDetailViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeDetailUiState())
    val uiState: StateFlow<RecipeDetailUiState> = _uiState.asStateFlow()

    /**
     * Initialize the detail screen with recipe and user ingredients.
     */
    fun setRecipe(recipe: Recipe, userIngredients: List<String>) {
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

        val shareIntent = Intent.createChooser(sendIntent, "Share Recipe")
        context.startActivity(shareIntent)
    }

    /**
     * Copy recipe to clipboard.
     */
    fun copyToClipboard(context: Context) {
        val recipe = _uiState.value.recipe ?: return
        val matchResult = _uiState.value.matchResult

        val shareText = RecipeMatcher.generateShareText(recipe, matchResult)

        val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(recipe.name, shareText)
        clipboardManager.setPrimaryClip(clip)

        Toast.makeText(context, "Recipe copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}