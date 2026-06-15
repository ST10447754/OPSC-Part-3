package com.example.budgetapp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.budgetapp.adapter.TransactionAdapter
import com.example.budgetapp.data.AppDatabase
import com.example.budgetapp.data.BudgetRepository
import com.example.budgetapp.data.SessionManager
import com.example.budgetapp.databinding.ActivityMainBinding
import com.example.budgetapp.model.ExpenseEntity
import com.example.budgetapp.model.MonthlyGoalEntity
import com.example.budgetapp.utils.BudgetInsights
import com.example.budgetapp.utils.DateUtils

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repository: BudgetRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var transactionAdapter: TransactionAdapter

    private var currentUserId: Long = -1L
    private var currentSpent: Double = 0.0
    private var currentGoal: MonthlyGoalEntity? = null
    private var categoryCount: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        repository = BudgetRepository(AppDatabase.getDatabase(this).budgetDao())
        sessionManager = SessionManager(this)
        currentUserId = sessionManager.getUserId()
        if (currentUserId == -1L) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupRecyclerView()
        setupListeners()
        setupDashboardHeader()
        observeDashboardData()
    }

    private fun setupDashboardHeader() {
        binding.tvGreeting.text = "Welcome back, ${sessionManager.getUsername()}"
        binding.tvMonthLabel.text = DateUtils.currentMonthLabel()
    }

    private fun setupRecyclerView() {
        transactionAdapter = TransactionAdapter(emptyList()) { expense ->
            openPhotoIfAvailable(expense)
        }
        binding.rvRecentTransactions.layoutManager = LinearLayoutManager(this)
        binding.rvRecentTransactions.adapter = transactionAdapter
        binding.rvRecentTransactions.addItemDecoration(
            DividerItemDecoration(this, DividerItemDecoration.VERTICAL)
        )
    }

    private fun setupListeners() {
        binding.fabAddTransaction.setOnClickListener {
            startActivity(Intent(this, AddTransactionActivity::class.java))
        }
        binding.btnSeeAll.setOnClickListener {
            startActivity(Intent(this, TransactionHistoryActivity::class.java))
        }
        binding.btnManageCategories.setOnClickListener {
            startActivity(Intent(this, CategoryManagementActivity::class.java))
        }
        binding.btnSetGoals.setOnClickListener {
            startActivity(Intent(this, GoalSettingsActivity::class.java))
        }
        binding.btnViewReports.setOnClickListener {
            startActivity(Intent(this, TransactionHistoryActivity::class.java))
        }
        binding.btnLogout.setOnClickListener {
            sessionManager.clear()
            Toast.makeText(this, "You have been logged out.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun observeDashboardData() {
        val monthStart = DateUtils.startOfCurrentMonth()
        val monthEnd = DateUtils.endOfCurrentMonth()
        val monthKey = DateUtils.monthKey()

        // Live dashboard updates keep the summary cards in sync whenever Room data changes.
        repository.observeRecentExpenses(currentUserId, 5).observe(this) { expenses ->
            transactionAdapter.updateData(expenses)
            binding.tvEmptyState.text =
                if (expenses.isEmpty()) "No expenses logged yet. Tap Add Expense to create your first entry."
                else ""
        }

        repository.observeTotalSpent(currentUserId, monthStart, monthEnd).observe(this) { spent ->
            currentSpent = spent
            renderSummary()
        }

        repository.observeMonthlyGoal(currentUserId, monthKey).observe(this) { goal ->
            currentGoal = goal
            renderSummary()
        }

        repository.observeCategoryTotals(currentUserId, monthStart, monthEnd).observe(this) { totals ->
            binding.tvCategorySummary.text = BudgetInsights.categoryBreakdown(totals)
        }

        repository.observeCategories(currentUserId).observe(this) { categories ->
            categoryCount = categories.size
            renderSummary()
        }
    }

    private fun renderSummary() {
        val goal = currentGoal
        binding.tvTotalBalance.text = "R ${"%.2f".format(currentSpent)}"
        binding.tvIncomeLabel.text = "Min Goal"
        binding.tvExpenseLabel.text = "Max Goal"

        if (goal == null) {
            binding.tvIncome.text = "Not set"
            binding.tvExpense.text = "Not set"
            binding.progressMin.progress = 0
            binding.progressMax.progress = 0
            binding.tvBadge.text = BudgetInsights.badgeMessage(currentSpent, 0.0, 0.0)
            binding.tvPoints.text = "Points: ${BudgetInsights.points(currentSpent, 0.0, categoryCount)}"
            binding.tvWarningLabel.text = "Warning threshold: set your monthly goals first"
            return
        }

        binding.tvIncome.text = "R ${"%.2f".format(goal.minGoal)}"
        binding.tvExpense.text = "R ${"%.2f".format(goal.maxGoal)}"
        // Two progress bars make it easy to explain how current spending compares to both targets.
        binding.progressMin.progress = BudgetInsights.minProgress(currentSpent, goal.minGoal)
        binding.progressMax.progress = BudgetInsights.maxProgress(currentSpent, goal.maxGoal)
        binding.tvBadge.text = BudgetInsights.badgeMessage(currentSpent, goal.minGoal, goal.maxGoal)
        binding.tvPoints.text = "Points: ${BudgetInsights.points(currentSpent, goal.maxGoal, categoryCount)}"
        binding.tvWarningLabel.text = "Warning threshold: ${goal.warningPercent}% of your max goal"
    }

    private fun openPhotoIfAvailable(expense: ExpenseEntity) {
        if (expense.photoUri.isNullOrBlank()) {
            Toast.makeText(this, "No photo stored for this expense.", Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(
            Intent(this, PhotoPreviewActivity::class.java)
                .putExtra(PhotoPreviewActivity.EXTRA_PHOTO_URI, expense.photoUri)
                .putExtra(PhotoPreviewActivity.EXTRA_TITLE, expense.title)
        )
    }
}
