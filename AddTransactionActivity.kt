package com.example.budgetapp

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.budgetapp.data.AppDatabase
import com.example.budgetapp.data.BudgetRepository
import com.example.budgetapp.data.SessionManager
import com.example.budgetapp.databinding.ActivityAddTransactionBinding
import com.example.budgetapp.model.CategoryEntity
import com.example.budgetapp.model.ExpenseEntity
import com.example.budgetapp.utils.BudgetInsights
import com.example.budgetapp.utils.DateUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddTransactionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddTransactionBinding
    private lateinit var repository: BudgetRepository
    private lateinit var sessionManager: SessionManager

    private var selectedImageUri: Uri? = null
    private var categoryItems: List<CategoryEntity> = emptyList()
    private var currentUserId: Long = -1L

    private val pickMedia = registerForActivityResult(OpenDocument()) { uri ->
        if (uri != null) {
            // Persisting read access lets the user open the same photo again from history later.
            selectedImageUri = uri
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            binding.ivTransactionPhoto.setImageURI(uri)
            Log.i("BudgetApp", "Photo selected: $uri")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddTransactionBinding.inflate(layoutInflater)
        repository = BudgetRepository(AppDatabase.getDatabase(this).budgetDao())
        sessionManager = SessionManager(this)
        currentUserId = sessionManager.getUserId()
        setContentView(binding.root)

        if (currentUserId == -1L) {
            finish()
            return
        }

        setupUi()
    }

    private fun setupUi() {
        repository.observeCategories(currentUserId).observe(this) { categories ->
            categoryItems = categories
            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                categories.map { it.name }
            )
            binding.spinnerCategory.adapter = adapter
            binding.tvCategoryHint.text =
                if (categories.isEmpty()) "No categories yet. Add one from the dashboard first."
                else "Choose the category for this expense."
        }

        binding.etDate.setText(DateUtils.formatDate(System.currentTimeMillis()))
        binding.etDate.setOnClickListener { showDatePicker() }
        binding.etStartTime.setOnClickListener { showTimePicker { binding.etStartTime.setText(it) } }
        binding.etEndTime.setOnClickListener { showTimePicker { binding.etEndTime.setText(it) } }
        binding.btnAddPhoto.setOnClickListener { pickMedia.launch(arrayOf("image/*")) }
        binding.btnSaveTransaction.setOnClickListener { saveToRoom() }
        binding.btnCancel.setOnClickListener { finish() }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val selectedDate = Calendar.getInstance()
                selectedDate.set(year, month, day)
                binding.etDate.setText(
                    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selectedDate.time)
                )
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showTimePicker(onTimeSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        TimePickerDialog(
            this,
            { _, hour, minute ->
                onTimeSelected(String.format("%02d:%02d", hour, minute))
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun saveToRoom() {
        val title = binding.etTransactionName.text.toString().trim()
        val amountText = binding.etAmount.text.toString().trim()
        val dateText = binding.etDate.text.toString().trim()
        val startTime = binding.etStartTime.text.toString().trim()
        val endTime = binding.etEndTime.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()
        val selectedCategory = categoryItems.getOrNull(binding.spinnerCategory.selectedItemPosition)

        val validationError = BudgetInsights.expenseError(
            title = title,
            amountText = amountText,
            dateText = dateText,
            startTime = startTime,
            endTime = endTime,
            description = description,
            hasCategory = selectedCategory != null
        )
        if (validationError != null) {
            Toast.makeText(this, validationError, Toast.LENGTH_LONG).show()
            return
        }

        val expense = ExpenseEntity(
            userId = currentUserId,
            title = title,
            amount = amountText.toDouble(),
            expenseDate = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(dateText)?.time ?: 0L,
            startTime = startTime,
            endTime = endTime,
            description = description,
            categoryId = selectedCategory!!.id,
            categoryName = selectedCategory.name,
            photoUri = selectedImageUri?.toString()
        )

        lifecycleScope.launch {
            repository.addExpense(expense)
            Log.i("BudgetApp", "Expense saved successfully: $title")
            Toast.makeText(this@AddTransactionActivity, "Expense saved successfully.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
