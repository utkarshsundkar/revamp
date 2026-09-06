package com.example.poseexercise.views.fragment

import android.annotation.SuppressLint
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.poseexercise.R
import com.example.poseexercise.data.plan.Constants
import com.example.poseexercise.data.plan.Plan
import com.example.poseexercise.util.MemoryManagement
import com.example.poseexercise.util.MyApplication
import com.example.poseexercise.viewmodels.AddPlanViewModel
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.util.Date

/**
 * CardDetailFragment: Displays full brutalist pixel art exercise card detail,
 * image slideshow animation, attributes, description, and direct "Start Workout" workflow.
 */
class CardDetailFragment : Fragment(), MemoryManagement {

    private lateinit var ivSlideshowImage: ImageView
    private lateinit var addPlanViewModel: AddPlanViewModel
    private val handler = Handler(Looper.getMainLooper())
    private var slideshowRunnable: Runnable? = null

    private var exerciseName: String = "Push up"
    private var exerciseIndex: Int = 1
    private val totalExercises: Int = 11

    private var slideshowSources: List<Any> = emptyList()
    private var currentImageIndex = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_card_detail, container, false)
    }

    @SuppressLint("SetTextI18n")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        addPlanViewModel = ViewModelProvider(this)[AddPlanViewModel::class.java]

        // Arguments
        exerciseName = arguments?.getString("exerciseName") ?: "Push up"
        exerciseIndex = arguments?.getInt("exerciseIndex") ?: 1

        val btnAlbum = view.findViewById<MaterialButton>(R.id.btnAlbum)
        val tvCardIndex = view.findViewById<TextView>(R.id.tvCardIndex)
        val tvExerciseTitle = view.findViewById<TextView>(R.id.tvExerciseTitle)
        val tvSubtitle = view.findViewById<TextView>(R.id.tvSubtitle)
        val tvLevelStars = view.findViewById<TextView>(R.id.tvLevelStars)
        val tvStrengthBars = view.findViewById<TextView>(R.id.tvStrengthBars)
        val tvControlBars = view.findViewById<TextView>(R.id.tvControlBars)
        val tvFocusBars = view.findViewById<TextView>(R.id.tvFocusBars)
        val pillMuscle1 = view.findViewById<TextView>(R.id.pillMuscle1)
        val pillMuscle2 = view.findViewById<TextView>(R.id.pillMuscle2)
        val tvNextUnlockTitle = view.findViewById<TextView>(R.id.tvNextUnlockTitle)
        val tvNextUnlockDesc = view.findViewById<TextView>(R.id.tvNextUnlockDesc)
        val tvAboutDesc = view.findViewById<TextView>(R.id.tvAboutDesc)
        val btnStartWorkout = view.findViewById<MaterialButton>(R.id.btnStartWorkout)
        ivSlideshowImage = view.findViewById(R.id.ivSlideshowImage)

        tvCardIndex.text = String.format("%02d / %02d", exerciseIndex, totalExercises)
        tvExerciseTitle.text = exerciseName.uppercase()

        // Populate Card Details based on exercise
        setupExerciseDetails(
            exerciseName,
            tvSubtitle,
            tvLevelStars,
            tvStrengthBars,
            tvControlBars,
            tvFocusBars,
            pillMuscle1,
            pillMuscle2,
            tvNextUnlockTitle,
            tvNextUnlockDesc,
            tvAboutDesc
        )

        // Setup Slideshow Sources
        slideshowSources = getSlideshowSources(exerciseName)
        startSlideshowAnimation()

        // Listeners
        btnAlbum.setOnClickListener {
            findNavController().navigateUp()
        }

        btnStartWorkout.setOnClickListener {
            startWorkoutSequence()
        }
    }

    private fun getSlideshowSources(name: String): List<Any> {
        val cardsBase = "https://pub-fbc982770c234812a746bbbb8f76cdeb.r2.dev/cards/"
        val pilatesBase = "https://pub-fbc982770c234812a746bbbb8f76cdeb.r2.dev/pilates-cards/"
        return when (name.lowercase()) {
            "push up", "pushup" -> listOf(
                "${cardsBase}pushup.png",
                "${cardsBase}Pushup2.png"
            )
            "lunge", "lunges" -> listOf(
                "${cardsBase}Lunges1.png",
                "${cardsBase}Lunges2.png"
            )
            "squat", "squats" -> listOf(
                "${cardsBase}squat1.png",
                "${cardsBase}squat2.png"
            )
            "crunches", "crunch", "sit up", "situp" -> listOf(
                "${cardsBase}Crunches1.png",
                "${cardsBase}Crunches2.png"
            )
            "jumping jacks", "jumpingjacks" -> listOf(
                "${cardsBase}jj1.png",
                "${cardsBase}jj2.png"
            )
            "glute bridge", "glutebridge", "dead lift" -> listOf(
                "${cardsBase}GB1.png",
                "${cardsBase}GB2.png"
            )
            "mountain climbers", "mountainclimbers", "shoulder press" -> listOf(
                "${pilatesBase}mountainclimbers1.png",
                "${pilatesBase}mountainclimbers2.png"
            )
            "high knees", "highknees", "warrior yoga" -> listOf(
                "${cardsBase}HN1.png",
                "${cardsBase}HN2.png",
                "${cardsBase}HN3.png"
            )
            "froggers" -> listOf(
                "${cardsBase}Froggers1.png",
                "${cardsBase}Froggers2.png"
            )
            "cat-cow", "cat cow", "cat_cow" -> listOf(
                "${pilatesBase}Cat-Cow1.png",
                "${pilatesBase}Cat-Cow2.png"
            )
            "plank", "plank hold", "plank_pose" -> listOf(
                "${cardsBase}Plank.png"
            )
            else -> listOf("${cardsBase}pushup.png")
        }
    }

    private fun startSlideshowAnimation() {
        if (slideshowSources.isEmpty()) return

        // Load initial image
        loadImageSource(slideshowSources[0])

        if (slideshowSources.size > 1) {
            slideshowRunnable = object : Runnable {
                override fun run() {
                    currentImageIndex = (currentImageIndex + 1) % slideshowSources.size
                    loadImageSource(slideshowSources[currentImageIndex])
                    handler.postDelayed(this, 750) // 750ms GIF-like seamless loop
                }
            }
            handler.postDelayed(slideshowRunnable!!, 750)
        }
    }

    private fun loadImageSource(source: Any) {
        if (!isAdded || isRemoving) return

        Glide.with(this)
            .load(source)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .into(ivSlideshowImage)
    }

    private fun setupExerciseDetails(
        name: String,
        tvSubtitle: TextView,
        tvLevelStars: TextView,
        tvStrengthBars: TextView,
        tvControlBars: TextView,
        tvFocusBars: TextView,
        pillMuscle1: TextView,
        pillMuscle2: TextView,
        tvNextUnlockTitle: TextView,
        tvNextUnlockDesc: TextView,
        tvAboutDesc: TextView
    ) {
        val userId = com.example.poseexercise.network.AuthManager.userId ?: ""
        val prefManager = com.example.poseexercise.util.PrefManager(requireContext())
        val exerciseXp = prefManager.getExerciseXp(name, userId)
        val level = com.example.poseexercise.util.XPManager.getExerciseLevel(exerciseXp)
        val currentLevelThreshold = com.example.poseexercise.util.XPManager.getXpRequiredForExerciseLevel(level)
        val nextLevelThreshold = com.example.poseexercise.util.XPManager.getXpRequiredForExerciseLevel(level + 1)
        val xpInLevel = Math.max(0, exerciseXp - currentLevelThreshold)
        val xpForLevel = Math.max(1, nextLevelThreshold - currentLevelThreshold)
        tvLevelStars.text = "LVL $level   ($xpInLevel / $xpForLevel XP)"

        when (name.lowercase()) {
            "push up", "pushup" -> {
                tvSubtitle.text = "STRENGTH • CONTROL • FOCUS"
                tvStrengthBars.text = "■ ■ ■ ■ □"
                tvControlBars.text = "■ ■ ■ □ □"
                tvFocusBars.text = "■ ■ ■ ■ □"
                pillMuscle1.text = "CHEST"
                pillMuscle2.text = "TRICEPS"
                tvNextUnlockTitle.text = "DIAMOND PUSH-UP"
                tvNextUnlockDesc.text = "Get 50 clean reps in a single set"
                tvAboutDesc.text = "The foundation of upper body power. Lower fully with elbows tucked at a controlled 45 degree angle."
            }
            "lunge", "lunges" -> {
                tvSubtitle.text = "LEGS • BALANCE • CORE"
                tvStrengthBars.text = "■ ■ ■ □ □"
                tvControlBars.text = "■ ■ ■ ■ □"
                tvFocusBars.text = "■ ■ ■ □ □"
                pillMuscle1.text = "QUADS"
                pillMuscle2.text = "GLUTES"
                tvNextUnlockTitle.text = "JUMPING LUNGES"
                tvNextUnlockDesc.text = "Complete 30 reps with explosive power"
                tvAboutDesc.text = "Build leg strength and stability. Step forward and drop hips until both knees bend at a 90 degree angle."
            }
            "squat", "squats" -> {
                tvSubtitle.text = "POWER • LEGS • STABILITY"
                tvStrengthBars.text = "■ ■ ■ ■ □"
                tvControlBars.text = "■ ■ ■ □ □"
                tvFocusBars.text = "■ ■ ■ □ □"
                pillMuscle1.text = "QUADS"
                pillMuscle2.text = "GLUTES"
                tvNextUnlockTitle.text = "PISTOL SQUAT"
                tvNextUnlockDesc.text = "Master single leg depth for 10 reps"
                tvAboutDesc.text = "The king of lower body exercises. Drive hips back and down while keeping chest proud and knees tracking outward."
            }
            "crunches", "crunch", "sit up", "situp" -> {
                tvSubtitle.text = "CORE • ENDURANCE • FLEXIBILITY"
                tvStrengthBars.text = "■ ■ ■ □ □"
                tvControlBars.text = "■ ■ ■ ■ □"
                tvFocusBars.text = "■ ■ ■ ■ □"
                pillMuscle1.text = "ABS"
                pillMuscle2.text = "CORE"
                tvNextUnlockTitle.text = "V-UP CRUNCH"
                tvNextUnlockDesc.text = "Perform 25 unbroken core lifts"
                tvAboutDesc.text = "Strengthen the entire abdominal wall. Engage your core to lift your torso up toward your knees smoothly."
            }
            "jumping jacks", "jumpingjacks" -> {
                tvSubtitle.text = "CARDIO • AGILITY • FULL BODY"
                tvStrengthBars.text = "■ ■ □ □ □"
                tvControlBars.text = "■ ■ ■ ■ □"
                tvFocusBars.text = "■ ■ ■ ■ □"
                pillMuscle1.text = "CALVES"
                pillMuscle2.text = "CARDIO"
                tvNextUnlockTitle.text = "BURPEES"
                tvNextUnlockDesc.text = "Complete 100 explosive reps"
                tvAboutDesc.text = "Full body cardio primer. Jump feet wide while bringing hands together overhead, then return smoothly."
            }
            "glute bridge", "glutebridge", "dead lift" -> {
                tvSubtitle.text = "GLUTES • HAMSTRINGS • POSTERIOR CHAIN"
                tvStrengthBars.text = "■ ■ ■ ■ □"
                tvControlBars.text = "■ ■ ■ ■ □"
                tvFocusBars.text = "■ ■ ■ □ □"
                pillMuscle1.text = "GLUTES"
                pillMuscle2.text = "HAMSTRINGS"
                tvNextUnlockTitle.text = "SINGLE-LEG GLUTE BRIDGE"
                tvNextUnlockDesc.text = "Hold hip peak for 30s single leg"
                tvAboutDesc.text = "Target glute strength & posterior chain drive. Drive through heels to extend hips upward until thighs align with torso."
            }
            "mountain climbers", "mountainclimbers", "shoulder press" -> {
                tvSubtitle.text = "CORE • CARDIO • AGILITY"
                tvStrengthBars.text = "■ ■ ■ □ □"
                tvControlBars.text = "■ ■ ■ ■ □"
                tvFocusBars.text = "■ ■ ■ ■ □"
                pillMuscle1.text = "CORE"
                pillMuscle2.text = "CARDIO"
                tvNextUnlockTitle.text = "CROSS-BODY CLIMBERS"
                tvNextUnlockDesc.text = "Complete 50 fast dynamic knee drives"
                tvAboutDesc.text = "High-intensity core and cardio conditioning. From plank position, drive knees rapidly toward chest in an alternating rhythm."
            }
            "high knees", "highknees", "warrior yoga" -> {
                tvSubtitle.text = "CARDIO • AGILITY • QUADS"
                tvStrengthBars.text = "■ ■ ■ ■ □"
                tvControlBars.text = "■ ■ ■ ■ □"
                tvFocusBars.text = "■ ■ ■ ■ □"
                pillMuscle1.text = "QUADS"
                pillMuscle2.text = "CARDIO"
                tvNextUnlockTitle.text = "HIGH KNEE SPRINTS"
                tvNextUnlockDesc.text = "Maintain hip-height knees for 60s"
                tvAboutDesc.text = "Dynamic cardiovascular power. Drive knees rapidly up to hip height in an explosive alternating sprint motion."
            }
            "froggers" -> {
                tvSubtitle.text = "EXPLOSIVE • GLUTES • CARDIO"
                tvStrengthBars.text = "■ ■ ■ ■ □"
                tvControlBars.text = "■ ■ ■ ■ □"
                tvFocusBars.text = "■ ■ ■ ■ □"
                pillMuscle1.text = "GLUTES"
                pillMuscle2.text = "QUADS"
                tvNextUnlockTitle.text = "EXPLOSIVE FROG JUMPS"
                tvNextUnlockDesc.text = "Perform 40 unbroken wide-leg frog jump reps"
                tvAboutDesc.text = "Explosive lower-body dynamic movement. Start in a high plank position, jump feet forward outside your hands into a wide squat, then spring back."
            }
            "cat-cow", "cat cow", "cat_cow" -> {
                tvSubtitle.text = "SPINE • MOBILITY • FLEXIBILITY"
                tvStrengthBars.text = "■ ■ □ □ □"
                tvControlBars.text = "■ ■ ■ ■ ■"
                tvFocusBars.text = "■ ■ ■ ■ ■"
                pillMuscle1.text = "SPINE"
                pillMuscle2.text = "CORE"
                tvNextUnlockTitle.text = "THREAD THE NEEDLE"
                tvNextUnlockDesc.text = "Hold deep thoracic rotation for 60s"
                tvAboutDesc.text = "Essential spinal mobility sequence. Inhale to arch spine (Cow) lifting chest, then exhale to round spine (Cat) tucking chin and pelvis."
            }
            "plank", "plank hold", "plank_pose" -> {
                tvSubtitle.text = "CORE • STABILITY • POSTURE"
                tvStrengthBars.text = "■ ■ ■ □ □"
                tvControlBars.text = "■ ■ ■ ■ ■"
                tvFocusBars.text = "■ ■ ■ ■ ■"
                pillMuscle1.text = "ABS"
                pillMuscle2.text = "CORE"
                tvNextUnlockTitle.text = "EXTENDED PLANK HOLD"
                tvNextUnlockDesc.text = "Maintain perfect isometric plank alignment for 2 minutes"
                tvAboutDesc.text = "Ultimate core stability isometric hold. Keep elbows directly under shoulders, squeeze glutes, and maintain a straight line from head to heels."
            }
            else -> {
                tvSubtitle.text = "STRENGTH • CONTROL • FOCUS"
                tvStrengthBars.text = "■ ■ ■ ■ □"
                tvControlBars.text = "■ ■ ■ □ □"
                tvFocusBars.text = "■ ■ ■ □ □"
                pillMuscle1.text = "CORE"
                pillMuscle2.text = "BODY"
                tvNextUnlockTitle.text = "MASTER LEVEL"
                tvNextUnlockDesc.text = "Complete 50 reps in a single set"
                tvAboutDesc.text = "Classic bodyweight movement for total fitness and control."
            }
        }
    }

    private fun startWorkoutSequence() {
        val todayStr = DateFormat.format("EEEE", Date()) as String
        val kcal = when (exerciseName.lowercase()) {
            "push up", "pushup" -> 3.2
            "lunge", "lunges" -> 3.0
            "squat", "squats" -> 3.8
            "crunches", "crunch", "sit up", "situp" -> 5.0
            "chest press" -> 7.0
            "dead lift" -> 10.0
            "shoulder press" -> 9.0
            "warrior yoga" -> 4.0
            "tree yoga" -> 3.5
            else -> 4.0
        }

        // Insert a plan for today so WorkOutFragment picks it up immediately
        val plan = Plan(0, exerciseName, kcal, 10, "$todayStr ")
        lifecycleScope.launch {
            try {
                addPlanViewModel.insert(plan)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            val bundle = androidx.core.os.bundleOf("exerciseName" to exerciseName)
            findNavController().navigate(R.id.action_cardDetailFragment_to_workoutFragment, bundle)
        }
    }

    override fun onPause() {
        super.onPause()
        slideshowRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        slideshowRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun clearMemory() {
        slideshowRunnable?.let { handler.removeCallbacks(it) }
    }
}
