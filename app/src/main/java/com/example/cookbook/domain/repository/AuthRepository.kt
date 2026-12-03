package com.example.cookbook.domain.repository

import com.example.cookbook.domain.model.AuthUser
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<AuthUser?>
    suspend fun signIn(email: String, password: String): Result<AuthUser>
    suspend fun register(displayName: String, email: String, password: String): Result<AuthUser>
    fun signOut()
}