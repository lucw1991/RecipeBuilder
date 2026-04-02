package com.app.r_search.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.app.r_search.core.model.Recipe
import com.app.r_search.core.model.SearchMode


/**
 * Activity-scoped ViewModel that holds shared search state across all three screens.
 * searchIngredients and searchMode are written to SavedStateHandle so Android can
 * restore them after process death. selectedRecipe is kept in memory only if it is
 * gone after process death, selectedMealId (also saved) lets the detail screen
 * re-fetch the full recipe from the API.
*/
class SearchSharedViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {

    // Saved to bundle, survives process death
    var searchIngredients: List<String>
        get() = savedStateHandle.get<ArrayList<String>>("ingredients") ?: emptyList()
        set(value) { savedStateHandle["ingredients"] = ArrayList(value) }

    var searchMode: SearchMode
        get() = SearchMode.valueOf(
            savedStateHandle.get<String>("searchMode") ?: SearchMode.SIMILAR.name
        )
        set(value) { savedStateHandle["searchMode"] = value.name }

    var selectedMealId: String?
        get() = savedStateHandle["mealId"]
        set(value) { savedStateHandle["mealId"] = value }

    // In-memory only. complex object, not Parcelable
    var selectedRecipe: Recipe? = null
}