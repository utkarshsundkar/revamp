package com.example.poseexercise.views.activity

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.media.AudioManager
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.example.poseexercise.R
import com.example.poseexercise.databinding.ActivityMainBinding
import com.example.poseexercise.util.PrefManager

/**
 * Main Activity and entry point for the app.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private lateinit var prefManager: PrefManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        val view = binding.root
        setContentView(view)

        prefManager = PrefManager(this)
        val uId = com.example.poseexercise.network.AuthManager.userId
        if (prefManager.isFirstTimeLaunch(uId)) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
        }

        increaseNotificationVolume()

        // Initialize NavController
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        // Set Up Brutalist Tab Click Listeners
        binding.tabHome.setOnClickListener {
            if (navController.currentDestination?.id != R.id.homeFragment) {
                navController.navigate(R.id.homeFragment)
            }
        }

        binding.tabCards.setOnClickListener {
            if (navController.currentDestination?.id != R.id.planStepOneFragment) {
                navController.navigate(R.id.planStepOneFragment)
            }
        }

        binding.tabProgress.setOnClickListener {
            if (navController.currentDestination?.id != R.id.progressFragment) {
                navController.navigate(R.id.progressFragment)
            }
        }

        binding.tabProfile.setOnClickListener {
            if (navController.currentDestination?.id != R.id.profileFragment) {
                navController.navigate(R.id.profileFragment)
            }
        }

        // Listen for destination changes and update active tab highlight state
        navController.addOnDestinationChangedListener { _, destination, _ ->
            updateTabHighlightState(destination.id)
        }
    }

    /**
     * Updates the custom brutalist navbar highlight states & icons matching user design.
     */
    private fun updateTabHighlightState(destinationId: Int) {
        val selectedBgColor = Color.parseColor("#E8E2D5")
        val unselectedBgColor = Color.parseColor("#EAE4D9")
        val selectedTextColor = Color.parseColor("#111111")
        val unselectedTextColor = Color.parseColor("#555555")

        // 1. Reset all tabs to unselected
        setTabState(binding.tabHome, binding.ivTabHome, binding.tvTabHome, false, R.drawable.ic_nav_home_outline, unselectedBgColor, unselectedTextColor)
        setTabState(binding.tabCards, binding.ivTabCards, binding.tvTabCards, false, R.drawable.ic_nav_cards_outline, unselectedBgColor, unselectedTextColor)
        setTabState(binding.tabProgress, binding.ivTabProgress, binding.tvTabProgress, false, R.drawable.ic_nav_progress_outline, unselectedBgColor, unselectedTextColor)
        setTabState(binding.tabProfile, binding.ivTabProfile, binding.tvTabProfile, false, R.drawable.ic_nav_profile_outline, unselectedBgColor, unselectedTextColor)

        // 2. Highlight selected tab based on destination
        when (destinationId) {
            R.id.homeFragment -> {
                setTabState(binding.tabHome, binding.ivTabHome, binding.tvTabHome, true, R.drawable.ic_nav_home_filled, selectedBgColor, selectedTextColor)
            }
            R.id.planStepOneFragment, R.id.planStepTwoFragment, R.id.cardDetailFragment -> {
                setTabState(binding.tabCards, binding.ivTabCards, binding.tvTabCards, true, R.drawable.ic_nav_cards_filled, selectedBgColor, selectedTextColor)
            }
            R.id.progressFragment -> {
                setTabState(binding.tabProgress, binding.ivTabProgress, binding.tvTabProgress, true, R.drawable.ic_nav_progress_filled, selectedBgColor, selectedTextColor)
            }
            R.id.profileFragment -> {
                setTabState(binding.tabProfile, binding.ivTabProfile, binding.tvTabProfile, true, R.drawable.ic_nav_profile_filled, selectedBgColor, selectedTextColor)
            }
        }
    }

    private fun setTabState(
        container: LinearLayout,
        imageView: ImageView,
        textView: TextView,
        isSelected: Boolean,
        iconRes: Int,
        bgColor: Int,
        textColor: Int
    ) {
        container.setBackgroundColor(bgColor)
        imageView.setImageResource(iconRes)
        textView.setTextColor(textColor)
        if (isSelected) {
            textView.setTypeface(null, Typeface.BOLD)
        } else {
            textView.setTypeface(null, Typeface.NORMAL)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp() || super.onSupportNavigateUp()
    }

    companion object {
        var workoutResultData: String? = null
        var workoutTimer: String? = null
    }

    private fun increaseNotificationVolume() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.setStreamVolume(
            AudioManager.STREAM_NOTIFICATION,
            audioManager.getStreamMaxVolume(AudioManager.STREAM_NOTIFICATION),
            0
        )
    }
}