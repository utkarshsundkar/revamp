package com.example.poseexercise.views.activity

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.poseexercise.R
import com.example.poseexercise.network.AuthManager
import com.example.poseexercise.util.PrefManager

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            val next = if (AuthManager.isLoggedIn && !AuthManager.accessToken.isNullOrEmpty()) {
                val prefManager = PrefManager(this)
                val uId = AuthManager.userId
                if (prefManager.isFirstTimeLaunch(uId)) {
                    Intent(this, OnboardingActivity::class.java)
                } else {
                    Intent(this, MainActivity::class.java)
                }
            } else {
                Intent(this, AuthActivity::class.java)
            }
            startActivity(next)
            finish()
        }, 1000)
    }
}
