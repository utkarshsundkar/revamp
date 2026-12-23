package com.example.poseexercise.views.fragment

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.poseexercise.R
import com.example.poseexercise.adapters.PlanAdapter
import com.example.poseexercise.adapters.RecentActivityAdapter
import com.example.poseexercise.data.database.AppRepository
import com.example.poseexercise.data.plan.Plan
import com.example.poseexercise.data.results.RecentActivityItem
import com.example.poseexercise.data.results.WorkoutResult
import com.example.poseexercise.util.MemoryManagement
import com.example.poseexercise.util.MyApplication
import com.example.poseexercise.util.MyUtils
import com.example.poseexercise.viewmodels.AddPlanViewModel
import com.example.poseexercise.viewmodels.HomeViewModel
import com.example.poseexercise.viewmodels.ResultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.min

class HomeFragment : Fragment(), PlanAdapter.ItemListener, MemoryManagement {
    @Suppress("PropertyName")
    val TAG = "RepDetect Home Fragment"
    private lateinit var homeViewModel: HomeViewModel
    private lateinit var resultViewModel: ResultViewModel
    private lateinit var recentActivityRecyclerView: RecyclerView
    private lateinit var recentActivityAdapter: RecentActivityAdapter
    private var planList: List<Plan>? = emptyList()
    private var notCompletePlanList: MutableList<Plan>? = Collections.emptyList()
    
    // IST TimeZone Configuration for Day/Date
    private val istTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")
    private val todayIST: String
        get() {
            val sdf = SimpleDateFormat("EEEE", Locale.US)
            sdf.timeZone = istTimeZone
            return sdf.format(Date())
        }

    private lateinit var progressText: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var noPlanTV: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var progressPercentage: TextView
    private var workoutResults: List<WorkoutResult>? = null
    private lateinit var appRepository: AppRepository
    private lateinit var addPlanViewModel: AddPlanViewModel
    private lateinit var adapter: PlanAdapter

    // Brutalist UI Bindings
    private lateinit var tvTrainingTitle: TextView
    private lateinit var tvTrainingSubtitle: TextView
    private lateinit var tvStatExercisesVal: TextView
    private lateinit var btnStartWorkout: View
    private lateinit var btnPlayTraining: ImageButton
    private lateinit var btnTestWorkouts: View
    private lateinit var btnTargetChest: View
    private lateinit var btnTargetLegs: View
    private lateinit var btnTargetCore: View
    private lateinit var btnTargetCardio: View

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize Brutalist UI elements
        tvTrainingTitle = view.findViewById(R.id.tv_training_title)
        tvTrainingSubtitle = view.findViewById(R.id.tv_training_subtitle)
        tvStatExercisesVal = view.findViewById(R.id.tv_stat_exercises_val)
        btnStartWorkout = view.findViewById(R.id.btn_start_workout)
        btnPlayTraining = view.findViewById(R.id.btn_play_training)
        btnTargetChest = view.findViewById(R.id.btn_target_chest)
        btnTargetLegs = view.findViewById(R.id.btn_target_legs)
        btnTargetCore = view.findViewById(R.id.btn_target_core)
        btnTargetCardio = view.findViewById(R.id.btn_target_cardio)

        // Configure Day Title according to IST TimeZone
        val currentDayIST = todayIST
        tvTrainingTitle.text = "$currentDayIST Training"

        // Set Click Listeners for Start Workout Buttons
        val navigateToWorkout: (String?) -> Unit = { exName ->
            try {
                val bundle = if (!exName.isNullOrEmpty()) androidx.core.os.bundleOf("exerciseName" to exName) else null
                findNavController().navigate(R.id.action_homeFragment_to_workoutFragment, bundle)
            } catch (e: Exception) {
                Log.e(TAG, "Navigation error: ${e.message}")
            }
        }

