package com.example.poseexercise.network

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitProvider {

    val gson: Gson = GsonBuilder().setLenient().create()

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        OkHttpClient.Builder()
            .connectTimeout(ApiConfig.DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(ApiConfig.DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(ApiConfig.DEFAULT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor())
            .addInterceptor(ErrorMappingInterceptor(gson))
            .addInterceptor(logging)
            .build()
    }

    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    inline fun <reified T> create(): T = retrofit.create(T::class.java)
}

object ApiServices {
    val authApi: AuthApi by lazy { RetrofitProvider.create<AuthApi>() }
    val userApi: UserApi by lazy { RetrofitProvider.create<UserApi>() }
    val onboardingApi: OnboardingApi by lazy { RetrofitProvider.create<OnboardingApi>() }
    val exerciseApi: ExerciseApi by lazy { RetrofitProvider.create<ExerciseApi>() }
    val dietApi: DietApi by lazy { RetrofitProvider.create<DietApi>() }
    val diyApi: DiyApi by lazy { RetrofitProvider.create<DiyApi>() }
    val lifestyleApi: LifestyleApi by lazy { RetrofitProvider.create<LifestyleApi>() }
    val creditApi: CreditApi by lazy { RetrofitProvider.create<CreditApi>() }
    val focusApi: FocusApi by lazy { RetrofitProvider.create<FocusApi>() }
    val paymentApi: PaymentApi by lazy { RetrofitProvider.create<PaymentApi>() }
    val challengeApi: ChallengeApi by lazy { RetrofitProvider.create<ChallengeApi>() }
    val xpApi: XpApi by lazy { RetrofitProvider.create<XpApi>() }
}
