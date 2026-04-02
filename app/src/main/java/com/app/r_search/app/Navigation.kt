package com.app.r_search.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.app.r_search.core.model.Recipe
import com.app.r_search.ui.screens.detail.RecipeDetailScreen
import com.app.r_search.ui.screens.grocery.GroceryInputScreen
import com.app.r_search.ui.screens.results.RecipeResultsScreen
import com.app.r_search.core.model.SearchMode

/**
 * Navigation route constants.
 */
object Routes {
    const val GROCERY_INPUT = "grocery_input"
    const val RECIPE_RESULTS = "recipe_results"
    const val RECIPE_DETAIL = "recipe_detail"
}

/**
 * Main navigation graph for the app.
 */
@Composable
fun RecipeAppNavigation() {
    val navController = rememberNavController()

    // Shared state for passing data between screens
    var searchIngredients by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchMode by remember { mutableStateOf(SearchMode.SIMILAR) }
    var selectedRecipe by remember { mutableStateOf<Recipe?>(null) }

    NavHost(
        navController = navController,
        startDestination = Routes.GROCERY_INPUT
    ) {
        // Screen 1: Grocery Input
        composable(Routes.GROCERY_INPUT) {
            GroceryInputScreen(
                onSearchClick = { ingredients, mode ->
                    searchIngredients = ingredients
                    searchMode = mode
                    navController.navigate(Routes.RECIPE_RESULTS)
                }
            )
        }

        // Screen 2: Recipe Results
        composable(Routes.RECIPE_RESULTS) {
            RecipeResultsScreen(
                ingredients = searchIngredients,
                searchMode = searchMode,
                onRecipeClick = { recipe ->
                    selectedRecipe = recipe
                    navController.navigate(Routes.RECIPE_DETAIL)
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        // Screen 3: Recipe Detail
        composable(Routes.RECIPE_DETAIL) {
            selectedRecipe?.let { recipe ->
                RecipeDetailScreen(
                    recipe = recipe,
                    userIngredients = searchIngredients,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}