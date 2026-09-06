package com.example.poseexercise.network.dto

import com.google.gson.annotations.SerializedName

// ----- Auth -----

data class AuthRequest(
    val username: String? = null,
    val email: String,
    val password: String
)

data class MojoAuthRequest(
    val email: String,
    val name: String? = null,
    val mojoToken: String? = null,
    val userType: String? = null,
    val friendUsername: String? = null
)

data class GoogleAuthRequest(
    val idToken: String,
    val name: String? = null,
    val email: String? = null,
    val userType: String? = null,
    val friendUsername: String? = null
)

data class CheckEmailRequest(val email: String)

data class CheckEmailResponse(val exists: Boolean)

data class ChangePasswordRequest(val email: String, val newPassword: String)

data class AuthData(
    val user: UserDto?,
    val accessToken: String?,
    val refreshToken: String?,
    val mojoToken: String? = null
)

// ----- User -----

data class UserDto(
    @SerializedName("_id") val id: String? = null,
    val username: String? = null,
    val email: String? = null,
    val credits: Int? = null,
    val isPremium: Boolean? = null,
    val isPaid: Boolean? = null,
    val trialActivated: Boolean? = null,
    val trialEndDate: String? = null,
    val premiumType: String? = null,
    val onboardingCompleted: Boolean? = null,
    val userType: String? = null,
    val friendOf: String? = null,
    val createdAt: String? = null
)

data class CurrentUserData(val user: UserDto?)

data class UpdateAccountRequest(val email: String)

data class ActivateTrialResponse(
    val isPremium: Boolean? = null,
    val trialEndDate: String? = null,
    val premiumType: String? = null,
    val daysRemaining: Int? = null
)

data class LeaderboardEntry(
    val rank: Int,
    val userId: String,
    val username: String,
    val email: String,
    val credits: Int
)

data class LeaderboardData(val leaderboard: List<LeaderboardEntry> = emptyList())

data class PartnerRequestBody(val username: String)

data class PartnerRequestDto(
    @SerializedName("_id") val id: String? = null,
    val status: String? = null,
    val fromUser: Any? = null,
    val toUser: Any? = null
)

data class PartnerRequestsResponse(
    val requests: List<PartnerRequestDto> = emptyList()
)

data class PartnerStatusResponse(
    val partner: Any? = null,
    val partnerRequest: Any? = null
)

// ----- Onboarding -----

data class OnboardingDto(
    @SerializedName("_id") val id: String? = null,
    val userId: String? = null,
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val gender: String? = null,
    val primaryGoal: String? = null,
    val workoutFrequency: String? = null,
    val currentFitnessLevel: String? = null,
    val dailyActivityLevel: String? = null,
    val securityQuestions: String? = null,
    val securityQuestionsAnswer: String? = null
)

data class UpdateOnboardingRequest(
    val age: Int? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val gender: String? = null,
    val primaryGoal: String? = null,
    val workoutFrequency: String? = null,
    val currentFitnessLevel: String? = null,
    val dailyActivityLevel: String? = null,
    val securityQuestions: String? = null,
    val securityQuestionsAnswer: String? = null
)

// ----- Exercise -----

data class ExerciseRequest(
    val userId: String,
    val exerciseName: String,
    val repetitions: Int,
    val confidence: Float,
    val isComplete: Boolean
)

data class FocusExerciseRequest(
    val userId: String,
    val focusSessionId: String,
    val exerciseName: String,
    val repetitions: Int
)

data class WorkoutCompletionRequest(
    val userId: String,
    val totalReps: Int,
    val totalCalories: Double,
    val workoutTime: Double
)

data class ExerciseProgressUpdateRequest(
    val exerciseId: String,
    val repetitions: Int,
    val isComplete: Boolean
)

// ----- Diet / DIY / Lifestyle -----

data class DietRequest(
    val userId: String,
    val date: String,
    val meals: List<Map<String, Any>> = emptyList()
)

