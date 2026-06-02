package com.example.mybookkeeping.ui.addedit

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.mybookkeeping.data.entity.Category
import com.example.mybookkeeping.databinding.ItemCategoryGridBinding

class CategoryGridAdapter(
    private val onItemClick: (Category) -> Unit
) : ListAdapter<Category, CategoryGridAdapter.VH>(DiffCallback()) {

    private var selectedId: Long? = null

    fun setSelectedCategory(id: Long?) {
        selectedId = id
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemCategoryGridBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val b: ItemCategoryGridBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: Category) {
            b.tvCategoryName.text = item.name
            b.tvCategoryIcon.text = if (item.name.isNotEmpty()) item.name.first().toString() else "?"

            val isSelected = selectedId == item.id
            val color = when (item.name) {
                "餐饮" -> "#FF7043"
                "购物" -> "#AB47BC"
                "交通" -> "#42A5F5"
                "娱乐" -> "#EC407A"
                "医疗" -> "#EF5350"
                "住房" -> "#8D6E63"
                "通讯" -> "#66BB6A"
                "教育" -> "#FFA726"
                else -> "#BDBDBD"
            }

            val drawable = GradientDrawable()
            drawable.shape = GradientDrawable.OVAL
            if (isSelected) {
                drawable.setColor(Color.parseColor(color))
                b.tvCategoryIcon.setTextColor(Color.WHITE)
            } else {
                drawable.setColor(Color.parseColor("#F5F5F5"))
                b.tvCategoryIcon.setTextColor(Color.parseColor(color))
            }
            b.categoryIconBg.background = drawable

            b.root.setOnClickListener { onItemClick(item) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Category>() {
        override fun areItemsTheSame(old: Category, new: Category) = old.id == new.id
        override fun areContentsTheSame(old: Category, new: Category) = old == new
    }
}