        btnStartWorkout.setOnClickListener { navigateToWorkout(null) }
        btnPlayTraining.setOnClickListener { navigateToWorkout(null) }
        view.findViewById<View>(R.id.btn_test_receipt).setOnClickListener {
            com.example.poseexercise.views.dialog.WorkoutReceiptDialog
                .newInstance()
                .show(parentFragmentManager, "workout_receipt")
        }

        // Target Buttons Click Listeners
        btnTargetChest.setOnClickListener { navigateToWorkout("Push up") }
        btnTargetLegs.setOnClickListener { navigateToWorkout("Squat") }
        btnTargetCore.setOnClickListener { navigateToWorkout("Crunches") }
        btnTargetCardio.setOnClickListener { navigateToWorkout("Jumping Jacks") }

        // Initialize RecyclerView and underlying data bindings
        progressText = view.findViewById(R.id.exercise_left)
        recyclerView = view.findViewById(R.id.today_plans)
        recentActivityRecyclerView = view.findViewById(R.id.recentActivityRecyclerView)
        recentActivityAdapter = RecentActivityAdapter(emptyList())
        recentActivityRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        recentActivityRecyclerView.adapter = recentActivityAdapter
        noPlanTV = view.findViewById(R.id.no_plan)
        progressBar = view.findViewById(R.id.progress_bar)
        progressPercentage = view.findViewById(R.id.progress_text)
        appRepository = AppRepository(requireActivity().application)

        // Initialize ViewModel
        resultViewModel = ResultViewModel(MyApplication.getInstance())
        addPlanViewModel = AddPlanViewModel(MyApplication.getInstance())

        lifecycleScope.launch {
            val workoutResults = resultViewModel.getRecentWorkout()
            loadDataAndSetupChart()

            val imageResources = arrayOf(R.drawable.blue, R.drawable.green, R.drawable.orange)
            val recentActivityItems = workoutResults?.mapIndexed { index, it ->
                val isDuration = com.example.poseexercise.util.XPManager.isDurationExercise(it.exerciseName)
                val displayMetric = if (isDuration) {
                    val totalSec = (it.workoutTimeInMin * 60).toInt()
                    if (totalSec > 0) "${totalSec} sec" else "30 sec"
                } else {
                    "${it.repeatedCount} reps"
                }
                RecentActivityItem(
                    imageResId = imageResources[index % imageResources.size],
                    exerciseType = MyUtils.exerciseNameToDisplay(it.exerciseName),
                    reps = displayMetric
                )
            }
            recentActivityAdapter.updateData(recentActivityItems ?: emptyList())
            if (recentActivityItems.isNullOrEmpty()) {
                recentActivityRecyclerView.isVisible = false
                val noActivityMessage = view.findViewById<TextView>(R.id.no_activity_message)
                noActivityMessage.text = getString(R.string.no_activities_yet)
                noActivityMessage.isVisible = true
            } else {
                recentActivityRecyclerView.isVisible = true
            }
        }

        homeViewModel = ViewModelProvider(this)[HomeViewModel::class.java]

