package com.example.mybookkeeping.ui.addedit

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.example.mybookkeeping.R
import com.example.mybookkeeping.data.entity.Expense
import com.example.mybookkeeping.databinding.ActivityAddEditExpenseBinding
import java.text.SimpleDateFormat
import java.util.*

class AddEditExpenseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditExpenseBinding
    private lateinit var viewModel: AddEditViewModel
    private var expenseId: Long = 0
    private var selectedTime: Calendar = Calendar.getInstance()
    private var selectedCategoryId: Long? = null
    private var currentType: Int = 1 // 1=支出, 2=收入
    private lateinit var categoryAdapter: CategoryGridAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[AddEditViewModel::class.java]
        expenseId = intent.getLongExtra("expense_id", 0)

        binding.tvCancel.setOnClickListener { finish() }
        binding.tvSave.setOnClickListener { save() }

        updateDateTimeText()
        binding.tvDateTime.setOnClickListener { pickDateTime() }

        categoryAdapter = CategoryGridAdapter(
            onItemClick = { category ->
                selectedCategoryId = category.id
                categoryAdapter.setSelectedCategory(category.id)
            }
        )
        binding.recyclerCategory.layoutManager = GridLayoutManager(this, 4)
        binding.recyclerCategory.adapter = categoryAdapter

        // Tab 切换
        binding.tvTabExpense.setOnClickListener { switchType(1) }
        binding.tvTabIncome.setOnClickListener { switchType(2) }

        viewModel.categories.observe(this) { list ->
            categoryAdapter.submitList(list)
            if (expenseId != 0L) {
                viewModel.loadExpense(expenseId)
            }
        }

        viewModel.expense.observe(this) { exp ->
            exp?.let {
                currentType = it.type
                updateTabUI()
                viewModel.loadCategoriesByType(currentType)
                fillData(it)
            } ?: run {
                viewModel.loadCategoriesByType(currentType)
            }
        }

        if (expenseId == 0L) {
            viewModel.loadCategoriesByType(currentType)
        }
    }

    private fun switchType(type: Int) {
        currentType = type
        updateTabUI()
        selectedCategoryId = null
        categoryAdapter.setSelectedCategory(null)
        viewModel.loadCategoriesByType(type)
    }

    private fun updateTabUI() {
        val selectedColor = ContextCompat.getColor(this, R.color.text_primary)
        val unselectedColor = Color.parseColor("#80FFFFFF")
        if (currentType == 1) {
            binding.tvTabExpense.setTextColor(selectedColor)
            binding.tvTabIncome.setTextColor(unselectedColor)
            binding.tvTabExpense.textSize = 18f
            binding.tvTabIncome.textSize = 18f
        } else {
            binding.tvTabExpense.setTextColor(unselectedColor)
            binding.tvTabIncome.setTextColor(selectedColor)
            binding.tvTabExpense.textSize = 18f
            binding.tvTabIncome.textSize = 18f
        }
    }

    private fun fillData(expense: Expense) {
        binding.etAmount.setText(expense.amount.toString())
        binding.etRemark.setText(expense.remark)
        selectedTime.timeInMillis = expense.dateTime
        updateDateTimeText()
        expense.categoryId?.let { cid ->
            selectedCategoryId = cid
            categoryAdapter.setSelectedCategory(cid)
        }
    }

    private fun pickDateTime() {
        DatePickerDialog(this, { _, y, m, d ->
            TimePickerDialog(this, { _, h, min ->
                selectedTime.set(y, m, d, h, min)
                updateDateTimeText()
            }, selectedTime.get(Calendar.HOUR_OF_DAY), selectedTime.get(Calendar.MINUTE), true).show()
        }, selectedTime.get(Calendar.YEAR), selectedTime.get(Calendar.MONTH), selectedTime.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun updateDateTimeText() {
        val fmt = SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault())
        binding.tvDateTime.text = fmt.format(selectedTime.time)
    }

    private fun save() {
        val amountStr = binding.etAmount.text.toString()
        if (amountStr.isBlank()) {
            Toast.makeText(this, "请输入金额", Toast.LENGTH_SHORT).show()
            return
        }
        val amount = amountStr.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            Toast.makeText(this, "金额无效", Toast.LENGTH_SHORT).show()
            return
        }

        val remark = binding.etRemark.text.toString()
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(selectedTime.time)
        val catName = categoryAdapter.currentList.find { it.id == selectedCategoryId }?.name ?: ""

        val expense = Expense(
            id = expenseId,
            amount = amount,
            merchant = catName,
            dateTime = selectedTime.timeInMillis,
            dateStr = dateStr,
            categoryId = selectedCategoryId,
            remark = remark,
            type = currentType
        )
        viewModel.save(expense)
        Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show()
        finish()
    }
}
