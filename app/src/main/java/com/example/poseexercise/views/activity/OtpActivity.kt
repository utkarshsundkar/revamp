package com.example.poseexercise.views.activity

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.example.poseexercise.R
import com.example.poseexercise.viewmodels.AuthViewModel

class OtpActivity : AppCompatActivity() {

    private lateinit var vm: AuthViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp)
        vm = ViewModelProvider(this)[AuthViewModel::class.java]

        val etEmail = findViewById<EditText>(R.id.etOtpEmail)
        val etToken = findViewById<EditText>(R.id.etOtpToken)
        val progress = findViewById<ProgressBar>(R.id.otpProgress)
        val tvOtpSubtitle = findViewById<TextView>(R.id.tvOtpSubtitle)
        val tvBackToLogin = findViewById<TextView>(R.id.tvBackToLogin)

        val passedEmail = intent.getStringExtra("email").orEmpty()
        val passedUsername = intent.getStringExtra("username").orEmpty()

        if (passedEmail.isNotBlank()) {
            etEmail.setText(passedEmail)
            tvOtpSubtitle.text = "Enter the 6-digit code or token sent to $passedEmail"
        }

        findViewById<View>(R.id.btnRequestOtp).setOnClickListener {
            val email = etEmail.text?.toString().orEmpty().trim()
            if (email.isBlank()) {
                Toast.makeText(this, "Please enter your email address", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            vm.requestOtp(email)
        }

        findViewById<View>(R.id.btnVerifyOtp).setOnClickListener {
            val email = etEmail.text?.toString().orEmpty().trim()
            val token = etToken.text?.toString().orEmpty().trim()
            if (email.isBlank() || token.isBlank()) {
                Toast.makeText(this, "Email and verification code are required", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            vm.mojoAuth(email, if (passedUsername.isNotBlank()) passedUsername else null, token)
        }

        tvBackToLogin.setOnClickListener {
            finish()
        }

        vm.state.observe(this) { state ->
            when (state) {
                is AuthViewModel.UiState.Loading -> progress.visibility = View.VISIBLE
                is AuthViewModel.UiState.OtpSent -> {
                    progress.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                is AuthViewModel.UiState.Error -> {
                    progress.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                is AuthViewModel.UiState.Success -> {
                    progress.visibility = View.GONE
                    val prefManager = com.example.poseexercise.util.PrefManager(this)
                    val uId = com.example.poseexercise.network.AuthManager.userId
                    if (prefManager.isFirstTimeLaunch(uId)) {
                        startActivity(Intent(this, OnboardingActivity::class.java))
                    } else {
                        startActivity(Intent(this, MainActivity::class.java))
                    }
                    finishAffinity()
                }
                else -> progress.visibility = View.GONE
            }
        }
    }
}
