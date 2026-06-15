package com.example.budgetapp

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.LiveData
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.budgetapp.adapter.TransactionAdapter
import com.example.budgetapp.data.CategorySpending
import com.example.budgetapp.data.AppDatabase
import com.example.budgetapp.data.BudgetRepository
import com.example.budgetapp.data.SessionManager
import com.example.budgetapp.databinding.ActivityTransactionHistoryBinding
import com.example.budgetapp.model.ExpenseEntity
import com.example.budgetapp.model.MonthlyGoalEntity
import com.example.budgetapp.utils.BudgetInsights
import com.example.budgetapp.utils.DateUtils
import java.util.Calendar

class TransactionHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTransactionHistoryBinding
    private lateinit var repository: BudgetRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var transactionAdapter: TransactionAdapter
    private var currentUserId: Long = -1L
    private var currentCategoryTotals = emptyList<CategorySpending>()
    private var currentMinGoal = 0.0
    private var currentMaxGoal = 0.0
    private var expensesSource: LiveData<List<ExpenseEntity>>? = null
    private var totalSource: LiveData<Double>? = null
    private var categoryTotalsSource: LiveData<List<CategorySpending>>? = null
    private var goalSource: LiveData<MonthlyGoalEntity?>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTransactionHistoryBinding.inflate(layoutInflater)
        repository = BudgetRepository(AppDatabase.getDatabase(this).budgetDao())
        sessionManager = SessionManager(this)
        currentUserId = sessionManager.getUserId()
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        if (currentUserId == -1L) {
            finish()
            return
        }

        setupRecyclerView()
        setupUi()
    }

    private fun setupRecyclerView() {
        transactionAdapter = TransactionAdapter(emptyList()) { expense ->
            openPhotoIfAvailable(expense)
        }
        binding.rvTransaction.layoutManager = LinearLayoutManager(this)
        binding.rvTransaction.adapter = transactionAdapter
        binding.rvTransaction.addItemDecoration(
            DividerItemDecoration(this, DividerItemDecoration.VERTICAL)
        )
    }

    private fun setupUi() {
        binding.etStartDate.setText(DateUtils.formatDate(DateUtils.startOfCurrentMonth()))
        binding.etEndDate.setText(DateUtils.formatDate(DateUtils.endOfCurrentMonth()))
        binding.etStartDate.setOnClickListener { pickDate { binding.etStartDate.setText(it) } }
        binding.etEndDate.setOnClickListener { pickDate { binding.etEndDate.setText(it) } }
        binding.btnApplyFilter.setOnClickListener { applyFilter() }
        binding.btnBackDashboard.setOnClickListener { finish() }
        applyFilter()
    }

    private fun pickDate(onSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selected = Calendar.getInstance().apply { set(year, month, day) }
                onSelected(DateUtils.formatDate(selected.timeInMillis))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun applyFilter() {
        val start = DateUtils.parseDate(binding.etStartDate.text.toString())
        val end = DateUtils.parseDate(binding.etEndDate.text.toString())
        if (start == null || end == null) {
            Toast.makeText(this, "Please select a valid start and end date.", Toast.LENGTH_SHORT).show()
            return
        }

        val startTime = DateUtils.startOfDay(start)
        val endTime = DateUtils.endOfDay(end)

        clearFilterObservers()

        expensesSource = repository.observeExpensesByPeriod(currentUserId, startTime, endTime)
        totalSource = repository.observeTotalSpent(currentUserId, startTime, endTime)
        categoryTotalsSource = repository.observeCategoryTotals(currentUserId, startTime, endTime)
        goalSource = repository.observeMonthlyGoal(currentUserId, DateUtils.monthKey(startTime))

        expensesSource?.observe(this) { expenses ->
            transactionAdapter.updateData(expenses)
            binding.tvResultCount.text = "Entries found: ${expenses.size}"
        }
        totalSource?.observe(this) { total ->
            binding.tvBalanceAmount.text = "R ${"%.2f".format(total)}"
        }
        categoryTotalsSource?.observe(this) { totals ->
            currentCategoryTotals = totals
            binding.tvCategoryTotals.text = BudgetInsights.categoryBreakdown(totals)
            renderChart()
        }
        goalSource?.observe(this) { goal ->
            currentMinGoal = goal?.minGoal ?: 0.0
            currentMaxGoal = goal?.maxGoal ?: 0.0
            renderChart()
        }
    }

    private fun clearFilterObservers() {
        expensesSource?.removeObservers(this)
        totalSource?.removeObservers(this)
        categoryTotalsSource?.removeObservers(this)
        goalSource?.removeObservers(this)
    }

    private fun renderChart() {
        binding.chartCategorySpending.setChartData(currentCategoryTotals, currentMinGoal, currentMaxGoal)
    }

    private fun openPhotoIfAvailable(expense: ExpenseEntity) {
        if (expense.photoUri.isNullOrBlank()) {
            Toast.makeText(this, "This expense has no stored photo.", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(
            Intent(this, PhotoPreviewActivity::class.java)
                .putExtra(PhotoPreviewActivity.EXTRA_PHOTO_URI, expense.photoUri)
                .putExtra(PhotoPreviewActivity.EXTRA_TITLE, expense.title)
        )
    }
}
