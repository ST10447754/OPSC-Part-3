package com.example.budgetapp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.budgetapp.data.AppDatabase
import com.example.budgetapp.data.BudgetRepository
import com.example.budgetapp.data.SessionManager
import com.example.budgetapp.databinding.ActivityRegisterBinding
import com.example.budgetapp.model.UserEntity
import com.example.budgetapp.utils.BudgetInsights
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var repository: BudgetRepository
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        repository = BudgetRepository(AppDatabase.getDatabase(this).budgetDao())
        sessionManager = SessionManager(this)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnRegister.setOnClickListener { validateAndRegister() }
        binding.tvLoginRedirect.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun validateAndRegister() {
        val displayName = binding.registerName.text.toString().trim()
        val username = binding.registerUsername.text.toString().trim()
        val password = binding.registerPassword.text.toString().trim()
        val confirmPassword = binding.registerConfirmPassword.text.toString().trim()

        if (displayName.isBlank()) {
            Toast.makeText(this, "Display name is required.", Toast.LENGTH_SHORT).show()
            return
        }

        val validationError = BudgetInsights.registrationError(username, password, confirmPassword)
        if (validationError != null) {
            Toast.makeText(this, validationError, Toast.LENGTH_LONG).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            val existingUser = repository.getUserByUsername(username)
            if (existingUser != null) {
                setLoading(false)
                Toast.makeText(
                    this@RegisterActivity,
                    "That username already exists. Choose a different one.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            val userId = repository.registerUser(
                UserEntity(
                    username = username,
                    password = password,
                    displayName = displayName
                )
            )
            repository.addDefaultCategories(userId)
            sessionManager.saveLogin(userId, username)
            Log.i("BudgetApp", "Registered new user with username=$username")
            setLoading(false)
            Toast.makeText(this@RegisterActivity, "Account created successfully.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this@RegisterActivity, MainActivity::class.java))
            finish()
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnRegister.isEnabled = !isLoading
        binding.btnRegister.text = if (isLoading) "Creating account..." else "Register"
    }
}
