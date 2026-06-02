package com.example.mybookkeeping.ui.stats

import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.mybookkeeping.R
import com.example.mybookkeeping.databinding.ActivityStatsBinding
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.ValueFormatter
import java.text.SimpleDateFormat
import java.util.*

class StatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatsBinding
    private lateinit var viewModel: StatsViewModel
    private var currentType = 1 // 1=支出, 2=收入
    private var periodType = "month" // day/month/year
    private var period = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        viewModel = ViewModelProvider(this)[StatsViewModel::class.java]
        period = intent.getStringExtra("month") ?: SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

        binding.tvTabExpense.setOnClickListener { switchType(1) }
        binding.tvTabIncome.setOnClickListener { switchType(2) }

        binding.tabDay.setOnClickListener { switchPeriodType("day") }
        binding.tabMonth.setOnClickListener { switchPeriodType("month") }
        binding.tabYear.setOnClickListener { switchPeriodType("year") }

        binding.tvPeriod.setOnClickListener { showPeriodPicker() }

        viewModel.categoryStats.observe(this) { list ->
            updatePieChart(list)
        }
        viewModel.totalAmount.observe(this) { total ->
            binding.tvTotal.text = "${if (currentType == 1) "支出" else "收入"}总额：¥%.2f".format(total)
        }

        updateTabUI()
        updatePeriodTypeUI()
        updatePeriodText()
        viewModel.load(period, currentType, periodType)
    }

    private fun switchType(type: Int) {
        currentType = type
        updateTabUI()
        viewModel.load(period, currentType, periodType)
    }

    private fun switchPeriodType(type: String) {
        periodType = type
        // 切换维度时，重置为当前对应的时间
        val cal = Calendar.getInstance()
        period = when (type) {
            "day" -> SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
            "year" -> SimpleDateFormat("yyyy", Locale.getDefault()).format(cal.time)
            else -> SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(cal.time)
        }
        updatePeriodTypeUI()
        updatePeriodText()
        viewModel.load(period, currentType, periodType)
    }

    private fun updateTabUI() {
        val selectedColor = ContextCompat.getColor(this, R.color.text_primary)
        val unselectedColor = ContextCompat.getColor(this, R.color.text_secondary)
        if (currentType == 1) {
            binding.tvTabExpense.setTextColor(selectedColor)
            binding.tvTabIncome.setTextColor(unselectedColor)
            binding.tvTabExpense.paint.isFakeBoldText = true
            binding.tvTabIncome.paint.isFakeBoldText = false
        } else {
            binding.tvTabExpense.setTextColor(unselectedColor)
            binding.tvTabIncome.setTextColor(selectedColor)
            binding.tvTabExpense.paint.isFakeBoldText = false
            binding.tvTabIncome.paint.isFakeBoldText = true
        }
    }

    private fun updatePeriodTypeUI() {
        val selectedBg = Color.parseColor("#FFFFFF")
        val unselectedBg = Color.parseColor("#80FFFFFF")
        val selectedText = ContextCompat.getColor(this, R.color.text_primary)
        val unselectedText = ContextCompat.getColor(this, R.color.text_secondary)

        val tabs = listOf(binding.tabDay to "day", binding.tabMonth to "month", binding.tabYear to "year")
        tabs.forEach { (view, type) ->
            if (periodType == type) {
                view.setBackgroundColor(selectedBg)
                view.setTextColor(selectedText)
                view.paint.isFakeBoldText = true
            } else {
                view.setBackgroundColor(unselectedBg)
                view.setTextColor(unselectedText)
                view.paint.isFakeBoldText = false
            }
        }
    }

    private fun updatePeriodText() {
        binding.tvPeriod.text = when (periodType) {
            "day" -> period
            "year" -> "${period}年"
            else -> period
        }
    }

    private fun showPeriodPicker() {
        val cal = Calendar.getInstance()
        when (periodType) {
            "day" -> {
                try {
                    cal.time = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(period) ?: Date()
                } catch (_: Exception) {}
                DatePickerDialog(this, { _, y, m, d ->
                    period = String.format("%04d-%02d-%02d", y, m + 1, d)
                    updatePeriodText()
                    viewModel.load(period, currentType, periodType)
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
            }
            "month" -> {
                try {
                    cal.time = SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(period) ?: Date()
                } catch (_: Exception) {}
                DatePickerDialog(this, { _, y, m, _ ->
                    period = String.format("%04d-%02d", y, m + 1)
                    updatePeriodText()
                    viewModel.load(period, currentType, periodType)
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 1).show()
            }
            "year" -> {
                try {
                    cal.time = SimpleDateFormat("yyyy", Locale.getDefault()).parse(period) ?: Date()
                } catch (_: Exception) {}
                DatePickerDialog(this, { _, y, _, _ ->
                    period = String.format("%04d", y)
                    updatePeriodText()
                    viewModel.load(period, currentType, periodType)
                }, cal.get(Calendar.YEAR), 0, 1).show()
            }
        }
    }

    private fun updatePieChart(list: List<CategoryStat>) {
        if (list.isEmpty()) {
            binding.pieChart.clear()
            binding.pieChart.invalidate()
            return
        }
        val entries = list.map { PieEntry(it.amount.toFloat(), it.name) }
        val baseColors = listOf(
            Color.parseColor("#FF6384"),
            Color.parseColor("#36A2EB"),
            Color.parseColor("#FFCE56"),
            Color.parseColor("#4BC0C0"),
            Color.parseColor("#9966FF"),
            Color.parseColor("#FF9F40"),
            Color.parseColor("#C9CBCF"),
            Color.parseColor("#7CFC00"),
            Color.parseColor("#FA8072"),
            Color.parseColor("#00CED1")
        )
        val total = list.sumOf { it.amount }
        val dataSet = PieDataSet(entries, "").apply {
            colors = List(entries.size) { index -> baseColors[index % baseColors.size] }
            valueTextSize = 9f
            valueTextColor = Color.WHITE
            valueFormatter = object : ValueFormatter() {
                override fun getPieLabel(value: Float, pieEntry: PieEntry?): String {
                    val percent = if (total > 0) value / total.toFloat() * 100 else 0f
                    val label = pieEntry?.label ?: ""
                    return "$label\n${"%.1f".format(percent)}%\n¥${"%.0f".format(value)}"
                }
            }
        }
        binding.pieChart.apply {
            data = PieData(dataSet)
            description.isEnabled = false
            isRotationEnabled = true
            legend.isEnabled = false
            setDrawEntryLabels(false)
            setUsePercentValues(false)
            invalidate()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
