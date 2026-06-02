package com.example.mybookkeeping.ui.main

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
import java.text.SimpleDateFormat
import java.util.*

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ExpenseRepository
    private val dateFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())

    private val _currentMonth = MutableLiveData<String>()
    val currentMonth: LiveData<String> = _currentMonth

    private val _currentType = MutableLiveData<Int>() // 1=支出, 2=收入
    val currentType: LiveData<Int> = _currentType

    private val _expensesByMonth = MutableLiveData<List<Expense>>()
    val expensesByMonth: LiveData<List<Expense>> = _expensesByMonth

    val allCategories: LiveData<List<Category>>

    private val _dailyTotals = MutableLiveData<Map<String, Double>>()
    val dailyTotals: LiveData<Map<String, Double>> = _dailyTotals

    private val _monthIncome = MutableLiveData<Double>()
    val monthIncome: LiveData<Double> = _monthIncome

    private val _monthExpense = MutableLiveData<Double>()
    val monthExpense: LiveData<Double> = _monthExpense

    private val _monthBalance = MutableLiveData<Double>()
    val monthBalance: LiveData<Double> = _monthBalance

    init {
        val db = AppDatabase.getDatabase(application)
        repository = ExpenseRepository(db)
        _currentMonth.value = dateFormat.format(Date())
        _currentType.value = 1 // 默认支出
        allCategories = repository.getAllCategories()
        viewModelScope.launch {
            repository.initDefaultCategories()
        }
        loadData()
    }

    fun setMonth(month: String) {
        _currentMonth.value = month
        loadData()
    }

    fun setType(type: Int) {
        _currentType.value = type
        loadData()
    }

    fun previousMonth() {
        val cal = Calendar.getInstance()
        _currentMonth.value?.let {
            cal.time = dateFormat.parse(it) ?: Date()
        }
        cal.add(Calendar.MONTH, -1)
        setMonth(dateFormat.format(cal.time))
    }

    fun nextMonth() {
        val cal = Calendar.getInstance()
        _currentMonth.value?.let {
            cal.time = dateFormat.parse(it) ?: Date()
        }
        cal.add(Calendar.MONTH, 1)
        setMonth(dateFormat.format(cal.time))
    }

    private fun loadData() {
        val month = _currentMonth.value ?: return
        val type = _currentType.value ?: 1
        viewModelScope.launch {
            val list = repository.getExpensesByMonthListAndType(month, type)
            _expensesByMonth.postValue(list)

            val daily = repository.getDailySummaryByType(month, type)
            _dailyTotals.postValue(daily.associate { it.dateStr to it.total })

            val income = repository.getMonthTotalByType(month, 2)
            val expense = repository.getMonthTotalByType(month, 1)
            _monthIncome.postValue(income)
            _monthExpense.postValue(expense)
            _monthBalance.postValue(income - expense)
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpenseById(id)
            loadData()
        }
    }
}
