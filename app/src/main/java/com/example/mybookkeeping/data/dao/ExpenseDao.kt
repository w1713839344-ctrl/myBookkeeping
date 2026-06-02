package com.example.mybookkeeping.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.mybookkeeping.data.entity.Expense

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE dateStr LIKE :month || '%' AND type = :type ORDER BY dateTime DESC, id DESC")
    fun getByMonthAndType(month: String, type: Int): LiveData<List<Expense>>

    @Query("SELECT * FROM expenses WHERE dateStr LIKE :month || '%' ORDER BY dateTime DESC, id DESC")
    fun getByMonth(month: String): LiveData<List<Expense>>

    @Query("SELECT * FROM expenses WHERE dateStr = :dateStr ORDER BY dateTime DESC")
    suspend fun getByDate(dateStr: String): List<Expense>

    @Query("SELECT * FROM expenses WHERE dateStr LIKE :month || '%' AND type = :type ORDER BY dateTime DESC")
    suspend fun getByMonthListAndType(month: String, type: Int): List<Expense>

    @Query("SELECT * FROM expenses WHERE dateStr LIKE :month || '%' ORDER BY dateTime DESC")
    suspend fun getByMonthList(month: String): List<Expense>

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): Expense?

    @Query("SELECT * FROM expenses WHERE uniqueHash = :hash LIMIT 1")
    suspend fun findByHash(hash: String): Expense?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: Expense): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(expense: Expense): Long

    @Update
    suspend fun update(expense: Expense)

    @Delete
    suspend fun delete(expense: Expense)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT dateStr, SUM(amount) as total FROM expenses WHERE dateStr LIKE :month || '%' AND type = :type GROUP BY dateStr")
    suspend fun getDailySummaryByType(month: String, type: Int): List<DailyTotal>

    @Query("SELECT dateStr, SUM(amount) as total FROM expenses WHERE dateStr LIKE :month || '%' GROUP BY dateStr")
    suspend fun getDailySummary(month: String): List<DailyTotal>

    @Query("SELECT categoryId, SUM(amount) as total FROM expenses WHERE dateStr LIKE :month || '%' AND type = :type GROUP BY categoryId")
    suspend fun getCategorySummaryByType(month: String, type: Int): List<CategoryTotal>

    @Query("SELECT categoryId, SUM(amount) as total FROM expenses WHERE dateStr LIKE :month || '%' GROUP BY categoryId")
    suspend fun getCategorySummary(month: String): List<CategoryTotal>

    @Query("SELECT categoryId, SUM(amount) as total FROM expenses WHERE dateStr = :dateStr AND type = :type GROUP BY categoryId")
    suspend fun getCategorySummaryByDate(dateStr: String, type: Int): List<CategoryTotal>

    @Query("SELECT categoryId, SUM(amount) as total FROM expenses WHERE dateStr LIKE :year || '-%' AND type = :type GROUP BY categoryId")
    suspend fun getCategorySummaryByYear(year: String, type: Int): List<CategoryTotal>

    @Query("SELECT SUM(amount) FROM expenses WHERE dateStr = :dateStr AND type = :type")
    suspend fun getDayTotalByType(dateStr: String, type: Int): Double?

    @Query("SELECT SUM(amount) FROM expenses WHERE dateStr LIKE :year || '-%' AND type = :type")
    suspend fun getYearTotalByType(year: String, type: Int): Double?

    @Query("SELECT SUM(amount) FROM expenses WHERE dateStr LIKE :month || '%' AND type = :type")
    suspend fun getMonthTotalByType(month: String, type: Int): Double?

    @Query("SELECT * FROM expenses WHERE dateTime >= :start AND dateTime <= :end ORDER BY dateTime DESC")
    suspend fun getByDateRange(start: Long, end: Long): List<Expense>
}

data class DailyTotal(
    val dateStr: String,
    val total: Double
)

data class CategoryTotal(
    val categoryId: Long?,
    val total: Double
)
