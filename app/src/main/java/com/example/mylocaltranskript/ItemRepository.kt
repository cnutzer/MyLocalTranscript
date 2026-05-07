package com.example.mylocaltranskript

import kotlinx.coroutines.flow.Flow

class ItemRepository(private val itemDao: ItemDao) {

    fun getItemsByCategory(category: String): Flow<List<ListItem>> {
        return itemDao.getByCategoryFlow(category)
    }

    suspend fun insertItems(items: List<ListItem>) {
        items.forEach { itemDao.insert(it) }
    }

    suspend fun updateItem(item: ListItem) {
        itemDao.update(item)
    }

    suspend fun deleteItem(item: ListItem) {
        itemDao.delete(item)
    }

    suspend fun deleteByCategory(category: String) {
        itemDao.deleteByCategory(category)
    }
}
