package com.example.mylocaltranskript

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "items")
data class ListItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // "Einkauf" oder "ToDo"
    val isDone: Boolean = false
)
