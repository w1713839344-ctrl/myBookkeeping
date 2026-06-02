package com.example.mybookkeeping.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.mybookkeeping.data.AppDatabase
import com.example.mybookkeeping.data.repository.ExpenseRepository
import kotlinx.coroutines.launch

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ExpenseRepository(AppDatabase.getDatabase(application))

    val categoryStats = MutableLiveData<List<CategoryStat>>()
    val totalAmount = MutableLiveData<Double>()

    fun load(period: String, type: Int, periodType: String = "month") {
        viewModelScope.launch {
            val cats = repository.getCategoriesByTypeList(type)
            val summary = when (periodType) {
                "day" -> repository.getCategorySummaryByDate(period, type)
                "year" -> repository.getCategorySummaryByYear(period, type)
                else -> repository.getCategorySummaryByType(period, type)
            }
            val catNameMap = cats.associate { it.id to it.name }
            val list = summary.map {
                val name = catNameMap[it.categoryId] ?: "未分类"
                CategoryStat(name, it.total)
            }.sortedByDescending { it.amount }
            categoryStats.postValue(list)
            totalAmount.postValue(list.sumOf { it.amount })
        }
    }
}

data class CategoryStat(val name: String, val amount: Double)
