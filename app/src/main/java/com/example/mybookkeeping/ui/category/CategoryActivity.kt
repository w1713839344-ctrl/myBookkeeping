package com.example.mybookkeeping.ui.category

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.ViewGroup
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mybookkeeping.R
import com.example.mybookkeeping.data.entity.Category
import com.example.mybookkeeping.databinding.ActivityCategoryBinding
import com.example.mybookkeeping.databinding.ItemCategoryBinding
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class CategoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCategoryBinding
    private lateinit var viewModel: CategoryViewModel
    private lateinit var adapter: CategoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        viewModel = ViewModelProvider(this)[CategoryViewModel::class.java]
        adapter = CategoryAdapter(
            onEdit = { cat -> showEditDialog(cat) },
            onDelete = { cat -> viewModel.delete(cat) }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        binding.tvTabExpense.setOnClickListener { switchType(1) }
        binding.tvTabIncome.setOnClickListener { switchType(2) }

        binding.fabAdd.setOnClickListener {
            showAddDialog()
        }

        viewModel.categories.observe(this) {
            adapter.submitList(it)
        }

        switchType(1)
    }

    private fun switchType(type: Int) {
        val selectedColor = resources.getColor(R.color.text_primary, theme)
        val unselectedColor = resources.getColor(R.color.text_secondary, theme)
        if (type == 1) {
            binding.tvTabExpense.setTextColor(selectedColor)
            binding.tvTabIncome.setTextColor(unselectedColor)
        } else {
            binding.tvTabExpense.setTextColor(unselectedColor)
            binding.tvTabIncome.setTextColor(selectedColor)
        }
        viewModel.load(type)
    }

    private fun showAddDialog() {
        val edit = EditText(this)
        AlertDialog.Builder(this)
            .setTitle("新建分类")
            .setView(edit)
            .setPositiveButton("确定") { _, _ ->
                val name = edit.text.toString().trim()
                if (name.isNotEmpty()) viewModel.add(name)
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showEditDialog(cat: Category) {
        val edit = EditText(this).apply { setText(cat.name) }
        AlertDialog.Builder(this)
            .setTitle("编辑分类")
            .setView(edit)
            .setPositiveButton("确定") { _, _ ->
                val name = edit.text.toString().trim()
                if (name.isNotEmpty()) viewModel.update(cat.copy(name = name))
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}

class CategoryAdapter(
    private val onEdit: (Category) -> Unit,
    private val onDelete: (Category) -> Unit
) : ListAdapter<Category, CategoryAdapter.VH>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(getItem(position))
    }

    inner class VH(private val b: ItemCategoryBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: Category) {
            b.tvName.text = item.name
            b.btnEdit.setOnClickListener { onEdit(item) }
            b.btnDelete.setOnClickListener { onDelete(item) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<Category>() {
        override fun areItemsTheSame(old: Category, new: Category) = old.id == new.id
        override fun areContentsTheSame(old: Category, new: Category) = old == new
    }
}
