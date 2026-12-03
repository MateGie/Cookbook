package com.example.cookbook

import android.app.Application
import com.example.cookbook.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CookbookApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        applicationScope.launch {
            appContainer.recipeRepositoryImpl.ensureSeeded()
            if (appContainer.authRepository.currentUser.value != null) {
                runCatching { appContainer.syncRepository.syncAll() }
            }
        }
    }
}