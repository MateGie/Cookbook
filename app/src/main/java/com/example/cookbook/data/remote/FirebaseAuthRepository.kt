package com.example.cookbook.data.remote

import com.example.cookbook.domain.model.AuthUser
import com.example.cookbook.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class FirebaseAuthRepository(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
) : AuthRepository {

    private val _currentUser = MutableStateFlow(firebaseAuth.currentUser?.toAuthUser())
    override val currentUser: StateFlow<AuthUser?> = _currentUser.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        _currentUser.value = auth.currentUser?.toAuthUser()
    }

    init {
        firebaseAuth.addAuthStateListener(authStateListener)
    }

    override suspend fun signIn(email: String, password: String): Result<AuthUser> {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user?.toAuthUser()
                ?: return Result.failure(IllegalStateException("Nie udało się pobrać danych użytkownika"))
            _currentUser.value = user
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e), e))
        }
    }

    override suspend fun register(
        displayName: String,
        email: String,
        password: String
    ): Result<AuthUser> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = result.user
                ?: return Result.failure(IllegalStateException("Nie udało się utworzyć konta"))
            val cleanName = displayName.trim()
            if (cleanName.isNotEmpty()) {
                val profileUpdate = userProfileChangeRequest {
                    this.displayName = cleanName
                }
                firebaseUser.updateProfile(profileUpdate).await()
            }
            val authUser = AuthUser(
                uid = firebaseUser.uid,
                email = firebaseUser.email.orEmpty(),
                displayName = cleanName.ifEmpty { firebaseUser.email.orEmpty().substringBefore('@') }
            )
            _currentUser.value = authUser
            Result.success(authUser)
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e), e))
        }
    }

    override fun signOut() {
        firebaseAuth.signOut()
        _currentUser.value = null
    }

    private fun FirebaseUser.toAuthUser(): AuthUser {
        val mail = email.orEmpty()
        val name = displayName?.takeIf { it.isNotBlank() } ?: mail.substringBefore('@').ifBlank { "Użytkownik" }
        return AuthUser(
            uid = uid,
            email = mail,
            displayName = name
        )
    }

    private fun mapAuthError(error: Exception): String {
        val code = (error as? FirebaseAuthException)?.errorCode
        return when (code) {
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND" -> "Nieprawidłowy adres e-mail lub hasło"
            "ERROR_EMAIL_ALREADY_IN_USE" -> "Konto z tym adresem e-mail już istnieje"
            "ERROR_WEAK_PASSWORD" -> "Hasło jest zbyt słabe (minimum 6 znaków)"
            "ERROR_INVALID_EMAIL" -> "Nieprawidłowy format adresu e-mail"
            "ERROR_NETWORK_REQUEST_FAILED" -> "Brak połączenia z internetem"
            "ERROR_TOO_MANY_REQUESTS" -> "Zbyt wiele prób. Spróbuj ponownie za chwilę"
            else -> error.localizedMessage ?: "Błąd autoryzacji Firebase"
        }
    }
}