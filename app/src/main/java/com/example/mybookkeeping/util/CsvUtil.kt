package com.example.mybookkeeping.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.mybookkeeping.data.AppDatabase
import com.example.mybookkeeping.data.entity.Expense
import com.example.mybookkeeping.data.repository.ExpenseRepository
import com.opencsv.CSVReader
import com.opencsv.CSVWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.*

object CsvUtil {

    private val csvDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    suspend fun importFromUri(context: Context, uri: Uri): Int {
        var count = 0
        context.contentResolver.openInputStream(uri)?.use { stream ->
            CSVReader(InputStreamReader(stream, "UTF-8")).use { reader ->
                val allRows = reader.readAll()
                val dataRows = if (allRows.isNotEmpty() && allRows[0].contains("金额")) {
                    allRows.drop(1)
                } else allRows

                val db = AppDatabase.getDatabase(context)
                val repo = ExpenseRepository(db)
                val cats = repo.getAllCategoriesList()
                val catNameToId = cats.associate { it.name to it.id }

                for (row in dataRows) {
                    if (row.size < 3) continue
                    try {
                        val amount = row[0].toDoubleOrNull() ?: continue
                        val merchant = row.getOrElse(1) { "" }
                        val dateStr = row.getOrElse(2) { "" }
                        val categoryName = row.getOrElse(3) { "" }
                        val remark = row.getOrElse(4) { "" }
                        val typeStr = row.getOrElse(5) { "1" }
                        val type = typeStr.toIntOrNull() ?: 1

                        val date = csvDateFormat.parse(dateStr) ?: Date()
                        val dStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date)
                        val catId = if (categoryName.isNotBlank()) catNameToId[categoryName] else null

                        val expense = Expense(
                            amount = amount,
                            merchant = merchant,
                            dateTime = date.time,
                            dateStr = dStr,
                            categoryId = catId,
                            remark = remark,
                            source = "csv",
                            uniqueHash = md5("csv|$amount|$merchant|$dStr|$dateStr"),
                            type = type
                        )
                        repo.insertIfNotDuplicate(expense)
                        count++
                    } catch (_: Exception) {
                    }
                }
            }
        }
        return count
    }

    suspend fun exportToDownloads(context: Context, month: String): Uri? {
        val db = AppDatabase.getDatabase(context)
        val repo = ExpenseRepository(db)
        val list = repo.getExpensesByMonthList(month)
        return exportList(context, list, "$month.csv")
    }

    suspend fun exportByRange(context: Context, start: Long, end: Long): Uri? {
        val db = AppDatabase.getDatabase(context)
        val repo = ExpenseRepository(db)
        val list = repo.getByDateRange(start, end)
        val fmt = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
        val filename = "${fmt.format(Date(start))}-${fmt.format(Date(end))}.csv"
        return exportList(context, list, filename)
    }

    private suspend fun exportList(context: Context, list: List<Expense>, filename: String): Uri? {
        val db = AppDatabase.getDatabase(context)
        val repo = ExpenseRepository(db)
        val cats = repo.getAllCategoriesList()
        val catIdToName = cats.associate { it.id to it.name }

        val contentValues = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, filename)
            put(MediaStore.Downloads.MIME_TYPE, "text/csv")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
        }

        val resolver = context.contentResolver
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        } else {
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = java.io.File(dir, filename)
            Uri.fromFile(file)
        } ?: return null

        return try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                val file = java.io.File(uri.path!!)
                CSVWriter(OutputStreamWriter(file.outputStream(), "UTF-8")).use { writer ->
                    writer.writeNext(arrayOf("金额", "商户", "时间", "分类", "备注", "类型(1支出2收入)"))
                    list.forEach {
                        writer.writeNext(arrayOf(
                            it.amount.toString(),
                            it.merchant,
                            csvDateFormat.format(Date(it.dateTime)),
                            it.categoryId?.let { id -> catIdToName[id] } ?: "",
                            it.remark,
                            it.type.toString()
                        ))
                    }
                }
            } else {
                resolver.openOutputStream(uri)?.use { stream ->
                    CSVWriter(OutputStreamWriter(stream, "UTF-8")).use { writer ->
                        writer.writeNext(arrayOf("金额", "商户", "时间", "分类", "备注", "类型(1支出2收入)"))
                        list.forEach {
                            writer.writeNext(arrayOf(
                                it.amount.toString(),
                                it.merchant,
                                csvDateFormat.format(Date(it.dateTime)),
                                it.categoryId?.let { id -> catIdToName[id] } ?: "",
                                it.remark,
                                it.type.toString()
                            ))
                        }
                    }
                }
            }
            uri
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun md5(input: String): String {
        val bytes = java.security.MessageDigest.getInstance("MD5").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
