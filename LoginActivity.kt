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
import com.example.budgetapp.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var repository: BudgetRepository
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        repository = BudgetRepository(AppDatabase.getDatabase(this).budgetDao())
        sessionManager = SessionManager(this)
        enableEdgeToEdge()
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnLogin.setOnClickListener { loginUser() }
        binding.tvSignUp.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
    }

    private fun loginUser() {
        val username = binding.loginUsername.text.toString().trim()
        val password = binding.loginPassword.text.toString().trim()

        if (username.isBlank() || password.isBlank()) {
            Toast.makeText(this, "Enter your username and password.", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            val user = repository.authenticateUser(username, password)
            setLoading(false)
            if (user == null) {
                Log.w("BudgetApp", "Failed login attempt for username=$username")
                Toast.makeText(
                    this@LoginActivity,
                    "Incorrect username or password.",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                sessionManager.saveLogin(user.id, user.username)
                Log.i("BudgetApp", "User logged in successfully: ${user.username}")
                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                finish()
            }
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnLogin.isEnabled = !isLoading
        binding.btnLogin.text = if (isLoading) "Signing in..." else "Login"
    }
}
