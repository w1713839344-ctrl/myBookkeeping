package com.example.mybookkeeping.ui.main

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mybookkeeping.data.entity.Category
import com.example.mybookkeeping.data.entity.Expense
import com.example.mybookkeeping.databinding.ItemExpenseBinding
import java.text.SimpleDateFormat
import java.util.*

class ExpenseAdapter(
    private var categories: List<Category> = emptyList(),
    private var dailyTotals: Map<String, Double> = emptyMap(),
    private val onItemClick: (Expense) -> Unit,
    private val onItemLongClick: (Expense) -> Boolean
) : ListAdapter<Expense, ExpenseAdapter.VH>(DiffCallback()) {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dateHeaderFormat = SimpleDateFormat("MM月dd日 EEEE", Locale.getDefault())

    fun updateCategories(newCategories: List<Category>) {
        categories = newCategories
        notifyDataSetChanged()
    }

    fun updateDailyTotals(newTotals: Map<String, Double>) {
        dailyTotals = newTotals
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val binding = ItemExpenseBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(binding)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = getItem(position)
        val prevItem = if (position > 0) getItem(position - 1) else null
        holder.bind(item, prevItem)
    }

    inner class VH(private val b: ItemExpenseBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: Expense, prevItem: Expense?) {
            val showDateHeader = prevItem == null || prevItem.dateStr != item.dateStr
            b.dateHeader.visibility = if (showDateHeader) View.VISIBLE else View.GONE

            if (showDateHeader) {
                try {
                    val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(item.dateStr)
                    b.tvDateGroup.text = date?.let { dateHeaderFormat.format(it) } ?: item.dateStr
                } catch (_: Exception) {
                    b.tvDateGroup.text = item.dateStr
                }
                val dayTotal = dailyTotals[item.dateStr] ?: 0.0
                b.tvDateTotal.text = "支出: ¥${String.format("%.2f", dayTotal)}"
            }

            val category = item.categoryId?.let { cid -> categories.find { it.id == cid } }
            val catName = category?.name ?: "未分类"
            b.tvMerchant.text = catName
            b.tvRemark.text = item.remark
            b.tvRemark.visibility = if (item.remark.isBlank()) View.INVISIBLE else View.VISIBLE
            b.tvTime.text = timeFormat.format(Date(item.dateTime))

            val isIncome = item.type == 2
            val sign = if (isIncome) "+" else "-"
            val amountColor = if (isIncome) Color.parseColor("#00C853") else Color.parseColor("#212121")
            b.tvAmount.text = "$sign${String.format("%.2f", item.amount)}"
            b.tvAmount.setTextColor(amountColor)

            val color = getCategoryColor(catName)
            val drawable = GradientDrawable()
            drawable.shape = GradientDrawable.OVAL
            drawable.setColor(Color.parseColor(color))
            b.categoryIconBg.background = drawable
            b.tvCategoryIcon.text = if (catName.isNotEmpty()) catName.first().toString() else "?"
            b.tvCategoryIcon.setTextColor(Color.WHITE)

            b.root.setOnClickListener { onItemClick(item) }
            b.root.setOnLongClickListener { onItemLongClick(item) }
        }
    }

    private fun getCategoryColor(name: String): String {
        return when (name) {
            "餐饮" -> "#FF7043"
            "购物" -> "#AB47BC"
            "交通" -> "#42A5F5"
            "娱乐" -> "#EC407A"
            "医疗" -> "#EF5350"
            "住房" -> "#8D6E63"
            "通讯" -> "#66BB6A"
            "教育" -> "#FFA726"
            "工资" -> "#42A5F5"
            "兼职" -> "#AB47BC"
            "理财" -> "#FFA726"
            "礼金" -> "#EC407A"
            "其他收入" -> "#BDBDBD"
            else -> "#BDBDBD"
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Expense>() {
        override fun areItemsTheSame(old: Expense, new: Expense) = old.id == new.id
        override fun areContentsTheSame(old: Expense, new: Expense) = old == new
    }
}
