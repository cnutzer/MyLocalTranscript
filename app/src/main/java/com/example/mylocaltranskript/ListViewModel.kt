package com.example.mylocaltranskript

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ListViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ItemRepository

    private val _currentCategory = MutableStateFlow("Einkauf")
    val currentCategory: StateFlow<String> = _currentCategory

    val items = _currentCategory.flatMapLatest { category ->
        repository.getItemsByCategory(category)
    }

    init {
        val itemDao = AppDatabase.getDatabase(application).itemDao()
        repository = ItemRepository(itemDao)
    }

    fun setCategory(category: String) {
        _currentCategory.value = category
    }

    fun insertItemsFromSpeech(text: String) {
        val names = text.split(Regex("(?i)\\bund\\b"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        viewModelScope.launch(Dispatchers.IO) {
            val newList = names.map { ListItem(name = it, category = _currentCategory.value) }
            repository.insertItems(newList)
        }
    }

    fun restoreItem(item: ListItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertItems(listOf(item))
        }
    }

    fun updateItem(item: ListItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateItem(item)
        }
    }

    fun deleteItem(item: ListItem) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteItem(item)
        }
    }

    fun clearCategory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteByCategory(_currentCategory.value)
        }
    }
}
