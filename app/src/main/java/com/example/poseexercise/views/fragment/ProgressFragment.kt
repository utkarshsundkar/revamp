package com.example.poseexercise.views.fragment

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.poseexercise.R
import com.example.poseexercise.data.results.WorkoutResult
import com.example.poseexercise.util.MyApplication
import com.example.poseexercise.viewmodels.ResultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt

class ProgressFragment : Fragment() {

    private lateinit var resultViewModel: ResultViewModel

    private lateinit var tvMonthSelector: TextView
    private lateinit var tvValCalories: TextView
    private lateinit var tvValActiveTime: TextView
    private lateinit var tvValWorkouts: TextView
    private lateinit var tvValStreak: TextView
    private lateinit var tvConsistencyDays: TextView
    private lateinit var gridCalendarDays: GridLayout
    private lateinit var containerPersonalRecords: LinearLayout

    // Weekly Bar Chart Views
    private lateinit var tvVolMonTime: TextView
    private lateinit var barVolMonFill: View
    private lateinit var tvVolTueTime: TextView
    private lateinit var barVolTueFill: View
    private lateinit var tvVolWedTime: TextView
    private lateinit var barVolWedFill: View
    private lateinit var tvVolThuTime: TextView
    private lateinit var barVolThuFill: View
    private lateinit var tvVolFriTime: TextView
    private lateinit var barVolFriFill: View
    private lateinit var tvVolSatTime: TextView
    private lateinit var barVolSatFill: View
    private lateinit var tvVolSunTime: TextView
    private lateinit var barVolSunFill: View

    private val istTimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_progress, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        resultViewModel = ResultViewModel(MyApplication.getInstance())

