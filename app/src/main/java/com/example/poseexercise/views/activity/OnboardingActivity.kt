package com.example.poseexercise.views.activity

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.ViewFlipper
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.poseexercise.R
import com.example.poseexercise.network.AuthManager
import com.example.poseexercise.network.dto.UpdateOnboardingRequest
import com.example.poseexercise.repository.OnboardingRepository
import com.example.poseexercise.util.MemoryManagement
import com.example.poseexercise.util.PrefManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class OnboardingActivity : AppCompatActivity(), MemoryManagement {

    private lateinit var prefManager: PrefManager
    private lateinit var viewFlipper: ViewFlipper
    private lateinit var btnBack: TextView
    private lateinit var tvStepTitle: TextView
    private lateinit var progressSegment1: View
    private lateinit var progressSegment2: View
    private lateinit var progressSegment3: View
    private lateinit var btnContinue: TextView

    // Step 1 UI
    private lateinit var tvAgeValue: TextView
    private lateinit var tvAgeUnit: TextView
    private lateinit var btnAgeMinus: TextView
    private lateinit var btnAgePlus: TextView
    private lateinit var btnAge18: TextView
    private lateinit var btnAge25: TextView
    private lateinit var btnAge30: TextView
    private lateinit var btnAge40: TextView

    // Step 2 UI
    private lateinit var btnHeightUnitCm: TextView
    private lateinit var btnHeightUnitFt: TextView
    private lateinit var tvHeightValue: TextView
    private lateinit var tvHeightUnit: TextView
    private lateinit var btnHeightMinus: TextView
    private lateinit var btnHeightPlus: TextView

    // Step 3 UI
    private lateinit var btnWeightUnitKg: TextView
    private lateinit var btnWeightUnitLbs: TextView
    private lateinit var tvWeightValue: TextView
    private lateinit var tvWeightUnit: TextView
    private lateinit var btnWeightMinus: TextView
    private lateinit var btnWeightPlus: TextView
    private lateinit var btnWeightPreset1: TextView
    private lateinit var btnWeightPreset2: TextView
    private lateinit var btnWeightPreset3: TextView
    private lateinit var btnWeightPreset4: TextView

    // Active State
    private var currentStep = 0 // 0 = Age, 1 = Height, 2 = Weight
    private var currentAge = 21
    private var currentHeightCm = 175.0f
    private var heightUnit = "CM" // "CM" or "FT"
    private var currentWeightKg = 70.0f
    private var weightUnit = "KG" // "KG" or "LBS"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        prefManager = PrefManager(this)

        // Load existing saved values if available
        currentAge = prefManager.getAge()
        currentHeightCm = prefManager.getHeightCm()
        currentWeightKg = prefManager.getWeightKg()
        heightUnit = prefManager.getHeightUnit()
        weightUnit = prefManager.getWeightUnit()

        initViews()
        setupListeners()
        updateStepUi()
    }

    private fun initViews() {
        viewFlipper = findViewById(R.id.onboardingViewFlipper)
        btnBack = findViewById(R.id.btnBack)
        tvStepTitle = findViewById(R.id.tvStepTitle)
        progressSegment1 = findViewById(R.id.progressSegment1)
        progressSegment2 = findViewById(R.id.progressSegment2)
        progressSegment3 = findViewById(R.id.progressSegment3)
        btnContinue = findViewById(R.id.btnContinue)

        // Step 1
        tvAgeValue = findViewById(R.id.tvAgeValue)
        tvAgeUnit = findViewById(R.id.tvAgeUnit)
        btnAgeMinus = findViewById(R.id.btnAgeMinus)
        btnAgePlus = findViewById(R.id.btnAgePlus)
        btnAge18 = findViewById(R.id.btnAge18)
        btnAge25 = findViewById(R.id.btnAge25)
        btnAge30 = findViewById(R.id.btnAge30)
        btnAge40 = findViewById(R.id.btnAge40)

        // Step 2
        btnHeightUnitCm = findViewById(R.id.btnHeightUnitCm)
        btnHeightUnitFt = findViewById(R.id.btnHeightUnitFt)
        tvHeightValue = findViewById(R.id.tvHeightValue)
        tvHeightUnit = findViewById(R.id.tvHeightUnit)
        btnHeightMinus = findViewById(R.id.btnHeightMinus)
        btnHeightPlus = findViewById(R.id.btnHeightPlus)

        // Step 3
        btnWeightUnitKg = findViewById(R.id.btnWeightUnitKg)
        btnWeightUnitLbs = findViewById(R.id.btnWeightUnitLbs)
        tvWeightValue = findViewById(R.id.tvWeightValue)
        tvWeightUnit = findViewById(R.id.tvWeightUnit)
        btnWeightMinus = findViewById(R.id.btnWeightMinus)
        btnWeightPlus = findViewById(R.id.btnWeightPlus)
        btnWeightPreset1 = findViewById(R.id.btnWeightPreset1)
        btnWeightPreset2 = findViewById(R.id.btnWeightPreset2)
        btnWeightPreset3 = findViewById(R.id.btnWeightPreset3)
        btnWeightPreset4 = findViewById(R.id.btnWeightPreset4)
    }

    private fun setupListeners() {
        btnBack.setOnClickListener {
            if (currentStep > 0) {
                currentStep--
                viewFlipper.displayedChild = currentStep
                updateStepUi()
            }
        }

        btnContinue.setOnClickListener {
            if (currentStep < 2) {
                currentStep++
                viewFlipper.displayedChild = currentStep
                updateStepUi()
            } else {
                completeOnboarding()
            }
        }

        // --- Step 1 Listeners ---
        btnAgeMinus.setOnClickListener {
            if (currentAge > 12) {
                currentAge--
                renderAge()
            }
        }
        btnAgePlus.setOnClickListener {
            if (currentAge < 99) {
                currentAge++
                renderAge()
            }
        }
        btnAge18.setOnClickListener { currentAge = 18; renderAge() }
        btnAge25.setOnClickListener { currentAge = 25; renderAge() }
        btnAge30.setOnClickListener { currentAge = 30; renderAge() }
        btnAge40.setOnClickListener { currentAge = 40; renderAge() }

        // --- Step 2 Listeners ---
        btnHeightUnitCm.setOnClickListener {
            heightUnit = "CM"
            renderHeight()
        }
        btnHeightUnitFt.setOnClickListener {
            heightUnit = "FT"
            renderHeight()
        }
        btnHeightMinus.setOnClickListener {
            if (heightUnit == "CM") {
                if (currentHeightCm > 100f) currentHeightCm -= 1.0f
            } else {
                if (currentHeightCm > 100f) currentHeightCm -= 2.54f
            }
            renderHeight()
        }
        btnHeightPlus.setOnClickListener {
            if (heightUnit == "CM") {
                if (currentHeightCm < 230f) currentHeightCm += 1.0f
            } else {
                if (currentHeightCm < 230f) currentHeightCm += 2.54f
            }
            renderHeight()
        }

        // --- Step 3 Listeners ---
        btnWeightUnitKg.setOnClickListener {
            weightUnit = "KG"
            renderWeight()
        }
        btnWeightUnitLbs.setOnClickListener {
            weightUnit = "LBS"
            renderWeight()
        }
        btnWeightMinus.setOnClickListener {
            if (weightUnit == "KG") {
                if (currentWeightKg > 30f) currentWeightKg -= 1.0f
            } else {
                if (currentWeightKg > 30f) currentWeightKg -= 0.453592f
            }
            renderWeight()
        }
        btnWeightPlus.setOnClickListener {
            if (weightUnit == "KG") {
                if (currentWeightKg < 250f) currentWeightKg += 1.0f
            } else {
                if (currentWeightKg < 250f) currentWeightKg += 0.453592f
            }
            renderWeight()
        }

        btnWeightPreset1.setOnClickListener {
            if (weightUnit == "KG") currentWeightKg = 55f else currentWeightKg = 54.43f
            renderWeight()
        }
        btnWeightPreset2.setOnClickListener {
            if (weightUnit == "KG") currentWeightKg = 65f else currentWeightKg = 63.5f
            renderWeight()
        }
        btnWeightPreset3.setOnClickListener {
            if (weightUnit == "KG") currentWeightKg = 75f else currentWeightKg = 72.57f
            renderWeight()
        }
        btnWeightPreset4.setOnClickListener {
            if (weightUnit == "KG") currentWeightKg = 85f else currentWeightKg = 81.65f
            renderWeight()
        }
    }

    private fun updateStepUi() {
        val orangeColor = getColor(R.color.brutalist_orange)
        val mutedColor = Color.parseColor("#C8C3B9")

        when (currentStep) {
            0 -> {
                btnBack.visibility = View.GONE
                tvStepTitle.text = "STEP 1 OF 3"
                progressSegment1.setBackgroundColor(orangeColor)
                progressSegment2.setBackgroundColor(mutedColor)
                progressSegment3.setBackgroundColor(mutedColor)
                btnContinue.text = "CONTINUE →"
                renderAge()
            }
            1 -> {
                btnBack.visibility = View.VISIBLE
                tvStepTitle.text = "STEP 2 OF 3"
                progressSegment1.setBackgroundColor(orangeColor)
                progressSegment2.setBackgroundColor(orangeColor)
                progressSegment3.setBackgroundColor(mutedColor)
                btnContinue.text = "CONTINUE →"
                renderHeight()
            }
            2 -> {
                btnBack.visibility = View.VISIBLE
                tvStepTitle.text = "STEP 3 OF 3"
                progressSegment1.setBackgroundColor(orangeColor)
                progressSegment2.setBackgroundColor(orangeColor)
                progressSegment3.setBackgroundColor(orangeColor)
                btnContinue.text = "COMPLETE SETUP ✓"
                renderWeight()
            }
        }
    }

    private fun renderAge() {
        tvAgeValue.text = currentAge.toString()
    }

    private fun renderHeight() {
        if (heightUnit == "CM") {
            btnHeightUnitCm.setBackgroundResource(R.drawable.brutalist_black_button)
            btnHeightUnitCm.setTextColor(Color.WHITE)
            btnHeightUnitFt.setBackgroundResource(android.R.color.transparent)
            btnHeightUnitFt.setTextColor(getColor(R.color.brutalist_black))

            tvHeightValue.text = currentHeightCm.roundToInt().toString()
            tvHeightUnit.text = "CM"
        } else {
            btnHeightUnitFt.setBackgroundResource(R.drawable.brutalist_black_button)
            btnHeightUnitFt.setTextColor(Color.WHITE)
            btnHeightUnitCm.setBackgroundResource(android.R.color.transparent)
            btnHeightUnitCm.setTextColor(getColor(R.color.brutalist_black))

            val totalInches = (currentHeightCm / 2.54f).roundToInt()
            val feet = totalInches / 12
            val inches = totalInches % 12
            tvHeightValue.text = "$feet' $inches\""
            tvHeightUnit.text = "FT/IN"
        }
    }

    private fun renderWeight() {
        if (weightUnit == "KG") {
            btnWeightUnitKg.setBackgroundResource(R.drawable.brutalist_black_button)
            btnWeightUnitKg.setTextColor(Color.WHITE)
            btnWeightUnitLbs.setBackgroundResource(android.R.color.transparent)
            btnWeightUnitLbs.setTextColor(getColor(R.color.brutalist_black))

            tvWeightValue.text = currentWeightKg.roundToInt().toString()
            tvWeightUnit.text = "KG"

            btnWeightPreset1.text = "55 KG"
            btnWeightPreset2.text = "65 KG"
            btnWeightPreset3.text = "75 KG"
            btnWeightPreset4.text = "85 KG"
        } else {
            btnWeightUnitLbs.setBackgroundResource(R.drawable.brutalist_black_button)
            btnWeightUnitLbs.setTextColor(Color.WHITE)
            btnWeightUnitKg.setBackgroundResource(android.R.color.transparent)
            btnWeightUnitKg.setTextColor(getColor(R.color.brutalist_black))

            val weightLbs = (currentWeightKg * 2.20462f).roundToInt()
            tvWeightValue.text = weightLbs.toString()
            tvWeightUnit.text = "LBS"

            btnWeightPreset1.text = "120 LBS"
            btnWeightPreset2.text = "140 LBS"
            btnWeightPreset3.text = "160 LBS"
            btnWeightPreset4.text = "180 LBS"
        }
    }

    private fun completeOnboarding() {
        // Save values locally
        prefManager.setAge(currentAge)
        prefManager.setHeightCm(currentHeightCm)
        prefManager.setWeightKg(currentWeightKg)
        prefManager.setHeightUnit(heightUnit)
        prefManager.setWeightUnit(weightUnit)
        prefManager.setFirstTimeLaunch(false)

        // Save to backend asynchronously if user is logged in
        if (AuthManager.isLoggedIn) {
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val repo = OnboardingRepository()
                    val req = UpdateOnboardingRequest(
                        age = currentAge,
                        height = currentHeightCm.toDouble(),
                        weight = currentWeightKg.toDouble()
                    )
                    repo.update(req)
                    repo.complete()
                } catch (_: Exception) {
                    /* ignore network failures offline */
                }
            }
        }

        // Navigate to MainActivity
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    override fun clearMemory() {
        // Clear references if needed
    }

    override fun onDestroy() {
        clearMemory()
        super.onDestroy()
    }
}