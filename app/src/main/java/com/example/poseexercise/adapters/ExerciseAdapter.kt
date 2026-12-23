package com.example.poseexercise.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import android.widget.ImageView
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.navigation.NavController
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.poseexercise.R
import com.example.poseexercise.data.plan.Exercise
import com.example.poseexercise.network.AuthManager
import com.example.poseexercise.util.PrefManager
import com.example.poseexercise.util.XPManager
import com.google.android.material.card.MaterialCardView

/**
 * ExerciseAdapter: RecyclerView Adapter displaying character cards with Cloudflare R2 image caching.
 */
class ExerciseAdapter internal constructor(
    context: Context,
    private val navController: NavController
) : RecyclerView.Adapter<ExerciseAdapter.MyViewHolder>(), Filterable {

    private var exerciseList: List<Exercise> = emptyList()
    var exerciseFilterList = mutableListOf<Exercise>()

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        init {
            exerciseFilterList = exerciseList as MutableList<Exercise>
        }

        val cardView: MaterialCardView = itemView.findViewById(R.id.card)
        val name: TextView = itemView.findViewById(R.id.exercise_name)
        val image: ImageView = itemView.findViewById(R.id.exercise_image)
        val levelTxt: TextView? = itemView.findViewById(R.id.exercise_level_txt)
        val categoryTxt: TextView? = itemView.findViewById(R.id.exercise_category)
        val calorieBurned: TextView? = itemView.findViewById(R.id.exercise_calories)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ExerciseAdapter.MyViewHolder {
        val itemView =
            LayoutInflater.from(parent.context).inflate(R.layout.card_exercise_type, parent, false)
        return MyViewHolder(itemView)
    }

    override fun getItemCount(): Int {
        return exerciseFilterList.size
    }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val currentExercise = exerciseFilterList[position]

        // Uppercase Name
        holder.name.text = currentExercise.name.uppercase()

        // Dynamic LVL Display
        val userId = AuthManager.userId ?: ""
        val prefManager = com.example.poseexercise.util.PrefManager(holder.itemView.context)
        val exerciseXp = prefManager.getExerciseXp(currentExercise.name, userId)
        val exerciseLevel = com.example.poseexercise.util.XPManager.getExerciseLevel(exerciseXp)
        holder.levelTxt?.text = "LVL $exerciseLevel"

        // Category/Type
        val categoryStr = when (currentExercise.name.lowercase()) {
            "crunches", "crunch", "sit up", "situp" -> "CORE"
            "jumping jacks", "high knees" -> "CARDIO"
            "warrior yoga", "tree yoga" -> "YOGA"
            else -> "STRENGTH"
        }
        holder.categoryTxt?.text = categoryStr

        val imageSource: Any = currentExercise.imageUrl
            ?: currentExercise.image
            ?: R.drawable.card_r2_pushup1

        Glide.with(holder.itemView.context)
            .load(imageSource)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .into(holder.image)

        holder.calorieBurned?.text = "${currentExercise.calorie} kCal"

        holder.cardView.setOnClickListener {
            val bundle = bundleOf(
                "exerciseName" to currentExercise.name,
                "caloriesPerRep" to currentExercise.calorie,
                "exerciseId" to currentExercise.id,
                "exerciseIndex" to (position + 1)
            )
            navController.navigate(R.id.action_planStepOneFragment_to_cardDetailFragment, bundle)
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    fun setExercises(exercises: List<Exercise>) {
        this.exerciseList = exercises
        exerciseFilterList = exercises as MutableList<Exercise>
        notifyDataSetChanged()
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val charSearch = constraint.toString()
                exerciseFilterList = if (charSearch.isEmpty()) {
                    exerciseList as MutableList<Exercise>
                } else {
                    val resultList = mutableListOf<Exercise>()
                    for (row in exerciseList) {
                        if (row.level.lowercase().contains(charSearch.lowercase())) {
                            resultList.add(row)
                        }
                    }
                    resultList
                }
                val filterResults = FilterResults()
                filterResults.values = exerciseFilterList
                return filterResults
            }

            @SuppressLint("NotifyDataSetChanged")
            @Suppress("UNCHECKED_CAST")
            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                exerciseFilterList = results?.values as MutableList<Exercise>
                notifyDataSetChanged()
            }
        }
    }
}
