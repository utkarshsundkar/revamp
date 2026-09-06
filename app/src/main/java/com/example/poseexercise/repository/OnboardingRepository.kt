package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.OnboardingDto
import com.example.poseexercise.network.dto.UpdateOnboardingRequest

class OnboardingRepository {

    suspend fun fetch(): OnboardingDto? = ApiServices.onboardingApi.getOnboarding().data

    suspend fun update(body: UpdateOnboardingRequest): OnboardingDto? =
        ApiServices.onboardingApi.updateOnboarding(body).data

    suspend fun complete() {
        ApiServices.onboardingApi.completeOnboarding()
    }
}
