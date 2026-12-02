package com.example.cookbook.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.example.cookbook.ui.screens.auth.LoginScreen
import com.example.cookbook.ui.screens.auth.RegisterScreen
import com.example.cookbook.ui.screens.planner.MealPlannerScreen
import com.example.cookbook.ui.screens.profile.ProfileScreen
import com.example.cookbook.ui.screens.recipedetail.RecipeDetailScreen
import com.example.cookbook.ui.screens.recipedetail.RecipeEditorScreen
import com.example.cookbook.ui.screens.recipes.RecipesScreen
import com.example.cookbook.ui.screens.shopping.ShoppingListScreen

@Composable
fun CookbookNavHost(
    navController: NavHostController,
    isLoggedIn: Boolean,
    onLoginSuccess: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Login.route,
        modifier = modifier
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    onLoginSuccess()
                    navController.navigate(Screen.Recipes.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onContinueAsGuest = {
                    if (navController.previousBackStackEntry != null) {
                        navController.popBackStack()
                    } else {
                        navController.navigate(Screen.Recipes.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = {
                    onLoginSuccess()
                    navController.navigate(Screen.Recipes.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Recipes.route) {
            RecipesScreen(
                onRecipeClick = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                onAddRecipeClick = {
                    navController.navigate(Screen.RecipeEditor.createRoute())
                }
            )
        }

        composable(Screen.Planner.route) {
            MealPlannerScreen(
                onRecipeClick = { recipeId ->
                    navController.navigate(Screen.RecipeDetail.createRoute(recipeId))
                },
                onNavigateToShoppingList = {
                    navController.navigate(Screen.ShoppingList.route) {
                        popUpTo(Screen.Recipes.route) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        composable(Screen.ShoppingList.route) {
            ShoppingListScreen()
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                isLoggedIn = isLoggedIn,
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route)
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onLogoutClick = {
                    onLogout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.RecipeDetail.route,
            arguments = listOf(
                navArgument(Screen.RecipeDetail.ARG_RECIPE_ID) { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments
                ?.getString(Screen.RecipeDetail.ARG_RECIPE_ID)
                .orEmpty()
            RecipeDetailScreen(
                recipeId = recipeId,
                onNavigateBack = { navController.popBackStack() },
                onEditClick = { id ->
                    navController.navigate(Screen.RecipeEditor.createRoute(id))
                }
            )
        }

        composable(
            route = Screen.RecipeEditor.route,
            arguments = listOf(
                navArgument(Screen.RecipeEditor.ARG_RECIPE_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getString(Screen.RecipeEditor.ARG_RECIPE_ID)
            RecipeEditorScreen(
                recipeId = recipeId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}