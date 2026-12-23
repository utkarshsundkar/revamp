package com.example.poseexercise.views.activity

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.poseexercise.R
import com.example.poseexercise.network.AuthManager
import com.example.poseexercise.util.PrefManager

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private var pushupFrameToggle = false
    private var pushupRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        val pushupImageView = findViewById<ImageView>(R.id.splashPushupCharacter)
        val progressContainer = findViewById<View>(R.id.splashProgressContainer)
        val progressFill = findViewById<View>(R.id.splashProgressFill)
        val statusText = findViewById<TextView>(R.id.splashStatusText)
        val percentText = findViewById<TextView>(R.id.splashPercentText)

        // 1. Character Pushup Animation Toggle Loop
        pushupRunnable = object : Runnable {
            override fun run() {
                pushupFrameToggle = !pushupFrameToggle
                if (pushupFrameToggle) {
                    pushupImageView.setImageResource(R.drawable.card_r2_pushup2)
                } else {
                    pushupImageView.setImageResource(R.drawable.card_r2_pushup1)
                }
                handler.postDelayed(this, 450)
            }
        }
        pushupRunnable?.let { handler.postDelayed(it, 450) }

        // 2. Dynamic Progress Fill & Status Text Animation (2800ms)
        progressContainer.post {
            val totalWidth = progressContainer.width - progressContainer.paddingLeft - progressContainer.paddingRight
            val animator = ValueAnimator.ofInt(0, 100)
            animator.duration = 2700
            animator.interpolator = LinearInterpolator()

            animator.addUpdateListener { anim ->
                val progress = anim.animatedValue as Int
                percentText.text = "$progress%"

                // Animate fill view width
                val fillParams = progressFill.layoutParams
                fillParams.width = (totalWidth * (progress / 100f)).toInt()
                progressFill.layoutParams = fillParams

                // Dynamic Status Text Progression
                when {
                    progress < 25 -> statusText.text = "INITIALIZING MOTION ENGINE..."
                    progress < 55 -> statusText.text = "CALIBRATING POSE SENSORS..."
                    progress < 85 -> statusText.text = "LOADING EXERCISE DECKS..."
                    else -> statusText.text = "SYSTEM READY"
                }
            }
            animator.start()
        }

        // 3. Launch Next Screen after Splash Duration
        handler.postDelayed({
            pushupRunnable?.let { handler.removeCallbacks(it) }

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
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
            finish()
        }, 2800)
    }

    override fun onDestroy() {
        super.onDestroy()
        pushupRunnable?.let { handler.removeCallbacks(it) }
    }
}
