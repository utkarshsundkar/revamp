package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.FocusSessionRequest
import com.example.poseexercise.network.dto.FocusSessionResponse

class FocusRepository {
    suspend fun start(req: FocusSessionRequest): FocusSessionResponse? =
        ApiServices.focusApi.startFocus(req).data

    suspend fun end(req: FocusSessionRequest): FocusSessionResponse? =
        ApiServices.focusApi.endFocus(req).data

    suspend fun check(): FocusSessionResponse? = ApiServices.focusApi.checkFocus().data
}