data class DietResponse(
    @SerializedName("_id") val id: String? = null,
    val userId: String? = null,
    val date: String? = null,
    val meals: List<Map<String, Any>> = emptyList()
)

data class DiyRequest(
    val userId: String,
    val title: String,
    val description: String? = null,
    val category: String? = null
)

data class DiyResponse(
    @SerializedName("_id") val id: String? = null,
    val userId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val category: String? = null,
    val items: List<DiyResponse> = emptyList()
)

data class LifestyleRequest(
    val userId: String,
    val sleepHours: Double? = null,
    val waterIntake: Double? = null,
    val mood: String? = null,
    val steps: Int? = null,
    val notes: String? = null
)

data class LifestyleResponse(
    @SerializedName("_id") val id: String? = null,
    val userId: String? = null,
    val sleepHours: Double? = null,
    val waterIntake: Double? = null,
    val mood: String? = null,
    val steps: Int? = null,
    val notes: String? = null,
    val items: List<LifestyleResponse> = emptyList()
)

// ----- Credits -----

data class CreditGiveRequest(
    val userId: String,
    val amount: Int,
    val reason: String? = null
)

data class CreditResponse(
    @SerializedName("_id") val id: String? = null,
    val userId: String? = null,
    val credits: Int? = null
)

// ----- Focus Mode -----

data class FocusSessionRequest(
    val userId: String,
    val sessionId: String? = null,
    val duration: Int? = null,
    val startedAt: String? = null,
    val endedAt: String? = null
)

data class FocusSessionResponse(
    @SerializedName("_id") val id: String? = null,
    val userId: String? = null,
    val duration: Int? = null,
    val active: Boolean? = null
)

// ----- Payments -----

data class CreateOrderRequest(
    val planId: String,
    val amount: Int
)

data class CreateOrderResponse(
    val orderId: String? = null,
    val amount: Int? = null,
    val currency: String? = null,
    val key: String? = null
)

data class VerifyPaymentRequest(
    val orderId: String,
    val paymentId: String,
    val signature: String
)

data class VerifyPaymentResponse(
    val success: Boolean? = null,
    val isPremium: Boolean? = null,
    val endDate: String? = null
)

data class PlanStatusResponse(
    val isPremium: Boolean? = null,
    val isPaid: Boolean? = null,
    val premiumType: String? = null,
    val endDate: String? = null
)

// ----- Challenges -----

data class ChallengeDto(
    @SerializedName("_id") val id: String? = null,
    val status: String? = null,
    val fromUser: Any? = null,
    val toUser: Any? = null,
    val metric: String? = null,
    val target: Int? = null
)

data class ChallengeCreateRequest(
    val opponentId: String,
    val metric: String,
    val target: Int
)

data class ChallengeSubmitRequest(
    val score: Int,
    val won: Boolean
)

// ----- XP -----

data class ExerciseXpItemDto(
    val exerciseName: String,
    val totalReps: Int = 0,
    val totalXP: Int = 0,
    val level: Int = 1
)

data class UpdateExerciseXpRequest(
    val userId: String,
    val exerciseName: String,
    val repsPerformed: Int = 0,
    val xpEarned: Int? = null
)

data class XpAwardRequest(
    val userId: String,
    val amount: Int,
    val reason: String? = null
)

data class XpProfileResponse(
    val totalXp: Int? = null,
    val totalXP: Int? = null,
    val level: Int? = null,
    val rank: String? = null,
    val tier: String? = null,
    val userId: String? = null,
    val exerciseXP: List<ExerciseXpItemDto>? = emptyList(),
    val exerciseXPMap: Map<String, ExerciseXpItemDto>? = null
)

data class XpLeaderboardEntry(
    val rank: Int,
    val userId: String,
    val username: String,
    val totalXp: Int,
    val level: Int,
    val tier: String
)

data class XpLeaderboardResponse(val leaderboard: List<XpLeaderboardEntry> = emptyList())
