package com.example.poseexercise.views.fragment

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.text.format.DateFormat
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.Navigation
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.example.poseexercise.R
import com.example.poseexercise.adapters.ExerciseGifAdapter
import com.example.poseexercise.adapters.WorkoutAdapter
import com.example.poseexercise.data.plan.ExerciseLog
import com.example.poseexercise.data.plan.ExercisePlan
import com.example.poseexercise.data.plan.Plan
import com.example.poseexercise.data.results.WorkoutResult
import com.example.poseexercise.posedetector.PoseDetectorProcessor
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.JUMPING_JACKS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.GLUTE_BRIDGE_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.LUNGES_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.POSE_CLASSES
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.PUSHUPS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.MOUNTAIN_CLIMBERS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.SITUP_UP_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.SQUATS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.HIGH_KNEES_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.FROGGERS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.PLANK_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.CAT_COW_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.SHOULDER_PRESS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.TREE_YOGA_CLASS
import com.example.poseexercise.network.AuthManager
import com.example.poseexercise.util.MemoryManagement
import com.example.poseexercise.util.MyApplication
import com.example.poseexercise.util.MyUtils.Companion.convertTimeStringToMinutes
import com.example.poseexercise.util.MyUtils.Companion.databaseNameToClassification
import com.example.poseexercise.util.MyUtils.Companion.exerciseNameToDisplay
import com.example.poseexercise.util.VisionImageProcessor
import com.example.poseexercise.viewmodels.AddPlanViewModel
import com.example.poseexercise.viewmodels.CameraXViewModel
import com.example.poseexercise.viewmodels.HomeViewModel
import com.example.poseexercise.viewmodels.ResultViewModel
import com.example.poseexercise.views.activity.MainActivity
import com.example.poseexercise.views.fragment.preference.PreferenceUtils
import com.example.poseexercise.views.graphic.GraphicOverlay
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.mlkit.common.MlKitException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.Locale
import java.util.Timer
import java.util.TimerTask

/**
 * Fragment responsible for handling the workout process, camera usage, and exercise tracking.
 */
class WorkOutFragment : Fragment(), MemoryManagement {
    private var screenOn = false
    private var previewView: PreviewView? = null
    private var graphicOverlay: GraphicOverlay? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var previewUseCase: Preview? = null
    private var analysisUseCase: ImageAnalysis? = null
    private var imageProcessor: VisionImageProcessor? = null
    private var needUpdateGraphicOverlayImageSourceInfo = false
    private var selectedModel = POSE_DETECTION
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var cameraSelector: CameraSelector? = null
    private var today: String = DateFormat.format("EEEE", Date()) as String
    private var runOnce: Boolean = false
    private var isAllWorkoutFinished: Boolean = false
    private var mRecTimer: Timer? = null
    private var mRecSeconds = 0
    private var mRecMinute = 0
    private var mRecHours = 0
    private val onlyExercise: List<String> =
        listOf(
            SQUATS_CLASS,
            PUSHUPS_CLASS,
            LUNGES_CLASS,
            SITUP_UP_CLASS,
            JUMPING_JACKS_CLASS,
            GLUTE_BRIDGE_CLASS,
            MOUNTAIN_CLIMBERS_CLASS,
            HIGH_KNEES_CLASS,
            FROGGERS_CLASS,
            SHOULDER_PRESS_CLASS
        )
    private val onlyPose: List<String> = listOf(PLANK_CLASS, CAT_COW_CLASS, TREE_YOGA_CLASS)
    private var notCompletedExercise: List<Plan>? = null

