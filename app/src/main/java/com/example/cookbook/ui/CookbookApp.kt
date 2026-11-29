package com.example.cookbook.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cookbook.ui.navigation.BottomNavItem
import com.example.cookbook.ui.navigation.CookbookBottomBar
import com.example.cookbook.ui.navigation.CookbookNavHost
import com.example.cookbook.ui.navigation.Screen

@Composable
fun CookbookApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var isLoggedIn by rememberSaveable { mutableStateOf(false) }

    val bottomNavRoutes = BottomNavItem.entries.map { it.screen.route }
    val showBottomBar = currentRoute in bottomNavRoutes

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                CookbookBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { targetScreen ->
                        navController.navigate(targetScreen.route) {
                            popUpTo(Screen.Recipes.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        CookbookNavHost(
            navController = navController,
            isLoggedIn = isLoggedIn,
            onLoginSuccess = { isLoggedIn = true },
            onLogout = { isLoggedIn = false },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }
}
