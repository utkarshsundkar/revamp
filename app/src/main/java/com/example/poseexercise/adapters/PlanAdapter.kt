package com.example.poseexercise.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.poseexercise.R
import com.example.poseexercise.data.plan.Plan
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.GLUTE_BRIDGE_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.HIGH_KNEES_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.JUMPING_JACKS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.LUNGES_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.MOUNTAIN_CLIMBERS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.PUSHUPS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.SITUP_UP_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.SHOULDER_PRESS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.SQUATS_CLASS
import com.example.poseexercise.posedetector.classification.PoseClassifierProcessor.TREE_YOGA_CLASS
import com.example.poseexercise.util.MyUtils.Companion.databaseNameToClassification
import java.util.Collections

import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.poseexercise.data.plan.Constants

class PlanAdapter internal constructor(context: Context) :
    RecyclerView.Adapter<PlanAdapter.ViewHolder>() {
    private val inflater: LayoutInflater = LayoutInflater.from(context)
    private var planList: MutableList<Plan> = Collections.emptyList()
    private lateinit var listener: ItemListener


    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val workoutImage: ImageView = itemView.findViewById(R.id.imageView)
        val workoutName: TextView = itemView.findViewById(R.id.exercise_title)
        val repeat: TextView = itemView.findViewById(R.id.exercise_rep)
        val deleteButton: Button = itemView.findViewById(R.id.delete_button)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // Inflate the item view from the layout
        val itemView = inflater.inflate(R.layout.plan_list_item, parent, false)
        return ViewHolder(itemView)
    }

    override fun getItemCount(): Int {
        // Return the number of items in the plan list
        return planList.size
    }

    @SuppressLint("SetTextI18n", "NotifyDataSetChanged")
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        // Bind data to the item views
        val currentPlan = planList[position]
        val matchingExercise = Constants.getExerciseList().find {
            it.name.equals(currentPlan.exercise, ignoreCase = true)
        }
        val imageSource: Any = matchingExercise?.imageUrl
            ?: exerciseImages[databaseNameToClassification(currentPlan.exercise)]
            ?: R.drawable.card_r2_pushup1

        Glide.with(holder.itemView.context)
            .load(imageSource)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .into(holder.workoutImage)

        holder.workoutName.text = currentPlan.exercise
        holder.repeat.text = "${currentPlan.repeatCount} ${currentPlan.exercise} a day"
        holder.deleteButton.setOnClickListener {
            // Handle delete button click and notify the listener
            listener.onItemClicked(currentPlan.id, position)
            notifyDataSetChanged()
        }
    }

    // Interface for item click events
    interface ItemListener {
        fun onItemClicked(planId: Int, position: Int)
    }

    // Set the listener for item click events
    fun setListener(listener: ItemListener) {
        this.listener = listener
    }

    @SuppressLint("NotifyDataSetChanged")
    fun setPlans(plans: MutableList<Plan>) {
        // Set the plan list and notify data set changed
        this.planList = plans
        notifyDataSetChanged()
    }

    private val exerciseImages = mapOf(
        SQUATS_CLASS to R.drawable.card_r2_squat2,
        LUNGES_CLASS to R.drawable.card_r2_lunges2,
        SITUP_UP_CLASS to R.drawable.card_r2_crunches1,
        PUSHUPS_CLASS to R.drawable.card_r2_pushup1,
        JUMPING_JACKS_CLASS to R.drawable.card_r2_pushup1,
        GLUTE_BRIDGE_CLASS to R.drawable.card_r2_pushup1,
        MOUNTAIN_CLIMBERS_CLASS to R.drawable.card_r2_pushup1,
        HIGH_KNEES_CLASS to R.drawable.card_r2_pushup1,
        SHOULDER_PRESS_CLASS to R.drawable.card_shoulder_press,
        TREE_YOGA_CLASS to R.drawable.card_tree_yoga
    )

}