        lifecycleScope.launch(Dispatchers.IO) {
            val result1 = withContext(Dispatchers.IO) { homeViewModel.getPlanByDay(currentDayIST) }
            val result2 = withContext(Dispatchers.IO) { homeViewModel.getNotCompletePlans(currentDayIST) }
            withContext(Dispatchers.Main) {
                updateResultFromDatabase(result1, result2)
            }
        }
    }

    private fun updateResultFromDatabase(plan: List<Plan>?, notCompleted: MutableList<Plan>?) {
        planList = plan
        notCompletePlanList = notCompleted
        adapter = PlanAdapter(requireContext())
        planList?.let {
            if (it.isNotEmpty()) {
                it.map { plan ->
                    if (plan.timeCompleted?.let { it1 -> getDayFromTimestamp(it1) } != todayIST) {
                        lifecycleScope.launch {
                            addPlanViewModel.updateComplete(false, null, plan.id)
                        }
                    }
                }
            } else {
                Log.d(TAG, "plan list is empty")
            }
        }

        val count = notCompletePlanList?.size ?: 0
        progressText.text = resources.getString(R.string.exercise_left, count)
        
        // Update Brutalist stat exercises count dynamically
        if (count > 0) {
            tvStatExercisesVal.text = "$count"
            tvTrainingSubtitle.text = "$count Moves • Custom Plan"
        } else {
            tvStatExercisesVal.text = "17"
            tvTrainingSubtitle.text = "17 Moves • Beginner"
        }

        recyclerView.adapter = adapter
        adapter.setListener(this)
        notCompletePlanList?.let { adapter.setPlans(it) }
        updateEmptyPlan(notCompletePlanList)
    }

    private fun loadDataAndSetupChart() {
        lifecycleScope.launch(Dispatchers.IO) {
            workoutResults = resultViewModel.getAllResult()
            val todayWorkoutResults = workoutResults?.filter {
                isToday(it.timestamp)
            }
            withContext(Dispatchers.Main) {
                appRepository.allPlans.observe(viewLifecycleOwner) { exercisePlans ->
                    val todayExercisePlans =
                        exercisePlans?.filter { it.selectedDays.contains(todayIST) }
                    val totalPlannedRepetitions = todayExercisePlans?.sumOf { it.repeatCount } ?: 0
                    val totalCompletedRepetitions =
                        todayWorkoutResults?.sumOf { it.repeatedCount } ?: 0
                    val progressPercentage = if (totalPlannedRepetitions != 0) {
                        ((totalCompletedRepetitions.toDouble() / totalPlannedRepetitions) * 100).toInt()
                    } else {
                        0
                    }
                    updateProgressViews(progressPercentage)
                }
            }
        }
    }

    private fun updateProgressViews(progress: Int) {
        if (progress > 0) {
            val cappedProgress = min(progress, 100)
            progressBar.progress = cappedProgress
            progressPercentage.text = String.format("%d%%", cappedProgress)
        } else {
            progressBar.visibility = View.GONE
            progressText.visibility = View.GONE
        }
    }

    private fun isToday(s: Long, locale: Locale = Locale.getDefault()): Boolean {
        return try {
            val sdf = SimpleDateFormat("MM/dd/yyyy", locale)
            sdf.timeZone = istTimeZone
            val netDate = Date(s)
            val currentDate = sdf.format(Date())
            sdf.format(netDate) == currentDate
        } catch (e: Exception) {
            false
        }
    }

    private fun getDayFromTimestamp(time: Long, locale: Locale = Locale.getDefault()): String? {
        return try {
            val sdf = SimpleDateFormat("EEEE", locale)
            sdf.timeZone = istTimeZone
            val netDate = Date(time)
            sdf.format(netDate)
        } catch (e: Exception) {
            e.toString()
        }
    }

    override fun onItemClicked(planId: Int, position: Int) {
        val builder: AlertDialog.Builder = AlertDialog.Builder(context)
        builder
            .setMessage("Are you sure you want to delete the plan?")
            .setTitle("Delete plan")
            .setPositiveButton("Delete") { dialog, _ ->
                lifecycleScope.launch {
                    addPlanViewModel.deletePlan(planId)
                }
                notCompletePlanList?.removeAt(position)
                adapter.notifyItemRemoved(position)
                updateEmptyPlan(notCompletePlanList)
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
        val dialog: AlertDialog = builder.create()
        dialog.show()
    }

    private fun updateEmptyPlan(plans: MutableList<Plan>?) {
        if (plans.isNullOrEmpty()) {
            noPlanTV.text = getString(R.string.there_is_no_plan_set_at_the_moment)
            recyclerView.visibility = View.GONE
        } else {
            recyclerView.visibility = View.VISIBLE
        }
    }

    override fun clearMemory() {
        planList = null
        notCompletePlanList = null
        workoutResults = null
    }

    override fun onDestroy() {
        clearMemory()
        super.onDestroy()
    }
}
