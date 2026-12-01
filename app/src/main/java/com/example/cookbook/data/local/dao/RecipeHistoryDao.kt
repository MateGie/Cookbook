package com.example.cookbook.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cookbook.data.local.entity.RecipeHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeHistoryDao {
    @Query("SELECT * FROM recipe_history ORDER BY viewedAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<RecipeHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: RecipeHistoryEntity)

    @Query("DELETE FROM recipe_history")
    suspend fun clearAll()
}
