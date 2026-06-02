package com.example.mybookkeeping.data.repository

import com.example.mybookkeeping.data.AppDatabase
import com.example.mybookkeeping.data.entity.Category
import com.example.mybookkeeping.data.entity.Expense
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ExpenseRepository(private val db: AppDatabase) {

    private val expenseDao = db.expenseDao()
    private val categoryDao = db.categoryDao()

    fun getExpensesByMonth(month: String) = expenseDao.getByMonth(month)
    fun getExpensesByMonthAndType(month: String, type: Int) = expenseDao.getByMonthAndType(month, type)

    suspend fun getExpenseById(id: Long) = expenseDao.getById(id)

    suspend fun insertExpense(expense: Expense): Long {
        return expenseDao.insert(expense)
    }

    suspend fun updateExpense(expense: Expense) {
        expenseDao.update(expense)
    }

    suspend fun deleteExpense(expense: Expense) {
        expenseDao.delete(expense)
    }

    suspend fun deleteExpenseById(id: Long) {
        expenseDao.deleteById(id)
    }

    suspend fun getExpensesByDate(dateStr: String) = expenseDao.getByDate(dateStr)

    suspend fun getExpensesByMonthList(month: String) = expenseDao.getByMonthList(month)
    suspend fun getExpensesByMonthListAndType(month: String, type: Int) = expenseDao.getByMonthListAndType(month, type)

    suspend fun findByHash(hash: String) = expenseDao.findByHash(hash)

    suspend fun insertIfNotDuplicate(expense: Expense): Long {
        return withContext(Dispatchers.IO) {
            if (expense.uniqueHash.isNotBlank()) {
                val existing = expenseDao.findByHash(expense.uniqueHash)
                if (existing != null) return@withContext existing.id
            }
            expenseDao.insert(expense)
        }
    }

    suspend fun getDailySummary(month: String) = expenseDao.getDailySummary(month)
    suspend fun getDailySummaryByType(month: String, type: Int) = expenseDao.getDailySummaryByType(month, type)

    suspend fun getCategorySummary(month: String) = expenseDao.getCategorySummary(month)
    suspend fun getCategorySummaryByType(month: String, type: Int) = expenseDao.getCategorySummaryByType(month, type)
    suspend fun getCategorySummaryByDate(dateStr: String, type: Int) = expenseDao.getCategorySummaryByDate(dateStr, type)
    suspend fun getCategorySummaryByYear(year: String, type: Int) = expenseDao.getCategorySummaryByYear(year, type)
    suspend fun getDayTotalByType(dateStr: String, type: Int) = expenseDao.getDayTotalByType(dateStr, type) ?: 0.0
    suspend fun getYearTotalByType(year: String, type: Int) = expenseDao.getYearTotalByType(year, type) ?: 0.0

    suspend fun getMonthTotalByType(month: String, type: Int): Double {
        return expenseDao.getMonthTotalByType(month, type) ?: 0.0
    }

    suspend fun getByDateRange(start: Long, end: Long) = expenseDao.getByDateRange(start, end)

    // Category
    fun getAllCategories() = categoryDao.getAll()
    fun getCategoriesByType(type: Int) = categoryDao.getByType(type)

    suspend fun getAllCategoriesList() = categoryDao.getAllList()
    suspend fun getCategoriesByTypeList(type: Int) = categoryDao.getByTypeList(type)

    suspend fun insertCategory(category: Category): Long = categoryDao.insert(category)

    suspend fun updateCategory(category: Category) = categoryDao.update(category)

    suspend fun deleteCategory(category: Category) = categoryDao.delete(category)

    suspend fun getDefaultExpenseCategories(): List<Category> {
        return listOf(
            Category(name = "餐饮", sortOrder = 1, type = 1),
            Category(name = "购物", sortOrder = 2, type = 1),
            Category(name = "交通", sortOrder = 3, type = 1),
            Category(name = "娱乐", sortOrder = 4, type = 1),
            Category(name = "医疗", sortOrder = 5, type = 1),
            Category(name = "住房", sortOrder = 6, type = 1),
            Category(name = "通讯", sortOrder = 7, type = 1),
            Category(name = "教育", sortOrder = 8, type = 1),
            Category(name = "其他", sortOrder = 9, type = 1)
        )
    }

    suspend fun getDefaultIncomeCategories(): List<Category> {
        return listOf(
            Category(name = "工资", sortOrder = 1, type = 2),
            Category(name = "兼职", sortOrder = 2, type = 2),
            Category(name = "理财", sortOrder = 3, type = 2),
            Category(name = "礼金", sortOrder = 4, type = 2),
            Category(name = "其他收入", sortOrder = 5, type = 2)
        )
    }

    suspend fun initDefaultCategories() {
        val list = categoryDao.getAllList()
        if (list.isEmpty()) {
            getDefaultExpenseCategories().forEach { categoryDao.insert(it) }
            getDefaultIncomeCategories().forEach { categoryDao.insert(it) }
        }
    }
}
