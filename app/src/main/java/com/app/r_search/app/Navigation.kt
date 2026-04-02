package com.app.r_search.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.app.r_search.ui.SearchSharedViewModel
import com.app.r_search.ui.screens.detail.RecipeDetailScreen
import com.app.r_search.ui.screens.grocery.GroceryInputScreen
import com.app.r_search.ui.screens.results.RecipeResultsScreen

object Routes {
    const val GROCERY_INPUT = "grocery_input"
    const val RECIPE_RESULTS = "recipe_results"
    const val RECIPE_DETAIL = "recipe_detail"
}

/**
 * Main navigation graph. Shared search state is held in SearchSharedViewModel,
 * scoped to the Activity so it outlives individual screen recompositions.
 * Persisted fields in that ViewModel survive process death via SavedStateHandle.
 */
@Composable
fun RecipeAppNavigation() {
    val navController = rememberNavController()

    /*
       Scope the shared ViewModel to the Activity,
       so it persists across the entire back stack
    */
    val activity = LocalContext.current as ComponentActivity
    val sharedViewModel: SearchSharedViewModel = viewModel(activity)

    NavHost(
        navController = navController,
        startDestination = Routes.GROCERY_INPUT
    ) {
        composable(Routes.GROCERY_INPUT) {
            GroceryInputScreen(
                onSearchClick = { ingredients, mode ->
                    sharedViewModel.searchIngredients = ingredients
                    sharedViewModel.searchMode = mode
                    navController.navigate(Routes.RECIPE_RESULTS)
                }
            )
        }

        composable(Routes.RECIPE_RESULTS) {
            RecipeResultsScreen(
                ingredients = sharedViewModel.searchIngredients,
                searchMode = sharedViewModel.searchMode,
                onRecipeClick = { recipe ->
                    sharedViewModel.selectedRecipe = recipe
                    sharedViewModel.selectedMealId = recipe.id
                    navController.navigate(Routes.RECIPE_DETAIL)
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.RECIPE_DETAIL) {
            RecipeDetailScreen(
                mealId = sharedViewModel.selectedMealId ?: "",
                cachedRecipe = sharedViewModel.selectedRecipe,
                userIngredients = sharedViewModel.searchIngredients,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}