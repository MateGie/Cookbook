package com.example.cookbook.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Recipes : Screen("recipes")
    data object Planner : Screen("planner")
    data object ShoppingList : Screen("shopping_list")
    data object Profile : Screen("profile")

    data object RecipeDetail : Screen("recipe_detail/{recipeId}") {
        const val ARG_RECIPE_ID = "recipeId"
        fun createRoute(recipeId: String): String = "recipe_detail/$recipeId"
    }

    data object RecipeEditor : Screen("recipe_editor?recipeId={recipeId}") {
        const val ARG_RECIPE_ID = "recipeId"
        fun createRoute(recipeId: String? = null): String {
            return if (recipeId != null) {
                "recipe_editor?recipeId=$recipeId"
            } else {
                "recipe_editor"
            }
        }
    }
}

enum class BottomNavItem(
    val screen: Screen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    RECIPES(
        screen = Screen.Recipes,
        label = "Przepisy",
        selectedIcon = Icons.Filled.RestaurantMenu,
        unselectedIcon = Icons.Outlined.RestaurantMenu
    ),
    PLANNER(
        screen = Screen.Planner,
        label = "Planer",
        selectedIcon = Icons.Filled.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth
    ),
    SHOPPING(
        screen = Screen.ShoppingList,
        label = "Zakupy",
        selectedIcon = Icons.Filled.ShoppingCart,
        unselectedIcon = Icons.Outlined.ShoppingCart
    ),
    PROFILE(
        screen = Screen.Profile,
        label = "Profil",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    )
}
