package com.example.poseexercise.views.dialog

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import com.example.poseexercise.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WorkoutReceiptDialog : DialogFragment() {

    data class ReceiptItem(val name: String, val reps: String, val kcal: String)

    private var ledAnimator: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setStyle(STYLE_NO_FRAME, android.R.style.Theme_Translucent_NoTitleBar)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        dialog?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        return inflater.inflate(R.layout.dialog_workout_receipt, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val receiptPaper = view.findViewById<View>(R.id.receipt_paper)
        view.findViewById<ReceiptZigzagEdgeView>(R.id.receipt_bottom_edge).pointUp = false
        val printerLed = view.findViewById<View>(R.id.printer_led)
        val tvPrinterStatus = view.findViewById<TextView>(R.id.tv_printer_status)
        val tvMeta = view.findViewById<TextView>(R.id.tv_receipt_meta)
        val tvTitle = view.findViewById<TextView>(R.id.tv_receipt_workout_title)
        val tvDuration = view.findViewById<TextView>(R.id.tv_receipt_duration)
        val tvTotalReps = view.findViewById<TextView>(R.id.tv_receipt_total_reps)
        val tvCalories = view.findViewById<TextView>(R.id.tv_receipt_calories)
        val itemsContainer = view.findViewById<LinearLayout>(R.id.receipt_items_container)
        val btnDone = view.findViewById<View>(R.id.btn_receipt_done)

        val dateStr = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.US)
            .format(Date())
            .uppercase(Locale.US)
        tvMeta.text = "$dateStr • #ART-042"

        tvTitle.text = arguments?.getString(ARG_TITLE) ?: "THURSDAY WORKOUT"
        tvDuration.text = arguments?.getString(ARG_DURATION) ?: "40 MIN"
        tvTotalReps.text = arguments?.getString(ARG_TOTAL_REPS) ?: "110 REPS"
        tvCalories.text = arguments?.getString(ARG_CALORIES) ?: "290 KCAL"

        val sampleItems = listOf(
            ReceiptItem("PUSH-UP", "25 REPS", "36 KCAL"),
            ReceiptItem("SQUAT", "30 REPS", "45 KCAL"),
            ReceiptItem("LUNGE", "20 REPS", "30 KCAL"),
            ReceiptItem("CRUNCHES", "20 REPS", "28 KCAL"),
            ReceiptItem("GLUTE BRIDGE", "15 REPS", "22 KCAL")
        )

        itemsContainer.removeAllViews()
        for (item in sampleItems) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 4, 0, 4)
            }
            val tvName = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f)
                text = item.name
                textSize = 11f
                typeface = Typeface.MONOSPACE
                setTextColor(Color.parseColor("#1E1E1E"))
            }
            val tvReps = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f)
                text = item.reps
                textSize = 11f
                typeface = Typeface.MONOSPACE
                setTextColor(Color.parseColor("#6E6A61"))
            }
            val tvKcal = TextView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                text = item.kcal
                textSize = 11f
                typeface = Typeface.MONOSPACE
                setTextColor(Color.parseColor("#1E1E1E"))
            }
            row.addView(tvName)
            row.addView(tvReps)
            row.addView(tvKcal)
            itemsContainer.addView(row)
        }

        btnDone.setOnClickListener {
            btnDone.isEnabled = false
            tvPrinterStatus.text = "TEARING RECEIPT..."
            printerLed.setBackgroundColor(Color.parseColor("#FF5A1F"))
            receiptPaper.pivotX = receiptPaper.width * 0.15f
            receiptPaper.pivotY = 0f
            receiptPaper.animate()
                .translationY(receiptPaper.height * 0.45f)
                .translationX(receiptPaper.width * 0.08f)
                .rotation(5f)
                .alpha(0f)
                .setDuration(340)
                .setInterpolator(android.view.animation.AccelerateInterpolator(1.4f))
                .withEndAction { dismissAllowingStateLoss() }
                .start()
        }

        // Blink LED while printing
        ledAnimator = ObjectAnimator.ofFloat(printerLed, View.ALPHA, 1f, 0.2f).apply {
            duration = 220
            repeatMode = ObjectAnimator.REVERSE
            repeatCount = ObjectAnimator.INFINITE
            start()
        }

        // Start receipt hidden above the clipped slot, then feed it out smoothly
        receiptPaper.visibility = View.INVISIBLE
        receiptPaper.post {
            val h = receiptPaper.height.toFloat()
            receiptPaper.translationY = -h
            receiptPaper.visibility = View.VISIBLE

            receiptPaper.animate()
                .translationY(0f)
                .setDuration(1800)
                .setInterpolator(DecelerateInterpolator(1.3f))
                .setListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        ledAnimator?.cancel()
                        printerLed.alpha = 1f
                        printerLed.setBackgroundColor(Color.parseColor("#2ECC71"))
                        tvPrinterStatus.text = "RECEIPT PRINTED"
                    }
                })
                .start()
        }
    }

    override fun onDestroyView() {
        ledAnimator?.cancel()
        super.onDestroyView()
    }

    companion object {
        private const val ARG_TITLE = "title"
        private const val ARG_DURATION = "duration"
        private const val ARG_TOTAL_REPS = "total_reps"
        private const val ARG_CALORIES = "calories"

        fun newInstance(
            title: String = "THURSDAY WORKOUT",
            duration: String = "40 MIN",
            totalReps: String = "110 REPS",
            calories: String = "290 KCAL"
        ): WorkoutReceiptDialog {
            return WorkoutReceiptDialog().apply {
                arguments = Bundle().apply {
                    putString(ARG_TITLE, title)
                    putString(ARG_DURATION, duration)
                    putString(ARG_TOTAL_REPS, totalReps)
                    putString(ARG_CALORIES, calories)
                }
            }
        }
    }
}
