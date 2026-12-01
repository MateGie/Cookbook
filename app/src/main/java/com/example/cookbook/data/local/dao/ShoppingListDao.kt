package com.example.cookbook.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.cookbook.data.local.entity.ShoppingItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingListDao {
    @Query("SELECT * FROM shopping_items ORDER BY isPurchased ASC, updatedAt DESC")
    fun observeAll(): Flow<List<ShoppingItemEntity>>

    @Query("SELECT * FROM shopping_items WHERE isPurchased = 0")
    suspend fun getUnpurchased(): List<ShoppingItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ShoppingItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ShoppingItemEntity>)

    @Query("UPDATE shopping_items SET isPurchased = :isPurchased, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePurchased(id: String, isPurchased: Boolean, updatedAt: Long)

    @Query("DELETE FROM shopping_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM shopping_items WHERE isPurchased = 1")
    suspend fun deletePurchased()

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAll()
}
