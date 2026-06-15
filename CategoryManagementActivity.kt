package com.example.budgetapp

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.budgetapp.adapter.CategoryAdapter
import com.example.budgetapp.data.AppDatabase
import com.example.budgetapp.data.BudgetRepository
import com.example.budgetapp.data.DeleteCategoryResult
import com.example.budgetapp.data.SessionManager
import com.example.budgetapp.databinding.ActivityCategoryManagementBinding
import com.example.budgetapp.model.CategoryEntity
import kotlinx.coroutines.launch

class CategoryManagementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCategoryManagementBinding
    private lateinit var repository: BudgetRepository
    private lateinit var sessionManager: SessionManager
    private lateinit var adapter: CategoryAdapter
    private var currentUserId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCategoryManagementBinding.inflate(layoutInflater)
        repository = BudgetRepository(AppDatabase.getDatabase(this).budgetDao())
        sessionManager = SessionManager(this)
        currentUserId = sessionManager.getUserId()
        setContentView(binding.root)

        if (currentUserId == -1L) {
            finish()
            return
        }

        adapter = CategoryAdapter(emptyList()) { category -> confirmDelete(category) }
        binding.rvCategories.layoutManager = LinearLayoutManager(this)
        binding.rvCategories.adapter = adapter

        repository.observeCategories(currentUserId).observe(this) { categories ->
            adapter.updateData(categories)
            binding.tvCategoryCount.text = "Total categories: ${categories.size}"
        }

        binding.btnSaveCategory.setOnClickListener { saveCategory() }
        binding.btnBackHome.setOnClickListener { finish() }
    }

    private fun saveCategory() {
        val categoryName = binding.etCategoryName.text.toString().trim()
        if (categoryName.isBlank()) {
            Toast.makeText(this, "Enter a category name.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            if (repository.categoryExists(currentUserId, categoryName)) {
                Toast.makeText(
                    this@CategoryManagementActivity,
                    "A category with that name already exists.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            val cleanedName = categoryName.replaceFirstChar { it.titlecase() }
            val result = repository.addCategory(CategoryEntity(userId = currentUserId, name = cleanedName))
            if (result == -1L) {
                Toast.makeText(
                    this@CategoryManagementActivity,
                    "That category already exists or could not be saved.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                binding.etCategoryName.text?.clear()
                Log.i("BudgetApp", "Added category $cleanedName for userId=$currentUserId")
                Toast.makeText(this@CategoryManagementActivity, "Category added.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun confirmDelete(category: CategoryEntity) {
        AlertDialog.Builder(this)
            .setTitle("Delete ${category.name}?")
            .setMessage("Categories can be deleted when no saved expenses are linked to them.")
            .setPositiveButton("Delete") { _, _ -> deleteCategory(category) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteCategory(category: CategoryEntity) {
        lifecycleScope.launch {
            when (val result = repository.deleteCategory(category)) {
                DeleteCategoryResult.Deleted -> {
                    Log.i("BudgetApp", "Deleted category ${category.name} for userId=$currentUserId")
                    Toast.makeText(this@CategoryManagementActivity, "Category deleted.", Toast.LENGTH_SHORT).show()
                }
                is DeleteCategoryResult.InUse -> Toast.makeText(
                    this@CategoryManagementActivity,
                    "Cannot delete ${category.name}; it is used by ${result.expenseCount} expense(s).",
                    Toast.LENGTH_LONG
                ).show()
                DeleteCategoryResult.NotFound -> Toast.makeText(
                    this@CategoryManagementActivity,
                    "Category was already removed.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
