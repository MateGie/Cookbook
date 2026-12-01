package com.example.cookbook.ui.common

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.cookbook.CookbookApplication
import com.example.cookbook.di.AppContainer

fun CreationExtras.cookbookContainer(): AppContainer {
    val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
        as? CookbookApplication
        ?: error("CookbookApplication is required in CreationExtras")
    return application.appContainer
}
