package com.example.mybookkeeping.ui.category

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.mybookkeeping.data.AppDatabase
import com.example.mybookkeeping.data.entity.Category
import com.example.mybookkeeping.data.repository.ExpenseRepository
import kotlinx.coroutines.launch

class CategoryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ExpenseRepository(AppDatabase.getDatabase(application))

    val categories = MutableLiveData<List<Category>>()
    var currentType: Int = 1

    fun load(type: Int) {
        currentType = type
        viewModelScope.launch {
            categories.postValue(repository.getCategoriesByTypeList(type))
        }
    }

    fun add(name: String) {
        viewModelScope.launch {
            repository.insertCategory(Category(name = name, type = currentType))
            load(currentType)
        }
    }

    fun update(category: Category) {
        viewModelScope.launch {
            repository.updateCategory(category)
            load(currentType)
        }
    }

    fun delete(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            load(currentType)
        }
    }
}
