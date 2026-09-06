package com.example.poseexercise.network

import com.example.poseexercise.network.dto.CreateOrderRequest
import com.example.poseexercise.network.dto.CreateOrderResponse
import com.example.poseexercise.network.dto.PlanStatusResponse
import com.example.poseexercise.network.dto.VerifyPaymentRequest
import com.example.poseexercise.network.dto.VerifyPaymentResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface PaymentApi {
    @GET("payment/getplan")
    suspend fun getPlan(): ApiResponse<Any>

    @POST("payment/createorder")
    suspend fun createOrder(@Body body: CreateOrderRequest): ApiResponse<CreateOrderResponse>

    @POST("payment/verifyPayment")
    suspend fun verifyPayment(@Body body: VerifyPaymentRequest): ApiResponse<VerifyPaymentResponse>

    @GET("payment/user-plan-status")
    suspend fun userPlanStatus(): ApiResponse<PlanStatusResponse>

    @POST("payment/start-free-trial")
    suspend fun startFreeTrial(): ApiResponse<PlanStatusResponse>
}
