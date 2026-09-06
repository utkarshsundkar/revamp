package com.example.poseexercise.views.fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.NavHostFragment.Companion.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.poseexercise.R
import com.example.poseexercise.adapters.ExerciseAdapter
import com.example.poseexercise.data.plan.Constants
import com.example.poseexercise.util.MemoryManagement
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

/**
 * Displays a 2-column collection grid of exercise cards.
 */
class PlanStepOneFragment : Fragment(), MemoryManagement {
    private val exerciseList = Constants.getExerciseList()
    private var searchQuery: CharSequence? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_plan_step_one, container, false)
        val activity = activity as Context

        val recyclerView: RecyclerView = view.findViewById(R.id.recycler_view)
        val levelGroup: ChipGroup = view.findViewById(R.id.chip_group)
        val tvCollectionCount: TextView? = view.findViewById(R.id.tv_collection_count)

        // Set 2-Column Grid Layout Manager for Collection Screen
        recyclerView.layoutManager = GridLayoutManager(context, 2)
        
        val adapter = ExerciseAdapter(activity, findNavController(this))
        recyclerView.adapter = adapter
        adapter.setExercises(exerciseList)

        // Update top-right progress counter (e.g. 7/7)
        tvCollectionCount?.text = "${exerciseList.size}/${exerciseList.size}"

        levelGroup.isSingleSelection = true
        levelGroup.setOnCheckedStateChangeListener { chipGroup, _ ->
            val checkedChipId = chipGroup.checkedChipId
            val chip = chipGroup.findViewById<Chip>(checkedChipId)
            if (chip != null) {
                searchQuery = chip.text
                adapter.filter.filter(searchQuery)
            } else {
                adapter.setExercises(exerciseList)
            }
        }
        return view
    }

    override fun clearMemory() {
        searchQuery = null
    }

    override fun onDestroy() {
        clearMemory()
        super.onDestroy()
    }
}