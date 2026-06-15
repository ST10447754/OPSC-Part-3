package com.example.budgetapp

import android.os.Bundle
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.budgetapp.data.AppDatabase
import com.example.budgetapp.data.BudgetRepository
import com.example.budgetapp.data.SessionManager
import com.example.budgetapp.databinding.ActivityGoalSettingsBinding
import com.example.budgetapp.model.MonthlyGoalEntity
import com.example.budgetapp.utils.DateUtils
import kotlinx.coroutines.launch

class GoalSettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGoalSettingsBinding
    private lateinit var repository: BudgetRepository
    private lateinit var sessionManager: SessionManager
    private var currentUserId: Long = -1L
    private var warningPercent: Int = 80

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGoalSettingsBinding.inflate(layoutInflater)
        repository = BudgetRepository(AppDatabase.getDatabase(this).budgetDao())
        sessionManager = SessionManager(this)
        currentUserId = sessionManager.getUserId()
        setContentView(binding.root)

        if (currentUserId == -1L) {
            finish()
            return
        }

        binding.tvGoalMonth.text = DateUtils.currentMonthLabel()
        binding.seekWarning.progress = warningPercent
        binding.tvWarningPercent.text = "$warningPercent%"
        // The assignment explicitly mentions a SeekBar, so we use it for the spending warning threshold.
        binding.seekWarning.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                warningPercent = progress.coerceAtLeast(10)
                binding.tvWarningPercent.text = "$warningPercent%"
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        repository.observeMonthlyGoal(currentUserId, DateUtils.monthKey()).observe(this) { goal ->
            if (goal != null) {
                binding.etMinGoal.setText(goal.minGoal.toString())
                binding.etMaxGoal.setText(goal.maxGoal.toString())
                warningPercent = goal.warningPercent
                binding.seekWarning.progress = warningPercent
                binding.tvWarningPercent.text = "$warningPercent%"
            }
        }

        binding.btnSaveGoals.setOnClickListener { saveGoals() }
        binding.btnBackToDashboard.setOnClickListener { finish() }
    }

    private fun saveGoals() {
        val minGoal = binding.etMinGoal.text.toString().toDoubleOrNull()
        val maxGoal = binding.etMaxGoal.text.toString().toDoubleOrNull()

        if (minGoal == null || maxGoal == null || minGoal < 0 || maxGoal <= 0) {
            Toast.makeText(this, "Enter valid minimum and maximum goals.", Toast.LENGTH_LONG).show()
            return
        }
        if (minGoal > maxGoal) {
            Toast.makeText(this, "Minimum goal cannot be higher than maximum goal.", Toast.LENGTH_LONG).show()
            return
        }

        lifecycleScope.launch {
            repository.saveMonthlyGoal(
                MonthlyGoalEntity(
                    userId = currentUserId,
                    monthKey = DateUtils.monthKey(),
                    minGoal = minGoal,
                    maxGoal = maxGoal,
                    warningPercent = warningPercent
                )
            )
            Toast.makeText(this@GoalSettingsActivity, "Monthly goals saved.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
