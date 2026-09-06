package com.example.poseexercise.repository

import com.example.poseexercise.network.ApiServices
import com.example.poseexercise.network.dto.CreateOrderRequest
import com.example.poseexercise.network.dto.PlanStatusResponse
import com.example.poseexercise.network.dto.VerifyPaymentRequest

class PaymentRepository {
    suspend fun getPlan() = ApiServices.paymentApi.getPlan().data
    suspend fun createOrder(planId: String, amount: Int) =
        ApiServices.paymentApi.createOrder(CreateOrderRequest(planId, amount)).data

    suspend fun verifyPayment(orderId: String, paymentId: String, signature: String) =
        ApiServices.paymentApi.verifyPayment(VerifyPaymentRequest(orderId, paymentId, signature)).data

    suspend fun userPlanStatus(): PlanStatusResponse? = ApiServices.paymentApi.userPlanStatus().data
    suspend fun startFreeTrial(): PlanStatusResponse? = ApiServices.paymentApi.startFreeTrial().data
}
