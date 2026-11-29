package com.example.cookbook.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.cookbook.data.local.dao.MealPlanDao
import com.example.cookbook.data.local.dao.RecipeDao
import com.example.cookbook.data.local.dao.RecipeHistoryDao
import com.example.cookbook.data.local.dao.ShoppingListDao
import com.example.cookbook.data.local.entity.MealPlanEntity
import com.example.cookbook.data.local.entity.RecipeEntity
import com.example.cookbook.data.local.entity.RecipeHistoryEntity
import com.example.cookbook.data.local.entity.ShoppingItemEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        RecipeEntity::class,
        MealPlanEntity::class,
        ShoppingItemEntity::class,
        RecipeHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(CookbookConverters::class)
abstract class CookbookDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun mealPlanDao(): MealPlanDao
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun recipeHistoryDao(): RecipeHistoryDao

    companion object {
        private const val DB_NAME = "cookbook.db"

        @Volatile
        private var instance: CookbookDatabase? = null

        fun getInstance(context: Context): CookbookDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(appContext: Context): CookbookDatabase {
            lateinit var database: CookbookDatabase
            database = Room.databaseBuilder(
                appContext,
                CookbookDatabase::class.java,
                DB_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                            database.recipeDao().insertAllIgnore(SeedData.initialRecipes())
                        }
                    }
                })
                .build()
            return database
        }
    }
}
