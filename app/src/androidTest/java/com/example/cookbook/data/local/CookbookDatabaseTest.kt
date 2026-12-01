package com.example.cookbook.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cookbook.data.local.entity.MealPlanEntity
import com.example.cookbook.data.local.entity.RecipeEntity
import com.example.cookbook.data.local.entity.RecipeHistoryEntity
import com.example.cookbook.data.local.entity.ShoppingItemEntity
import com.example.cookbook.domain.model.Ingredient
import com.example.cookbook.domain.model.MealType
import com.example.cookbook.domain.model.RecipeCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CookbookDatabaseTest {

    private lateinit var db: CookbookDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, CookbookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun deletingRecipeCascadesToMealPlansAndHistory() = runTest {
        val recipe = RecipeEntity(
            id = "r-1",
            title = "Zupa dyniowa",
            description = "Kremowa zupa",
            category = RecipeCategory.LUNCH,
            prepTimeMinutes = 35,
            servings = 4,
            difficulty = "Łatwy",
            ingredients = listOf(Ingredient("Dynia", 800.0, "g")),
            instructions = listOf("Upiecz dynię i zmiksuj"),
            isFavorite = false,
            isUserCreated = true,
            updatedAt = 1000L
        )
        db.recipeDao().upsert(recipe)
        db.mealPlanDao().upsert(
            MealPlanEntity(
                id = "mp-1",
                date = "2026-11-30",
                mealType = MealType.LUNCH,
                recipeId = "r-1",
                recipeTitle = "Zupa dyniowa",
                updatedAt = 1000L
            )
        )
        db.recipeHistoryDao().upsert(
            RecipeHistoryEntity(
                id = "h-1",
                recipeId = "r-1",
                recipeTitle = "Zupa dyniowa",
                category = RecipeCategory.LUNCH,
                viewedAt = 1000L
            )
        )

        db.recipeDao().deleteById("r-1")

        assertTrue(db.mealPlanDao().getInRange("2026-11-01", "2026-12-31").isEmpty())
        assertTrue(db.recipeHistoryDao().observeRecent().first().isEmpty())
    }

    @Test
    fun shoppingListOrdersUnpurchasedBeforePurchased() = runTest {
        db.shoppingListDao().upsertAll(
            listOf(
                ShoppingItemEntity("s1", "Masło", 200.0, "g", isPurchased = true, null, 200L),
                ShoppingItemEntity("s2", "Mleko", 1.0, "l", isPurchased = false, null, 100L)
            )
        )

        val items = db.shoppingListDao().observeAll().first()
        assertEquals(listOf("Mleko", "Masło"), items.map { it.name })
    }
}
