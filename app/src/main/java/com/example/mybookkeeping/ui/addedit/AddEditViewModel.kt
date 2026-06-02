package com.example.mybookkeeping.ui.addedit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.mybookkeeping.data.AppDatabase
import com.example.mybookkeeping.data.entity.Category
import com.example.mybookkeeping.data.entity.Expense
import com.example.mybookkeeping.data.repository.ExpenseRepository
import kotlinx.coroutines.launch

class AddEditViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ExpenseRepository(AppDatabase.getDatabase(application))

    private val _categories = MutableLiveData<List<Category>>()
    val categories: LiveData<List<Category>> = _categories

    private val _expense = MutableLiveData<Expense?>()
    val expense: LiveData<Expense?> = _expense

    fun loadCategoriesByType(type: Int) {
        viewModelScope.launch {
            _categories.postValue(repository.getCategoriesByTypeList(type))
        }
    }

    fun loadExpense(id: Long) {
        viewModelScope.launch {
            _expense.postValue(repository.getExpenseById(id))
        }
    }

    fun save(expense: Expense) {
        viewModelScope.launch {
            if (expense.id == 0L) {
                repository.insertExpense(expense)
            } else {
                repository.updateExpense(expense)
            }
        }
    }
}