    // late init properties---
    private lateinit var resultViewModel: ResultViewModel
    private lateinit var timerTextView: TextView
    private lateinit var timerRecordIcon: ImageView
    private lateinit var workoutRecyclerView: RecyclerView
    private lateinit var workoutAdapter: WorkoutAdapter
    private lateinit var homeViewModel: HomeViewModel
    private lateinit var addPlanViewModel: AddPlanViewModel
    private lateinit var startButton: Button
    private lateinit var buttonCompleteExercise: Button
    private lateinit var buttonCancelExercise: Button
    private lateinit var cameraFlipFAB: FloatingActionButton
    private lateinit var confIndicatorView: ImageView
    private lateinit var currentExerciseTextView: TextView
    private lateinit var currentRepetitionTextView: TextView
    private lateinit var confidenceTextView: TextView
    private lateinit var cameraViewModel: CameraXViewModel
    private lateinit var loadingTV: TextView
    private lateinit var loadProgress: ProgressBar
    private lateinit var completeAllExercise: TextView
    private lateinit var skipButton: Button
    private lateinit var textToSpeech: TextToSpeech
    private lateinit var yogaPoseImage: ImageView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!allRuntimePermissionsGranted()) {
            getRuntimePermissions()
        }
        initTextToSpeech()
        cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        cameraViewModel = ViewModelProvider(
            this, ViewModelProvider.AndroidViewModelFactory
                .getInstance(requireActivity().application)
        )[CameraXViewModel::class.java]
        resultViewModel = ResultViewModel(MyApplication.getInstance())
        addPlanViewModel = AddPlanViewModel(MyApplication.getInstance())
        homeViewModel = HomeViewModel(MyApplication.getInstance())
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view: View = inflater.inflate(R.layout.fragment_workout, container, false)
        // Linking all button and controls
        cameraFlipFAB = view.findViewById(R.id.facing_switch)
        startButton = view.findViewById(R.id.button_start_exercise)
        buttonCompleteExercise = view.findViewById(R.id.button_complete_exercise)
        buttonCancelExercise = view.findViewById(R.id.button_cancel_exercise)
        timerTextView = view.findViewById(R.id.timerTV)
        timerRecordIcon = view.findViewById(R.id.timerRecIcon)
        confIndicatorView = view.findViewById(R.id.confidenceIndicatorView)
        currentExerciseTextView = view.findViewById(R.id.currentExerciseText)
        currentRepetitionTextView = view.findViewById(R.id.currentRepetitionText)
        confidenceTextView = view.findViewById(R.id.confidenceIndicatorTextView)
        completeAllExercise = view.findViewById(R.id.completedAllExerciseTextView)
        confIndicatorView.visibility = View.INVISIBLE
        confidenceTextView.visibility = View.INVISIBLE
        loadingTV = view.findViewById(R.id.loadingStatus)
        loadProgress = view.findViewById(R.id.loadingProgress)
        skipButton = view.findViewById(R.id.skipButton)
        workoutRecyclerView = view.findViewById(R.id.workoutRecycleViewArea)
        workoutRecyclerView.layoutManager = LinearLayoutManager(activity)
        yogaPoseImage = view.findViewById(R.id.yogaPoseSnapShot)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Initialize views
        super.onViewCreated(view, savedInstanceState)
        val selectedExerciseName = arguments?.getString("exerciseName") ?: arguments?.getString("exercise")
        if (!selectedExerciseName.isNullOrEmpty()) {
            notCompletedExercise = listOf(Plan(0, selectedExerciseName, 3.2, 10, today))
        }

        previewView = view.findViewById(R.id.preview_view)
        val gifContainer: FrameLayout = view.findViewById(R.id.gifContainer)
        graphicOverlay = view.findViewById(R.id.graphic_overlay)
        cameraFlipFAB.visibility = View.VISIBLE
        startButton.visibility = View.VISIBLE
        gifContainer.visibility = View.GONE
        skipButton.visibility = View.GONE


        // start exercise button
        startButton.setOnClickListener {
            // showing loading AI pose detection Model information to user
            loadingTV.visibility = View.GONE
            loadProgress.visibility = View.GONE
            // Set the screenOn flag to true, preventing the screen from turning off
            screenOn = true
            // Add the FLAG_KEEP_SCREEN_ON flag to the activity's window, keeping the screen on
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            cameraFlipFAB.visibility = View.GONE
            gifContainer.visibility = View.GONE
            buttonCancelExercise.visibility = View.VISIBLE
            buttonCompleteExercise.visibility = View.VISIBLE
            startButton.visibility = View.GONE

            synthesizeSpeech("ready to start")
            startMediaTimer()
            timerTextView.visibility = View.VISIBLE
            timerRecordIcon.visibility = View.VISIBLE

            cameraViewModel.triggerClassification.value = true
        }

        // Cancel the exercise
        buttonCancelExercise.setOnClickListener {
            synthesizeSpeech("Workout Cancelled")
            stopMediaTimer()
            Navigation.findNavController(view)
                .navigate(R.id.action_workoutFragment_to_cancelFragment)
            // Set the screenOn flag to false, allowing the screen to turn off
            screenOn = false
            // Clear the FLAG_KEEP_SCREEN_ON flag to allow the screen to turn off
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            // stop triggering classification process
            cameraViewModel.triggerClassification.value = false
        }

        // 10 reps =  3.2 for push up -> 1 reps = 3.2/10
        // Complete the exercise
        val sitUp = Postures.situp
        val pushUp = Postures.pushup
        val lunge = Postures.lunge
        val squat = Postures.squat
        val jumpingJacks = Postures.jumpingjacks
        val gluteBridge = Postures.glutebridge
        val mountainClimbers = Postures.mountainclimbers
        val highKnees = Postures.highknees
        val froggers = Postures.froggers
        val plank = Postures.plank
        val catcow = Postures.catcow

        buttonCompleteExercise.setOnClickListener {
            synthesizeSpeech("Workout Complete")
            val targetClassSet = notCompletedExercise?.map { databaseNameToClassification(it.exercise) }?.filter { it.isNotBlank() }?.toSet()
            cameraViewModel.postureLiveData.value?.let {
                //val builder = StringBuilder()
                for ((key, value) in it) {
                    if (targetClassSet != null && targetClassSet.isNotEmpty() && key !in targetClassSet) {
                        continue
                    }
                    if (value.repetition != 0) {
                        lifecycleScope.launch {
                            val workoutTime =
                                convertTimeStringToMinutes(timerTextView.text.toString())
                            val userWeight = com.example.poseexercise.util.PrefManager(requireContext()).getWeightKg().toDouble()
                            val totalCalories = com.example.poseexercise.util.METUtils.calculateCalories(
                                value.postureType,
                                value.repetition,
                                workoutTime,
                                userWeight
                            )

                            val userId = com.example.poseexercise.network.AuthManager.userId ?: ""
                            val workOutResult = WorkoutResult(
                                0,
                                userId,
                                value.postureType,
                                value.repetition,
                                value.confidence,
                                System.currentTimeMillis(),
                                totalCalories,
                                workoutTime
                            )
                            resultViewModel.insert(workOutResult)

                            // Calculate & record earned XP per duration (seconds) or repetition, and sync with MongoDB
                            val durationInSeconds = (workoutTime * 60).toInt().coerceAtLeast(1)
                            val unitsCount = if (com.example.poseexercise.util.XPManager.isDurationExercise(value.postureType)) {
                                durationInSeconds
                            } else {
                                value.repetition
                            }

                            val earnedXp = com.example.poseexercise.util.XPManager.calculateEarnedXp(value.postureType, unitsCount)
                            val prefManager = com.example.poseexercise.util.PrefManager(requireContext())
                            prefManager.addExerciseXp(value.postureType, earnedXp, userId)
                            prefManager.addProfileXp(earnedXp, userId)

                            if (userId.isNotEmpty()) {
                                com.example.poseexercise.repository.XpRepository().updateExerciseXp(
                                    userId,
                                    value.postureType,
                                    unitsCount,
                                    earnedXp
                                )
                            }
                        }
                    }
                }
            }

            // update the workoutTimer in MainActivity
            val currentTimer = timerTextView.text.toString()
            MainActivity.workoutTimer = currentTimer

            stopMediaTimer()

            // Set the screenOn flag to false, allowing the screen to turn off
            screenOn = false

            // Clear the FLAG_KEEP_SCREEN_ON flag to allow the screen to turn off
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            // update the workoutResultData in MainActivity
            cameraViewModel.postureLiveData.value?.let {
                val builder = StringBuilder()
                for ((key, value) in it) {
                    if (targetClassSet != null && targetClassSet.isNotEmpty() && key !in targetClassSet) {
                        continue
                    }
                    if (value.repetition != 0 && key in onlyExercise) {
                        builder.append("${exerciseNameToDisplay(value.postureType)}: ${value.repetition}\n")
                    } else if (key in onlyPose) {
                        builder.append("${exerciseNameToDisplay(value.postureType)}: ${timerTextView.text}\n")
                    }
                }
                if (builder.toString().isNotEmpty()) MainActivity.workoutResultData =
                    builder.toString()
            }

            // stop triggering classification process
            cameraViewModel.triggerClassification.value = false

            // Navigation to complete fragment
            Navigation.findNavController(view)
                .navigate(R.id.action_workoutFragment_to_completedFragment)
        }

        cameraViewModel.processCameraProvider.observe(viewLifecycleOwner) { provider: ProcessCameraProvider? ->
            cameraProvider = provider
            notCompletedExercise?.let { bindAllCameraUseCases(it) } ?: bindAllCameraUseCases(
                emptyList()
            )
        }

        cameraViewModel.triggerClassification.observe(viewLifecycleOwner) { pressed ->
            val plan = notCompletedExercise ?: emptyList()
            bindAnalysisUseCase(pressed, plan)
        }

        cameraFlipFAB.setOnClickListener {
            toggleCameraLens()
        }
        // initialize the list of plan exercise to be filled from database
        val databaseExercisePlan = mutableListOf<ExercisePlan>()
        // Initialize Exercise Log
        val exerciseLog = ExerciseLog()

        // get the list of plans from database
        lifecycleScope.launch(Dispatchers.IO) {

            // get not completed exercise from database using coroutine
            val dbPlans = withContext(Dispatchers.IO) { homeViewModel.getNotCompletePlans(today) }

            notCompletedExercise = if (!selectedExerciseName.isNullOrEmpty()) {
                val matchingPlan = dbPlans?.find { it.exercise.equals(selectedExerciseName, ignoreCase = true) }
                    ?: Plan(0, selectedExerciseName, 3.2, 10, today)
                listOf(matchingPlan)
            } else {
                val singlePlan = dbPlans?.firstOrNull { !it.completed }
                    ?: dbPlans?.firstOrNull()
                    ?: Plan(0, "Squat", 3.2, 10, today)
                listOf(singlePlan)
            }

            notCompletedExercise?.let { planList ->
                withContext(Dispatchers.Main) {
                    if (cameraProvider != null) {
                        bindAllCameraUseCases(planList)
                    }
                }
            }

            notCompletedExercise?.forEach { item ->
                val exercisePlan =
                    ExercisePlan(
                        item.id,
                        databaseNameToClassification(item.exercise),
                        item.repeatCount
                    )
                val existingExercisePlan =
                    databaseExercisePlan.find {
                        it.planId == item.id
                    }
                if (existingExercisePlan != null) {
                    // Update repetitions if ExercisePlan with the same exerciseName already exists
                    existingExercisePlan.repetitions += item.repeatCount
                } else {
                    // Add a new ExercisePlan if not already in the databaseExercisePlan
                    databaseExercisePlan.add(exercisePlan)
                }
            }
            // Push the planned exercise name in exercise Log
            databaseExercisePlan.forEach {
                exerciseLog.addExercise(
                    it.planId,
                    it.exerciseName,
                    0,
                    0f,
                    false
                )
            }
        }

        // Declare variables to store previous values
        var previousKey: String? = null
        var previousConfidence: Float? = null

        cameraViewModel.postureLiveData.observe(viewLifecycleOwner) { mapResult ->
            val targetClassSet = notCompletedExercise?.map { databaseNameToClassification(it.exercise) }?.filter { it.isNotBlank() }?.toSet()
            for ((key, value) in mapResult) {
                if (targetClassSet != null && targetClassSet.isNotEmpty() && key !in targetClassSet) {
                    continue
                }
                // Visualize the repetition exercise data
                if (key in POSE_CLASSES.toList()) {
                    // get the data from exercise log of specific exercise
                    val data = exerciseLog.getExerciseData(key)
                    if (key in onlyExercise && data == null) {
                        // Adding exercise for the first time
                        exerciseLog.addExercise(
                            null,
                            key,
                            value.repetition,
                            value.confidence,
                            false
                        )
                    } else if (key in onlyExercise && value.repetition == data?.repetitions?.plus(1)) {
                        workoutRecyclerView.visibility = View.GONE
                        if (isAllWorkoutFinished) {
                            completeAllExercise.visibility = View.VISIBLE
                        } else {
                            completeAllExercise.visibility = View.GONE
                        }
                        confIndicatorView.visibility = View.INVISIBLE
                        confidenceTextView.visibility = View.INVISIBLE
                        yogaPoseImage.visibility = View.INVISIBLE

                        // Real-time XP Increment per Repetition
                        val currentUserId = AuthManager.userId ?: ""
                        val repXp = com.example.poseexercise.util.XPManager.calculateEarnedXp(key, 1)
                        val prefMgr = com.example.poseexercise.util.PrefManager(requireContext())
                        prefMgr.addExerciseXp(key, repXp, currentUserId)
                        prefMgr.addProfileXp(repXp, currentUserId)
                        if (currentUserId.isNotEmpty()) {
                            lifecycleScope.launch(Dispatchers.IO) {
                                com.example.poseexercise.repository.XpRepository().updateExerciseXp(
                                    currentUserId,
                                    key,
                                    1,
                                    repXp
                                )
                            }
                        }
                        // check if the exercise target is complete
                        var repetition: Int? = databaseExercisePlan.find {
                            it.exerciseName.equals(
                                key,
                                ignoreCase = true
                            )
                        }?.repetitions
                        if (repetition == null || repetition == 0) {
                            repetition = HighCount
                        }
                        if (!data.isComplete && (value.repetition >= repetition)) {
                            // Adding data only when the increment happen
                            exerciseLog.addExercise(
                                data.planId,
                                key,
                                value.repetition,
                                value.confidence,
                                true
                            )
                            // inform the user about completion only once
                            synthesizeSpeech(exerciseNameToDisplay(key) + " exercise Complete")
                            // check if all the exercise list complete if yes tell all exercise is complete
                            if (exerciseLog.areAllExercisesCompleted(databaseExercisePlan)) {
                                val handler = Handler(Looper.getMainLooper())
                                handler.postDelayed({
                                    synthesizeSpeech("Congratulation! all the planned exercise completed")
                                    isAllWorkoutFinished = true
                                    completeAllExercise.visibility = View.VISIBLE
                                }, 5000)
                            }
                            // Update complete status for existing plan
                            if (data.planId != null) {
                                lifecycleScope.launch(Dispatchers.IO) {
                                    addPlanViewModel.updateComplete(
                                        true,
                                        System.currentTimeMillis(),
                                        data.planId
                                    )
                                }
                            }
                        } else if (data.isComplete) {
                            // Adding data only when the increment happen
                            exerciseLog.addExercise(
                                data.planId,
                                key,
                                value.repetition,
                                value.confidence,
                                true
                            )
                        } else {
                            // Adding data only when the increment happen
                            exerciseLog.addExercise(
                                data.planId,
                                key,
                                value.repetition,
                                value.confidence,
                                false
                            )
                        }
                        // display Current result when the increment happen
                        displayResult(key, exerciseLog)

                        // update the display list of all exercise progress when the increment happen
                        val exerciseList = exerciseLog.getExerciseDataList()
                        workoutAdapter = WorkoutAdapter(exerciseList, databaseExercisePlan)
                        workoutRecyclerView.adapter = workoutAdapter
                    } else if (key in onlyPose && value.confidence > 0.5) {

                        if (key !== previousKey || value.confidence !== previousConfidence) {
                            // Implementation of pose confidence
                            displayConfidence(key, value.confidence)
                            workoutRecyclerView.visibility = View.GONE
                            completeAllExercise.visibility = View.GONE
                            currentExerciseTextView.visibility = View.VISIBLE
                            currentRepetitionTextView.visibility = View.GONE
                            confidenceTextView.visibility = View.VISIBLE
                            currentExerciseTextView.text = exerciseNameToDisplay(key)
                            confidenceTextView.text = getString(
                                R.string.confidence_percentage,
                                (value.confidence * 100).toInt()
                            )
                            yogaPoseImage.visibility = View.VISIBLE

                            if (key !== previousKey) {
                                yogaPoseImage.setImageResource(getDrawableResourceIdYoga(key))
                            }

                            // Update previous values
                            previousKey = key
                            previousConfidence = value.confidence
                        }
                    } else if (key == previousKey && value.confidence < 0.6) {
                        confIndicatorView.visibility = View.INVISIBLE
                        confidenceTextView.visibility = View.INVISIBLE
                        yogaPoseImage.visibility = View.INVISIBLE
                    }
                }
            }

            // Visualize list of all exercise result for the first time, to show the target exercise
            if (!runOnce) {
                val exerciseList = exerciseLog.getExerciseDataList()
                workoutAdapter = WorkoutAdapter(exerciseList, databaseExercisePlan)
                workoutRecyclerView.adapter = workoutAdapter
                runOnce = true
                loadingTV.visibility = View.GONE
                loadProgress.visibility = View.GONE
            }
        }
    }


    // Map the notCompletedExercise list to a list of pairs to show gifs
    private fun mapExerciseToDrawable(exercise: String): Int {
        return when (exercise) {
            exerciseNameToDisplay(PUSHUPS_CLASS) -> R.drawable.card_r2_pushup1
            exerciseNameToDisplay(LUNGES_CLASS) -> R.drawable.card_r2_lunges2
            exerciseNameToDisplay(SQUATS_CLASS) -> R.drawable.card_r2_squat2
            exerciseNameToDisplay(SITUP_UP_CLASS) -> R.drawable.card_r2_crunches1
            else -> R.drawable.card_r2_pushup1
        }
    }

    /**
     * List of yoga images
     */
    private val yogaPoseImages = mapOf(
        HIGH_KNEES_CLASS to R.drawable.card_r2_pushup1,
        FROGGERS_CLASS to R.drawable.card_r2_pushup1,
        PLANK_CLASS to R.drawable.card_r2_pushup1
    )

    private fun getDrawableResourceIdYoga(yogaPoseKey: String): Int {
        return yogaPoseImages[yogaPoseKey]
            ?: throw IllegalArgumentException("Invalid yoga pose key: $yogaPoseKey")
    }

    /**
     * Initialize TextToSpeech engine
     */
    private fun initTextToSpeech() {
        textToSpeech = TextToSpeech(context) {
            if (it == TextToSpeech.SUCCESS) {
                // Set language to US English and speech rate to 1.0
                textToSpeech.language = Locale.US
                textToSpeech.setSpeechRate(1.0f)
            }
        }
    }

    /**
     * Synthesize speech using TextToSpeech
     */
    private fun synthesizeSpeech(name: String) {
        lifecycleScope.launch(Dispatchers.Default) {
            textToSpeech.speak(name, TextToSpeech.QUEUE_ADD, null, null)
        }
    }

    /**
     * Display exercise result in the UI
     */
    @SuppressLint("SetTextI18n")
    private fun displayResult(key: String, exerciseLog: ExerciseLog) {
        currentExerciseTextView.visibility = View.VISIBLE
        currentRepetitionTextView.visibility = View.VISIBLE
        val data = exerciseLog.getExerciseData(key)
        currentExerciseTextView.text = exerciseNameToDisplay(key)
        currentRepetitionTextView.text = "count: " + data?.repetitions.toString()
    }

    /**
     * Display confidence level with different colors based on thresholds
     */
    private fun displayConfidence(key: String, confidence: Float) {
        confIndicatorView.visibility = View.VISIBLE
        yogaPoseImage.visibility = View.VISIBLE
        if (confidence <= 0.6f) {
            confIndicatorView.backgroundTintList =
                ContextCompat.getColorStateList(requireContext(), R.color.red)
        } else if (confidence > 0.6f && confidence <= 0.7f) {
            confIndicatorView.backgroundTintList =
                ContextCompat.getColorStateList(requireContext(), R.color.orange)
        } else if (confidence > 0.7f && confidence <= 0.8f) {
            confIndicatorView.backgroundTintList =
                ContextCompat.getColorStateList(requireContext(), R.color.yellow)
        } else if (confidence > 0.8f && confidence <= 0.9f) {
            confIndicatorView.backgroundTintList =
                ContextCompat.getColorStateList(requireContext(), R.color.lightGreen)
        } else {
            confIndicatorView.backgroundTintList =
                ContextCompat.getColorStateList(requireContext(), R.color.green)
        }
    }

    /**
     * Bind all camera use cases (preview and analysis)
     */
    private fun bindAllCameraUseCases(notCompletedPlan: List<Plan>) {
        // Bind all camera use cases (preview and analysis)
        bindPreviewUseCase()
        val pressed = cameraViewModel.triggerClassification.value ?: false
        bindAnalysisUseCase(pressed, notCompletedPlan)
    }

    /**
     * bind preview use case
     */
    @Suppress("DEPRECATION")
    private fun bindPreviewUseCase() {
        if (!PreferenceUtils.isCameraLiveViewportEnabled(requireContext())) {
            return
        }
        if (cameraProvider == null) {
            return
        }
        if (previewUseCase != null) {
            cameraProvider!!.unbind(previewUseCase)
        }
        val builder = Preview.Builder()
        val targetResolution =
            PreferenceUtils.getCameraXTargetResolution(requireContext(), lensFacing)
        if (targetResolution != null) {
            builder.setTargetResolution(targetResolution)
        }
        previewUseCase = builder.build()
        previewUseCase!!.setSurfaceProvider(previewView!!.surfaceProvider)
        camera = cameraProvider!!.bindToLifecycle(this, cameraSelector!!, previewUseCase)
    }

    /**
     * bind analysis use case
     */
    private fun bindAnalysisUseCase(runClassification: Boolean, notCompletedPlan: List<Plan>) {
        if (cameraProvider == null) {
            return
        }
        if (analysisUseCase != null) {
            cameraProvider?.unbind(analysisUseCase)
        }
        if (imageProcessor != null) {
            imageProcessor?.stop()
        }
        imageProcessor = try {
            when (selectedModel) {
                POSE_DETECTION -> {
                    // get all the setting preferences for camera x live preview
                    val poseDetectorOptions =
                        PreferenceUtils.getPoseDetectorOptionsForLivePreview(requireContext())
                    val shouldShowInFrameLikelihood =
                        PreferenceUtils.shouldShowPoseDetectionInFrameLikelihoodLivePreview(
                            requireContext()
                        )
                    val visualizeZ = PreferenceUtils.shouldPoseDetectionVisualizeZ(requireContext())
                    val rescaleZ =
                        PreferenceUtils.shouldPoseDetectionRescaleZForVisualization(requireContext())

                    // Build Pose Detector Processor based on the settings/preferences
                    PoseDetectorProcessor(
                        requireContext(),
                        poseDetectorOptions,
                        shouldShowInFrameLikelihood,
                        visualizeZ,
                        rescaleZ,
                        runClassification,
                        true,
                        cameraViewModel,
                        notCompletedPlan
                    )
                }

                else -> throw IllegalStateException("Invalid model name")
            }
        } catch (e: Exception) {
            Log.e(
                TAG,
                "Can not create image processor: $selectedModel",
                e
            )
            Toast.makeText(
                requireContext(),
                "Can not create image processor: " + e.localizedMessage,
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val builder = ImageAnalysis.Builder()
        analysisUseCase = builder.build()
        needUpdateGraphicOverlayImageSourceInfo = true
        analysisUseCase?.setAnalyzer(
            ContextCompat.getMainExecutor(requireContext())
        ) { imageProxy: ImageProxy ->
            if (needUpdateGraphicOverlayImageSourceInfo) {
                val isImageFlipped = lensFacing == CameraSelector.LENS_FACING_FRONT
                val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                if (rotationDegrees == 0 || rotationDegrees == 180) {
                    graphicOverlay!!.setImageSourceInfo(
                        imageProxy.width,
                        imageProxy.height,
                        isImageFlipped
                    )
                } else {
                    graphicOverlay!!.setImageSourceInfo(
                        imageProxy.height,
                        imageProxy.width,
                        isImageFlipped
                    )
                }
                needUpdateGraphicOverlayImageSourceInfo = false
            }

            try {
                imageProcessor!!.processImageProxy(imageProxy, graphicOverlay)
            } catch (e: MlKitException) {
                Log.e(
                    TAG,
                    "Failed to process image. Error: " + e.localizedMessage
                )
                Toast.makeText(
                    requireContext(),
                    e.localizedMessage,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        cameraProvider?.bindToLifecycle(this, cameraSelector!!, analysisUseCase)
    }

    /**
     * Check if all required runtime permissions are granted
     */
    private fun allRuntimePermissionsGranted(): Boolean {
        // Check if all required runtime permissions are granted
        for (permission in REQUIRED_RUNTIME_PERMISSIONS) {
            permission.let {
                if (!isPermissionGranted(requireContext(), it)) {
                    return false
                }
            }
        }
        return true
    }

    /**
     * Check if a specific permission is granted
     */
    private fun isPermissionGranted(context: Context, permission: String): Boolean {
        // Check if a specific permission is granted
        if (ContextCompat.checkSelfPermission(
                context,
                permission
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            Log.i(TAG, "Permission granted: $permission")
            return true
        }
        Log.i(TAG, "Permission NOT granted: $permission")
        return false
    }

    /**
     * Request runtime permissions
     */
    private fun getRuntimePermissions() {
        val permissionsToRequest = ArrayList<String>()
        for (permission in REQUIRED_RUNTIME_PERMISSIONS) {
            permission.let {
                if (!isPermissionGranted(requireContext(), it)) {
                    permissionsToRequest.add(permission)
                }
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                requireActivity(),
                permissionsToRequest.toTypedArray(),
                PERMISSION_REQUESTS
            )
        }
    }

    /**
    Toggle between front and back camera lenses
     *
     */
    private fun toggleCameraLens() {
        if (cameraProvider == null) {
            Log.d(TAG, "Camera provider is null")
            return
        }
        val newLensFacing =
            if (CameraSelector.LENS_FACING_FRONT == lensFacing) {
                CameraSelector.LENS_FACING_BACK
            } else {
                CameraSelector.LENS_FACING_FRONT
            }
        val newCameraSelector = CameraSelector.Builder().requireLensFacing(newLensFacing).build()

        try {
            if (cameraProvider!!.hasCamera(newCameraSelector)) {
                Log.d(TAG, "Set facing to $newLensFacing")
                lensFacing = newLensFacing
                cameraSelector = newCameraSelector
                notCompletedExercise?.let { bindAllCameraUseCases(it) } ?: bindAllCameraUseCases(
                    emptyList()
                )
                return
            }
        } catch (e: CameraInfoUnavailableException) {
            Log.e(TAG, "Failed to get camera info", e)
        }
    }

    /**
     * timer handling coroutine
     */
    private val mMainHandler: Handler by lazy {
        Handler(Looper.getMainLooper()) {
            when (it.what) {
                WHAT_START_TIMER -> {
                    if (mRecSeconds % 2 != 0) {
                        timerRecordIcon.visibility = View.VISIBLE
                    } else {
                        timerRecordIcon.visibility = View.INVISIBLE
                    }
                    timerTextView.text = calculateTime(mRecSeconds, mRecMinute)
                }

                WHAT_STOP_TIMER -> {
                    timerTextView.text = calculateTime(0, 0)
                    timerRecordIcon.visibility = View.GONE
                    timerTextView.visibility = View.GONE
                }
            }
            true
        }
    }


    /**
     * Start timer functionality
     */
    private fun startMediaTimer() {
        val pushTask: TimerTask = object : TimerTask() {
            override fun run() {
                mRecSeconds++
                if (mRecSeconds >= 60) {
                    mRecSeconds = 0
                    mRecMinute++
                }
                if (mRecMinute >= 60) {
                    mRecMinute = 0
                    mRecHours++
                    if (mRecHours >= 24) {
                        mRecHours = 0
                        mRecMinute = 0
                        mRecSeconds = 0
                    }
                }
                mMainHandler.sendEmptyMessage(WHAT_START_TIMER)
            }
        }
        if (mRecTimer != null) {
            stopMediaTimer()
        }
        mRecTimer = Timer()
        mRecTimer?.schedule(pushTask, 1000, 1000)
    }


    /**
     * Stop timer functionality
     */
    private fun stopMediaTimer() {
        if (mRecTimer != null) {
            mRecTimer?.cancel()
            mRecTimer = null
        }
        mRecHours = 0
        mRecMinute = 0
        mRecSeconds = 0
        mMainHandler.sendEmptyMessage(WHAT_STOP_TIMER)
    }

    /**
     * Calculate the time and return string
     */
    private fun calculateTime(seconds: Int, minute: Int, hour: Int? = null): String {
        val mBuilder = java.lang.StringBuilder()

        if (hour != null) {
            if (hour < 10) {
                mBuilder.append("0")
                mBuilder.append(hour)
            } else {
                mBuilder.append(hour)
            }
            mBuilder.append(":")
        }

        if (minute < 10) {
            mBuilder.append("0")
            mBuilder.append(minute)
        } else {
            mBuilder.append(minute)
        }

        mBuilder.append(":")
        if (seconds < 10) {
            mBuilder.append("0")
            mBuilder.append(seconds)
        } else {
            mBuilder.append(seconds)
        }
        return mBuilder.toString()
    }


    /**
     * overridden function to clean up memory, clear object reference and un-register onClickListener
     * in WorkOutFragment
     */
    override fun clearMemory() {
        if (!textToSpeech.isSpeaking) {
            textToSpeech.stop()
        }
        textToSpeech.shutdown()
        previewView = null
        graphicOverlay = null
        cameraProvider = null
        camera = null
        previewUseCase = null
        analysisUseCase = null
        imageProcessor = null
        cameraSelector = null
        mRecTimer?.let {
            it.cancel()
            mRecTimer = null
        }
        startButton.setOnClickListener(null)
        buttonCompleteExercise.setOnClickListener(null)
        buttonCancelExercise.setOnClickListener(null)
        cameraFlipFAB.setOnClickListener(null)
        skipButton.setOnClickListener(null)
        workoutRecyclerView.adapter = null
    }

    override fun onDestroy() {
        clearMemory()
        super.onDestroy()
    }

    /**
     *Constants and companion object
     */
    companion object {
        private const val TAG = "RepDetect CameraXLivePreview"
        private const val POSE_DETECTION = "Pose Detection"
        private const val PERMISSION_REQUESTS = 1

        private const val WHAT_START_TIMER = 0x00
        private const val WHAT_STOP_TIMER = 0x01
        private const val HighCount = 9999999

        private val REQUIRED_RUNTIME_PERMISSIONS =
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
    }

    /**
     * Typed constant class for exercise postures
     */
    class TypedConstant(val type: String, val value: Double)
    object Postures {
        val pushup = TypedConstant(PUSHUPS_CLASS, 3.2)
        val lunge = TypedConstant(LUNGES_CLASS, 3.0)
        val squat = TypedConstant(SQUATS_CLASS, 3.8)
        val situp = TypedConstant(SITUP_UP_CLASS, 5.0)
        val jumpingjacks = TypedConstant(JUMPING_JACKS_CLASS, 3.5)
        val glutebridge = TypedConstant(GLUTE_BRIDGE_CLASS, 4.5)
        val mountainclimbers = TypedConstant(MOUNTAIN_CLIMBERS_CLASS, 6.0)
        val highknees = TypedConstant(HIGH_KNEES_CLASS, 5.5)
        val froggers = TypedConstant(FROGGERS_CLASS, 6.5)
        val plank = TypedConstant(PLANK_CLASS, 4.0)
        val catcow = TypedConstant(CAT_COW_CLASS, 2.5)
    }
}