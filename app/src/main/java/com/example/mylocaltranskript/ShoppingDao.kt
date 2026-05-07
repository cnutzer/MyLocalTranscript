package com.example.mylocaltranskript

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ShoppingDao {
    @Query("SELECT * FROM shopping_items")
    suspend fun getAll(): List<ShoppingItem>

    @Insert
    suspend fun insert(item: ShoppingItem)

    @Query("DELETE FROM shopping_items")
    suspend fun deleteAll()
}
