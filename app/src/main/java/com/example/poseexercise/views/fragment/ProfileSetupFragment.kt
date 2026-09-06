package com.example.poseexercise.views.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.RadioGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.example.poseexercise.R
import com.example.poseexercise.network.dto.UpdateOnboardingRequest
import com.example.poseexercise.viewmodels.OnboardingFormViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class ProfileSetupFragment : Fragment() {

    private lateinit var vm: OnboardingFormViewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.fragment_profile_setup, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        vm = ViewModelProvider(this)[OnboardingFormViewModel::class.java]

        val etAge = view.findViewById<TextInputEditText>(R.id.etAge)
        val etHeight = view.findViewById<TextInputEditText>(R.id.etHeight)
        val etWeight = view.findViewById<TextInputEditText>(R.id.etWeight)
        val rgGender = view.findViewById<RadioGroup>(R.id.rgGender)
        val rgLevel = view.findViewById<RadioGroup>(R.id.rgLevel)
        val btn = view.findViewById<MaterialButton>(R.id.btnSaveProfile)

        vm.existing.observe(viewLifecycleOwner) { existing ->
            if (existing != null) {
                etAge.setText(existing.age?.toString() ?: "")
                etHeight.setText(existing.height?.toString() ?: "")
                etWeight.setText(existing.weight?.toString() ?: "")
            }
        }

        btn.setOnClickListener {
            val body = UpdateOnboardingRequest(
                age = etAge.text?.toString()?.toIntOrNull(),
                height = etHeight.text?.toString()?.toDoubleOrNull(),
                weight = etWeight.text?.toString()?.toDoubleOrNull(),
                gender = if (rgGender.checkedRadioButtonId == R.id.rbFemale) "Female" else "Male",
                primaryGoal = null,
                currentFitnessLevel = when (rgLevel.checkedRadioButtonId) {
                    R.id.rbBeginner -> "beginner"
                    R.id.rbIntermediate -> "intermediate"
                    R.id.rbAdvanced -> "advanced"
                    else -> "beginner"
                }
            )
            vm.save(body)
        }

        vm.state.observe(viewLifecycleOwner) { st ->
            when (st) {
                is OnboardingFormViewModel.UiState.Loading ->
                    view.findViewById<ProgressBar>(R.id.setupProgress)?.visibility = View.VISIBLE
                is OnboardingFormViewModel.UiState.Error -> {
                    view.findViewById<ProgressBar>(R.id.setupProgress)?.visibility = View.GONE
                    Toast.makeText(requireContext(), st.message, Toast.LENGTH_LONG).show()
                }
                is OnboardingFormViewModel.UiState.Success -> {
                    view.findViewById<ProgressBar>(R.id.setupProgress)?.visibility = View.GONE
                    vm.complete()
                }
                else -> {}
            }
        }

        vm.load()
    }
}
