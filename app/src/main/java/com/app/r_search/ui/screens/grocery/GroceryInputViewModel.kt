package com.app.r_search.ui.screens.grocery

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update


data class GroceryInputUiState(
    val ingredients: List<String> = emptyList(),
    val currentInput: String = "",
    val errorMessage: String? = null
)


class GroceryInputViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(GroceryInputUiState())
    val uiState: StateFlow<GroceryInputUiState> = _uiState.asStateFlow()

    /**
     * Update the current text input field.
     */
    fun onInputChange(input: String) {
        _uiState.update {
            it.copy(
                currentInput = input,
                errorMessage = null
            )
        }
    }

    /**
     * Add the current input as a new ingredient.
     */
    fun addIngredient() {
        val ingredient = _uiState.value.currentInput.trim()

        when {
            ingredient.isBlank() -> {
                _uiState.update {
                    it.copy(errorMessage = "Please enter an ingredient")
                }
            }
            ingredient.lowercase() in _uiState.value.ingredients.map { it.lowercase() } -> {
                _uiState.update {
                    it.copy(
                        errorMessage = "Ingredient already added",
                        currentInput = ""
                    )
                }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        ingredients = it.ingredients + ingredient,
                        currentInput = "",
                        errorMessage = null
                    )
                }
            }
        }
    }

    /**
     * Remove an ingredient from the list.
     */
    fun removeIngredient(ingredient: String) {
        _uiState.update {
            it.copy(ingredients = it.ingredients - ingredient)
        }
    }

    /**
     * Clear all ingredients.
     */
    fun clearAllIngredients() {
        _uiState.update {
            it.copy(
                ingredients = emptyList(),
                errorMessage = null
            )
        }
    }

    /**
     * Get the current list of ingredients for search.
     */
    fun getIngredientsForSearch(): List<String> = _uiState.value.ingredients

    /**
     * Check if we have enough ingredients to search.
     */
    fun canSearch(): Boolean = _uiState.value.ingredients.isNotEmpty()

}