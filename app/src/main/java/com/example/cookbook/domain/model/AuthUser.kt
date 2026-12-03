package com.example.cookbook.domain.model

data class AuthUser(
    val uid: String,
    val email: String,
    val displayName: String
)

enum class ThemeMode(val label: String) {
    SYSTEM("Systemowy"),
    LIGHT("Jasny"),
    DARK("Ciemny")
}