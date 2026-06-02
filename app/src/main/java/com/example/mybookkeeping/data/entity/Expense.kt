package com.example.mybookkeeping.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId"), Index("dateStr"), Index("uniqueHash")]
)
data class Expense(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val amount: Double,
    val merchant: String = "",
    val dateTime: Long,         // 时间戳
    val dateStr: String,        // yyyy-MM-dd，方便按天查询
    val categoryId: Long? = null,
    val remark: String = "",
    val source: String = "manual", // manual / notification / csv
    val uniqueHash: String = "",   // 用于自动去重
    val type: Int = 1              // 1=支出, 2=收入
)
