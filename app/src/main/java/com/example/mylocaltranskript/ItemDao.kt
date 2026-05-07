package com.example.mylocaltranskript

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query("SELECT * FROM items WHERE category = :category AND name LIKE '%' || :query || '%' ORDER BY isDone ASC, id DESC")
    fun getByCategoryFlow(category: String, query: String = ""): Flow<List<ListItem>>

    @Insert
    suspend fun insert(item: ListItem)

    @Update
    suspend fun update(item: ListItem)

    @Delete
    suspend fun delete(item: ListItem)

    @Query("DELETE FROM items WHERE category = :category")
    suspend fun deleteByCategory(category: String)

    @Query("SELECT * FROM items")
    suspend fun getAll(): List<ListItem>
}