        initViews(view)
        setCurrentMonthHeader()
        loadRealProgressData()
    }

    private fun initViews(view: View) {
        tvMonthSelector = view.findViewById(R.id.btn_month_selector)
        tvValCalories = view.findViewById(R.id.tv_val_calories)
        tvValActiveTime = view.findViewById(R.id.tv_val_active_time)
        tvValWorkouts = view.findViewById(R.id.tv_val_workouts)
        tvValStreak = view.findViewById(R.id.tv_val_streak)
        tvConsistencyDays = view.findViewById(R.id.tv_consistency_days)
        gridCalendarDays = view.findViewById(R.id.grid_calendar_days)
        containerPersonalRecords = view.findViewById(R.id.container_personal_records)

        tvVolMonTime = view.findViewById(R.id.tv_vol_mon_time)
        barVolMonFill = view.findViewById(R.id.bar_vol_mon_fill)
        tvVolTueTime = view.findViewById(R.id.tv_vol_tue_time)
        barVolTueFill = view.findViewById(R.id.bar_vol_tue_fill)
        tvVolWedTime = view.findViewById(R.id.tv_vol_wed_time)
        barVolWedFill = view.findViewById(R.id.bar_vol_wed_fill)
        tvVolThuTime = view.findViewById(R.id.tv_vol_thu_time)
        barVolThuFill = view.findViewById(R.id.bar_vol_thu_fill)
        tvVolFriTime = view.findViewById(R.id.tv_vol_fri_time)
        barVolFriFill = view.findViewById(R.id.bar_vol_fri_fill)
        tvVolSatTime = view.findViewById(R.id.tv_vol_sat_time)
        barVolSatFill = view.findViewById(R.id.bar_vol_sat_fill)
        tvVolSunTime = view.findViewById(R.id.tv_vol_sun_time)
        barVolSunFill = view.findViewById(R.id.bar_vol_sun_fill)
    }

    private fun setCurrentMonthHeader() {
        val monthFormat = SimpleDateFormat("MMMM", Locale.US).apply {
            timeZone = istTimeZone
        }
        tvMonthSelector.text = monthFormat.format(Date()).uppercase(Locale.US)
    }

    private fun loadRealProgressData() {
        lifecycleScope.launch(Dispatchers.IO) {
            val allResults = resultViewModel.getAllResult() ?: emptyList()

            withContext(Dispatchers.Main) {
                renderSummaryGrid(allResults)
                renderWeeklyVolumeChart(allResults)
                renderMonthlyConsistencyCalendar(allResults)
                renderPersonalRecords(allResults)
            }
        }
    }

    private fun renderSummaryGrid(results: List<WorkoutResult>) {
        val totalCalories = results.sumOf { it.calorie }
        val totalWorkouts = results.size

        // Calculate cumulative active time specifically for the current day
        val calNow = Calendar.getInstance()
        val todayYear = calNow.get(Calendar.YEAR)
        val todayDayOfYear = calNow.get(Calendar.DAY_OF_YEAR)

        val todayActiveTimeMin = results.filter {
            val c = Calendar.getInstance()
            c.timeInMillis = it.timestamp
            c.get(Calendar.YEAR) == todayYear && c.get(Calendar.DAY_OF_YEAR) == todayDayOfYear
        }.sumOf { it.workoutTimeInMin }

        // Formatted Calories
        tvValCalories.text = String.format(Locale.US, "%,d", totalCalories.roundToInt())

        // Formatted Active Time (Today's Cumulative Active Time)
        val hours = todayActiveTimeMin.toInt() / 60
        val mins = todayActiveTimeMin.toInt() % 60
        tvValActiveTime.text = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"

        // Workouts Count
        tvValWorkouts.text = totalWorkouts.toString()

        // Calculate Current Streak in consecutive days
        val activeDates = results.map {
            val cal = Calendar.getInstance()
            cal.timeInMillis = it.timestamp
            String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }.toSet()

        var streak = 0
        val cal = Calendar.getInstance()
        var dateStr = String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))

        // If today has no workout, check starting from yesterday
        if (!activeDates.contains(dateStr)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            dateStr = String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }

        while (activeDates.contains(dateStr)) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            dateStr = String.format(Locale.US, "%04d-%02d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }

        tvValStreak.text = streak.toString()
    }

    private fun renderWeeklyVolumeChart(results: List<WorkoutResult>) {
        val now = Calendar.getInstance()
        val currentWeek = now.get(Calendar.WEEK_OF_YEAR)
        val currentYear = now.get(Calendar.YEAR)

        val dailyMinutes = DoubleArray(7) { 0.0 } // 0 = Mon, 1 = Tue, ..., 6 = Sun

        for (res in results) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = res.timestamp
            if (cal.get(Calendar.WEEK_OF_YEAR) == currentWeek && cal.get(Calendar.YEAR) == currentYear) {
                val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
                val index = when (dayOfWeek) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    Calendar.SUNDAY -> 6
                    else -> 0
                }
                dailyMinutes[index] += res.workoutTimeInMin
            }
        }

        val maxMin = max(dailyMinutes.maxOrNull() ?: 1.0, 1.0)
        val maxBarPx = dpToPx(76)

        val views = listOf(
            Pair(tvVolMonTime, barVolMonFill),
            Pair(tvVolTueTime, barVolTueFill),
            Pair(tvVolWedTime, barVolWedFill),
            Pair(tvVolThuTime, barVolThuFill),
            Pair(tvVolFriTime, barVolFriFill),
            Pair(tvVolSatTime, barVolSatFill),
            Pair(tvVolSunTime, barVolSunFill)
        )

        for (i in 0..6) {
            val mins = dailyMinutes[i].roundToInt()
            val (tvTime, barFill) = views[i]
            tvTime.text = "${mins}m"
            val fillHeight = if (maxMin > 0) ((dailyMinutes[i] / maxMin) * maxBarPx).toInt() else 0
            val params = barFill.layoutParams
            params.height = max(fillHeight, if (mins > 0) dpToPx(8) else 0)
            barFill.layoutParams = params
        }
    }

    private fun renderMonthlyConsistencyCalendar(results: List<WorkoutResult>) {
        gridCalendarDays.removeAllViews()

        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)
        val todayDay = cal.get(Calendar.DAY_OF_MONTH)

        // Find active days in current month
        val activeMonthDays = mutableSetOf<Int>()
        for (res in results) {
            val c = Calendar.getInstance()
            c.timeInMillis = res.timestamp
            if (c.get(Calendar.MONTH) == currentMonth && c.get(Calendar.YEAR) == currentYear) {
                activeMonthDays.add(c.get(Calendar.DAY_OF_MONTH))
            }
        }

        tvConsistencyDays.text = "${activeMonthDays.size} DAYS ACTIVE"

        // Set to first day of current month
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 1 = Sun, 2 = Mon, ...
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        // Offset cells for first day alignment
        val offset = firstDayOfWeek - 1
        for (i in 0 until offset) {
            val space = Space(requireContext())
            val params = GridLayout.LayoutParams()
            params.width = 0
            params.height = dpToPx(34)
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            space.layoutParams = params
            gridCalendarDays.addView(space)
        }

        // Days of month
        for (day in 1..daysInMonth) {
            val tvDay = TextView(requireContext())
            val params = GridLayout.LayoutParams()
            params.width = 0
            params.height = dpToPx(34)
            params.setMargins(dpToPx(2), dpToPx(2), dpToPx(2), dpToPx(2))
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            tvDay.layoutParams = params

            tvDay.gravity = Gravity.CENTER
            tvDay.text = day.toString()
            tvDay.textSize = 11f
            tvDay.typeface = android.graphics.Typeface.MONOSPACE

            val isActive = activeMonthDays.contains(day)
            val isToday = (day == todayDay)

            when {
                isActive -> {
                    tvDay.setBackgroundResource(R.drawable.brutalist_orange_button)
                    tvDay.setTextColor(Color.WHITE)
                    tvDay.setTypeface(tvDay.typeface, android.graphics.Typeface.BOLD)
                }
                isToday -> {
                    tvDay.setBackgroundResource(R.drawable.brutalist_card_bg)
                    tvDay.setTextColor(getColor(R.color.brutalist_black))
                    tvDay.setTypeface(tvDay.typeface, android.graphics.Typeface.BOLD)
                }
                else -> {
                    tvDay.setBackgroundResource(R.drawable.brutalist_box_bg)
                    tvDay.setTextColor(getColor(R.color.brutalist_black))
                }
            }
            gridCalendarDays.addView(tvDay)
        }
    }

    private fun renderPersonalRecords(results: List<WorkoutResult>) {
        containerPersonalRecords.removeAllViews()

        if (results.isEmpty()) {
            val emptyTv = TextView(requireContext())
            emptyTv.text = "No records yet. Complete a workout to set personal records!"
            emptyTv.typeface = android.graphics.Typeface.MONOSPACE
            emptyTv.textSize = 11f
            emptyTv.setTextColor(getColor(R.color.brutalist_muted))
            emptyTv.setPadding(dpToPx(4), dpToPx(8), dpToPx(4), dpToPx(8))
            containerPersonalRecords.addView(emptyTv)
            return
        }

        // Group by exercise name and find max reps / duration
        val maxMap = mutableMapOf<String, Triple<Int, Double, Long>>() // exercise -> Triple(maxReps, workoutTimeInMin, timestamp)
        for (res in results) {
            val key = res.exerciseName.trim().lowercase(Locale.ROOT)
            val existing = maxMap[key]
            if (existing == null || res.repeatedCount > existing.first || res.workoutTimeInMin > existing.second) {
                maxMap[key] = Triple(res.repeatedCount, res.workoutTimeInMin, res.timestamp)
            }
        }

        val dateFormat = SimpleDateFormat("MMM d", Locale.US)

        for ((exNameKey, triple) in maxMap) {
            val reps = triple.first
            val durationMinutes = triple.second
            val dateStr = dateFormat.format(Date(triple.third)).uppercase(Locale.US)
            val displayName = formatExerciseDisplayName(exNameKey)

            val rowView = LayoutInflater.from(requireContext()).inflate(R.layout.item_personal_record, containerPersonalRecords, false)
            val tvName = rowView.findViewById<TextView>(R.id.tvPrName)
            val tvReps = rowView.findViewById<TextView>(R.id.tvPrReps)
            val tvDate = rowView.findViewById<TextView>(R.id.tvPrDate)

            tvName.text = displayName
            val isDuration = com.example.poseexercise.util.XPManager.isDurationExercise(exNameKey)
            tvReps.text = if (isDuration) {
                val totalSec = (durationMinutes * 60).toInt()
                if (totalSec > 0) "${totalSec} SEC" else "30 SEC"
            } else {
                "$reps REPS"
            }
            tvDate.text = dateStr

            containerPersonalRecords.addView(rowView)
        }
    }

    private fun formatExerciseDisplayName(raw: String): String {
        val clean = raw.lowercase(Locale.ROOT)
        return when {
            clean.contains("push") -> "PUSH-UP"
            clean.contains("squat") -> "SQUAT"
            clean.contains("crunch") || clean.contains("situp") -> "CRUNCHES"
            clean.contains("lunge") -> "LUNGE"
            clean.contains("jack") -> "JUMPING JACKS"
            clean.contains("bridge") -> "GLUTE BRIDGE"
            clean.contains("climber") -> "MOUNTAIN CLIMBERS"
            clean.contains("knee") -> "HIGH KNEES"
            clean.contains("frog") -> "FROGGERS"
            clean.contains("plank") -> "PLANK"
            clean.contains("cat") || clean.contains("cow") -> "CAT-COW"
            else -> raw.uppercase(Locale.ROOT)
        }
    }

    private fun dpToPx(dp: Int): Int {
        val density = resources.displayMetrics.density
        return (dp * density).toInt()
    }

    private fun getColor(colorRes: Int): Int {
        return requireContext().getColor(colorRes)
    }
}
