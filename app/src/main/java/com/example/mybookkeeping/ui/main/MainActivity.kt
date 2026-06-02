package com.example.mybookkeeping.ui.main

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mybookkeeping.R
import com.example.mybookkeeping.databinding.ActivityMainBinding
import com.example.mybookkeeping.ui.addedit.AddEditExpenseActivity
import com.example.mybookkeeping.ui.category.CategoryActivity
import com.example.mybookkeeping.ui.stats.StatsActivity
import com.example.mybookkeeping.util.CsvUtil
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: MainViewModel
    private lateinit var adapter: ExpenseAdapter
    private var currentTabType = 1 // 1=支出

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        adapter = ExpenseAdapter(
            categories = emptyList(),
            dailyTotals = emptyMap(),
            onItemClick = { expense ->
                val intent = Intent(this, AddEditExpenseActivity::class.java).apply {
                    putExtra("expense_id", expense.id)
                }
                startActivity(intent)
            },
            onItemLongClick = { expense ->
                AlertDialog.Builder(this)
                    .setTitle("删除记录")
                    .setMessage("确定删除这条记录？")
                    .setPositiveButton("删除") { _, _ ->
                        viewModel.deleteExpense(expense.id)
                    }
                    .setNegativeButton("取消", null)
                    .show()
                true
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.setHasFixedSize(true)
        binding.recyclerView.adapter = adapter

        binding.tvMonth.setOnClickListener { showMonthPicker() }
        binding.btnMonthSelector.setOnClickListener { showMonthPicker() }

        binding.fabAdd.setOnClickListener {
            startActivity(Intent(this, AddEditExpenseActivity::class.java))
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_detail -> true
                R.id.nav_chart -> {
                    startActivity(Intent(this, StatsActivity::class.java).apply {
                        putExtra("month", viewModel.currentMonth.value ?: "")
                    })
                    true
                }
                R.id.nav_category -> {
                    startActivity(Intent(this, CategoryActivity::class.java))
                    true
                }
                R.id.nav_more -> {
                    showMoreMenu()
                    true
                }
                else -> false
            }
        }

        binding.chart.setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
            override fun onValueSelected(e: Entry?, h: Highlight?) {
                val day = e?.x?.toInt() ?: return
                val monthStr = viewModel.currentMonth.value ?: return
                val dateStr = String.format("%s-%02d", monthStr, day)
                showDayDetail(dateStr)
            }
            override fun onNothingSelected() {}
        })

        binding.tabExpense.setOnClickListener { switchTab(1, binding.tabExpense) }
        binding.tabIncome.setOnClickListener { switchTab(2, binding.tabIncome) }

        viewModel.currentMonth.observe(this) { month ->
            updateHeaderMonth(month)
        }

        viewModel.expensesByMonth.observe(this) { list ->
            adapter.submitList(list)
        }

        viewModel.dailyTotals.observe(this) { map ->
            adapter.updateDailyTotals(map)
        }

        viewModel.allCategories.observe(this) { cats ->
            adapter.updateCategories(cats)
        }

        viewModel.monthIncome.observe(this) { total ->
            binding.tvIncome.text = String.format("%.2f", total)
        }

        viewModel.monthExpense.observe(this) { total ->
            binding.tvMonthTotal.text = String.format("%.2f", total)
        }

        viewModel.monthBalance.observe(this) { balance ->
            val color = if (balance >= 0) Color.parseColor("#00C853") else Color.parseColor("#EF5350")
            binding.tvBalance.setTextColor(color)
            binding.tvBalance.text = "结余: ¥${String.format("%.2f", balance)}"
        }

        // 加载图表数据（同时加载支出和收入）
        viewModel.currentMonth.observe(this) {
            loadChartData()
        }

        requestStoragePermission()
    }

    override fun onResume() {
        super.onResume()
        viewModel.setType(currentTabType)
        loadChartData()
    }

    private fun switchTab(type: Int, selectedView: TextView) {
        currentTabType = type
        viewModel.setType(type)

        val tabs = listOf(binding.tabExpense, binding.tabIncome)
        tabs.forEach {
            it.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            it.textSize = 14f
            it.paint.isFakeBoldText = false
        }
        selectedView.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        selectedView.textSize = 15f
        selectedView.paint.isFakeBoldText = true

        binding.tabIndicator.post {
            val location = IntArray(2)
            selectedView.getLocationOnScreen(location)
            val parentLocation = IntArray(2)
            binding.tabLayout.getLocationOnScreen(parentLocation)
            val left = location[0] - parentLocation[0]
            binding.tabIndicator.x = left.toFloat()
            binding.tabIndicator.layoutParams.width = selectedView.width
            binding.tabIndicator.requestLayout()
        }
    }

    private fun updateHeaderMonth(month: String) {
        try {
            val cal = Calendar.getInstance()
            cal.time = SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(month) ?: Date()
            binding.tvYear.text = "${cal.get(Calendar.YEAR)}年"
            binding.tvMonth.text = String.format("%02d月", cal.get(Calendar.MONTH) + 1)
        } catch (_: Exception) {
            binding.tvYear.text = month.substring(0, 4) + "年"
            binding.tvMonth.text = month.substring(5) + "月"
        }
    }

    private fun showMonthPicker() {
        val cal = Calendar.getInstance()
        val monthStr = viewModel.currentMonth.value
        monthStr?.let {
            cal.time = SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(it) ?: Date()
        }
        DatePickerDialog(this, { _, y, m, _ ->
            val selected = String.format("%04d-%02d", y, m + 1)
            viewModel.setMonth(selected)
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 1).show()
    }

    private fun loadChartData() {
        val month = viewModel.currentMonth.value ?: return
        lifecycleScope.launch {
            val repo = com.example.mybookkeeping.data.repository.ExpenseRepository(
                com.example.mybookkeeping.data.AppDatabase.getDatabase(this@MainActivity)
            )
            val expenseDaily = repo.getDailySummaryByType(month, 1)
            val incomeDaily = repo.getDailySummaryByType(month, 2)
            updateChart(
                expenseDaily.associate { it.dateStr to it.total },
                incomeDaily.associate { it.dateStr to it.total }
            )
        }
    }

    private fun updateChart(expenseMap: Map<String, Double>, incomeMap: Map<String, Double>) {
        val month = viewModel.currentMonth.value ?: return
        val cal = Calendar.getInstance().apply {
            time = SimpleDateFormat("yyyy-MM", Locale.getDefault()).parse(month) ?: Date()
        }
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val expenseEntries = mutableListOf<BarEntry>()
        val incomeEntries = mutableListOf<BarEntry>()
        for (day in 1..daysInMonth) {
            val dateStr = String.format("%s-%02d", month, day)
            expenseEntries.add(BarEntry(day.toFloat(), expenseMap[dateStr]?.toFloat() ?: 0f))
            incomeEntries.add(BarEntry(day.toFloat(), incomeMap[dateStr]?.toFloat() ?: 0f))
        }

        val expenseDataSet = BarDataSet(expenseEntries, "支出").apply {
            color = Color.parseColor("#EF5350")
            valueTextSize = 7f
        }
        val incomeDataSet = BarDataSet(incomeEntries, "收入").apply {
            color = Color.parseColor("#66BB6A")
            valueTextSize = 7f
        }

        binding.chart.data = BarData(expenseDataSet, incomeDataSet)
        binding.chart.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM
            granularity = 1f
            labelCount = when {
                daysInMonth > 15 -> (daysInMonth / 5).coerceIn(2, 25)
                else -> daysInMonth.coerceIn(2, 25)
            }
            valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "${value.toInt()}"
                }
            }
        }
        binding.chart.axisLeft.apply { axisMinimum = 0f }
        binding.chart.axisRight.isEnabled = false
        binding.chart.description.isEnabled = false
        binding.chart.setScaleEnabled(false)
        binding.chart.setPinchZoom(false)
        binding.chart.legend.apply {
            verticalAlignment = com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.TOP
            horizontalAlignment = com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.RIGHT
            orientation = com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL
            setDrawInside(false)
            yOffset = 0f
        }

        val groupSpace = 0.2f
        val barSpace = 0.05f
        val barWidth = 0.35f
        binding.chart.data.barWidth = barWidth
        binding.chart.groupBars(0.5f, groupSpace, barSpace)
        binding.chart.setFitBars(true)
        binding.chart.invalidate()
    }

    private fun showDayDetail(dateStr: String) {
        lifecycleScope.launch {
            val repo = com.example.mybookkeeping.data.repository.ExpenseRepository(
                com.example.mybookkeeping.data.AppDatabase.getDatabase(this@MainActivity)
            )
            val expenses = repo.getExpensesByDate(dateStr)
            val cats = repo.getAllCategoriesList()
            val catMap = cats.associate { it.id to it.name }
            val list = expenses.map {
                val cat = it.categoryId?.let { id -> catMap[id] } ?: "未分类"
                val sign = if (it.type == 2) "+" else "-"
                "${it.merchant.ifBlank { "未命名" }}  ${sign}¥${"%.2f".format(it.amount)}  [$cat]"
            }
            val msg = if (list.isEmpty()) "该日无记录" else list.joinToString("\n")
            AlertDialog.Builder(this@MainActivity)
                .setTitle("$dateStr 明细")
                .setMessage(msg)
                .setPositiveButton("确定", null)
                .show()
        }
    }

    private fun showMoreMenu() {
        val items = arrayOf("通知权限设置", "导入CSV", "导出CSV")
        AlertDialog.Builder(this)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    1 -> pickCsvFile.launch(arrayOf("text/comma-separated-values", "text/csv", "*/*"))
                    2 -> showExportDialog()
                }
            }
            .show()
    }

    private fun showExportDialog() {
        val items = arrayOf("导出本月", "导出本年", "自定义日期范围")
        AlertDialog.Builder(this)
            .setTitle("导出账单")
            .setItems(items) { _, which ->
                when (which) {
                    0 -> exportCsv(viewModel.currentMonth.value ?: "")
                    1 -> exportCsv(SimpleDateFormat("yyyy", Locale.getDefault()).format(Date()))
                    2 -> showCustomDateExport()
                }
            }
            .show()
    }

    private fun showCustomDateExport() {
        val cal = Calendar.getInstance()
        DatePickerDialog(this, { _, y, m, d ->
            val startCal = Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }
            DatePickerDialog(this, { _, y2, m2, d2 ->
                val endCal = Calendar.getInstance().apply { set(y2, m2, d2, 23, 59, 59) }
                exportByRange(startCal.timeInMillis, endCal.timeInMillis)
            }, y, m, d).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun exportByRange(start: Long, end: Long) {
        lifecycleScope.launch {
            val uri = CsvUtil.exportByRange(this@MainActivity, start, end)
            if (uri != null) {
                Toast.makeText(this@MainActivity, "导出成功", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this@MainActivity, "导出失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportCsv(month: String) {
        lifecycleScope.launch {
            val uri = CsvUtil.exportToDownloads(this@MainActivity, month)
            if (uri != null) {
                Toast.makeText(this@MainActivity, "已导出", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this@MainActivity, "导出失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val pickCsvFile = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            lifecycleScope.launch {
                val count = CsvUtil.importFromUri(this@MainActivity, it)
                Toast.makeText(this@MainActivity, "成功导入 $count 条", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
