package com.example.poseexercise.views.fragment

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.poseexercise.R
import com.example.poseexercise.network.AuthManager
import com.example.poseexercise.repository.AuthRepository
import com.example.poseexercise.util.MemoryManagement
import com.example.poseexercise.util.PrefManager
import com.example.poseexercise.util.XPManager
import com.example.poseexercise.viewmodels.ProfileViewModel
import com.example.poseexercise.views.activity.AuthActivity
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class ProfileFragment : Fragment(), MemoryManagement {

    private lateinit var prefManager: PrefManager
    private lateinit var profileViewModel: ProfileViewModel

    private var tvHeaderLevel: TextView? = null
    private var tvProfileInitials: TextView? = null
    private var tvProfileUsername: TextView? = null
    private var tvProfileProBadge: TextView? = null
    private var tvProfileEmail: TextView? = null
    private var tvProfileJoined: TextView? = null
    private var tvLevelProgressLabel: TextView? = null
    private var tvXpText: TextView? = null
    private var viewXpProgressFill: View? = null

    private var btnHelpSupport: TextView? = null
    private var btnPrivacyPolicy: TextView? = null
    private var btnTermsConditions: TextView? = null
    private var btnProfileLogout: TextView? = null
    private var btnDeleteAccount: TextView? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefManager = PrefManager(requireContext())

        initViews(view)
        setupListeners()

        // Instant local cache render (0ms delay)
        val initialName = AuthManager.userName ?: "ATHLETE"
        val initialEmail = AuthManager.userEmail ?: ""
        val initialUserId = AuthManager.userId ?: ""

        val currentMonthYear = java.text.SimpleDateFormat("MMM yyyy", Locale.US).format(java.util.Date())

        tvProfileUsername?.text = initialName.uppercase(Locale.ROOT)
        tvProfileEmail?.text = if (initialEmail.isNotEmpty()) initialEmail else "user@arthlete.ai"
        tvProfileInitials?.text = getInitials(initialName)
        tvProfileJoined?.text = "Member since $currentMonthYear"
        tvProfileProBadge?.text = "FREE"
        updateXpUi(initialUserId)

        profileViewModel = ViewModelProvider(this)[ProfileViewModel::class.java]
        profileViewModel.user.observe(viewLifecycleOwner) { u ->
            val name = u?.username ?: AuthManager.userName ?: "ATHLETE"
            val email = u?.email ?: AuthManager.userEmail ?: ""

            tvProfileUsername?.text = name.uppercase(Locale.ROOT)
            tvProfileEmail?.text = if (email.isNotEmpty()) email else "user@arthlete.ai"
            tvProfileInitials?.text = getInitials(name)

            val isPro = u?.isPremium == true || u?.isPaid == true
            tvProfileProBadge?.text = if (isPro) "PRO" else "FREE"

            // Format Member Since date from user createdAt
            val joinedDateStr = u?.createdAt
            if (!joinedDateStr.isNullOrEmpty()) {
                try {
                    val sdfIn = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                    val date = sdfIn.parse(joinedDateStr)
                    if (date != null) {
                        val sdfOut = java.text.SimpleDateFormat("MMM yyyy", Locale.US)
                        tvProfileJoined?.text = "Member since ${sdfOut.format(date)}"
                    }
                } catch (e: Exception) {
                    tvProfileJoined?.text = "Member since $currentMonthYear"
                }
            } else {
                tvProfileJoined?.text = "Member since $currentMonthYear"
            }

            val currentUserId = u?.id ?: AuthManager.userId ?: ""
            updateXpUi(currentUserId)

            // Sync latest XP from backend in background
            if (currentUserId.isNotEmpty()) {
                lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.poseexercise.repository.XpRepository().syncUserXpFromBackend(requireContext(), currentUserId)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        updateXpUi(currentUserId)
                    }
                }
            }
        }

        profileViewModel.state.observe(viewLifecycleOwner) { st ->
            if (st is ProfileViewModel.UiState.Error) {
                Toast.makeText(requireContext(), st.message, Toast.LENGTH_SHORT).show()
            }
        }

        profileViewModel.refresh()
    }

    override fun onResume() {
        super.onResume()
        val userId = AuthManager.userId ?: ""
        updateXpUi(userId)
    }

    private fun updateXpUi(userId: String) {
        var totalXp = prefManager.getUserProfileXp(userId)
        val allExerciseNames = listOf(
            "pushup", "squat", "crunches", "lunges", "plank",
            "catcow", "jumpingjacks", "highknees", "mountainclimbers",
            "froggers", "glutebridge"
        )
        var sumExercisesXp = 0
        for (ex in allExerciseNames) {
            sumExercisesXp += prefManager.getExerciseXp(ex, userId)
        }
        totalXp = Math.max(totalXp, sumExercisesXp)
        prefManager.setUserProfileXp(totalXp, userId)

        val level = XPManager.getProfileLevel(totalXp)
        val currentLevelXpThreshold = XPManager.getXpRequiredForProfileLevel(level)
        val nextLevelXpThreshold = XPManager.getXpRequiredForProfileLevel(level + 1)
        val xpInLevel = (totalXp - currentLevelXpThreshold).coerceAtLeast(0)
        val xpForLevel = (nextLevelXpThreshold - currentLevelXpThreshold).coerceAtLeast(1)

        tvHeaderLevel?.text = "LVL $level"
        tvLevelProgressLabel?.text = "LEVEL $level PROGRESS ($totalXp XP)"
        tvXpText?.text = String.format(Locale.US, "%,d / %,d XP", xpInLevel, xpForLevel)

        val fillRatio = min(xpInLevel.toFloat() / xpForLevel.toFloat(), 1.0f)
        viewXpProgressFill?.post {
            val parentWidth = (viewXpProgressFill?.parent as? View)?.width ?: 0
            if (parentWidth > 0) {
                val params = viewXpProgressFill?.layoutParams
                params?.width = (parentWidth * fillRatio).toInt()
                viewXpProgressFill?.layoutParams = params
            }
        }
    }

    private fun initViews(view: View) {
        tvHeaderLevel = view.findViewById(R.id.tvHeaderLevel)
        tvProfileInitials = view.findViewById(R.id.tvProfileInitials)
        tvProfileUsername = view.findViewById(R.id.tvProfileUsername)
        tvProfileProBadge = view.findViewById(R.id.tvProfileProBadge)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvProfileJoined = view.findViewById(R.id.tvProfileJoined)
        tvLevelProgressLabel = view.findViewById(R.id.tvLevelProgressLabel)
        tvXpText = view.findViewById(R.id.tvXpText)
        viewXpProgressFill = view.findViewById(R.id.viewXpProgressFill)

        btnHelpSupport = view.findViewById(R.id.btnHelpSupport)
        btnPrivacyPolicy = view.findViewById(R.id.btnPrivacyPolicy)
        btnTermsConditions = view.findViewById(R.id.btnTermsConditions)
        btnProfileLogout = view.findViewById(R.id.btnProfileLogout)
        btnDeleteAccount = view.findViewById(R.id.btnDeleteAccount)
    }

    private fun setupListeners() {
        btnHelpSupport?.setOnClickListener {
            openWebPage("https://arthlete-web.vercel.app/support.html")
        }

        btnPrivacyPolicy?.setOnClickListener {
            openWebPage("https://arthlete-web.vercel.app/privacypolicy.html")
        }

        btnTermsConditions?.setOnClickListener {
            openWebPage("https://arthlete-web.vercel.app/privacypolicy.html#terms")
        }

        btnProfileLogout?.setOnClickListener {
            performLogout()
        }

        btnDeleteAccount?.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to delete your account? This will permanently erase all your data.")
                .setPositiveButton("DELETE") { _, _ ->
                    performDeleteAccount()
                }
                .setNegativeButton("CANCEL", null)
                .show()
        }
    }

    private fun performLogout() {
        lifecycleScope.launch {
            AuthRepository().logout(requireContext())
            val intent = Intent(requireContext(), AuthActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finishAffinity()
        }
    }

    private fun performDeleteAccount() {
        lifecycleScope.launch {
            AuthRepository().deleteAccount(requireContext())
            val intent = Intent(requireContext(), AuthActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finishAffinity()
        }
    }

    private fun getInitials(name: String): String {
        val clean = name.trim()
        if (clean.isEmpty()) return "AR"
        val parts = clean.split(" ").filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts[0][0]}${parts[1][0]}".uppercase(Locale.ROOT)
            clean.length >= 2 -> clean.substring(0, 2).uppercase(Locale.ROOT)
            else -> clean.uppercase(Locale.ROOT)
        }
    }

    private fun openWebPage(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Unable to open browser", Toast.LENGTH_SHORT).show()
        }
    }

    override fun clearMemory() {
        // Clear memory references
    }

    override fun onDestroy() {
        clearMemory()
        super.onDestroy()
    }
}
