package com.example.poseexercise.views.activity

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.poseexercise.R
import com.example.poseexercise.viewmodels.AuthViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class ResetPasswordActivity : AppCompatActivity() {

    private lateinit var vm: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reset_password)
        vm = ViewModelProvider(this)[AuthViewModel::class.java]

        val etEmail = findViewById<TextInputEditText>(R.id.etResetEmail)
        val etPwd = findViewById<TextInputEditText>(R.id.etResetPassword)
        val progress = findViewById<ProgressBar>(R.id.resetProgress)

        findViewById<MaterialButton>(R.id.btnResetSubmit).setOnClickListener {
            val email = etEmail.text?.toString().orEmpty()
            val pwd = etPwd.text?.toString().orEmpty()
            if (email.isBlank() || pwd.length < 8) {
                Toast.makeText(this, "Valid email and 8+ char password required", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            vm.changePassword(email, pwd)
        }

        vm.state.observe(this) { state ->
            when (state) {
                is AuthViewModel.UiState.Loading -> progress.visibility = View.VISIBLE
                is AuthViewModel.UiState.Error -> {
                    progress.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                is AuthViewModel.UiState.Success -> {
                    progress.visibility = View.GONE
                    Toast.makeText(this, "Password updated. Please log in.", Toast.LENGTH_LONG).show()
                    finish()
                }
                else -> progress.visibility = View.GONE
            }
        }
    }
}
