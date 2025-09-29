package com.example.amanu.network

import com.example.amanu.data.model.UserRegistrationRequest
import com.example.amanu.data.model.UserRegistrationResponse
import com.example.amanu.data.model.AlertCreateRequest
import com.example.amanu.data.model.AlertCreateResponse
import com.example.amanu.data.model.AlertSendResponse
import com.example.amanu.data.model.PredictResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Multipart
import retrofit2.http.Part

import okhttp3.MultipartBody
import okhttp3.RequestBody


interface AmanuApi {
    @POST("users")
    suspend fun createUser(@Body body: UserRegistrationRequest): Response<UserRegistrationResponse>
    @POST("alerts")
    suspend fun createAlert(@Body body: AlertCreateRequest) : Response<AlertCreateResponse>
    @POST("alerts/{id}/send")
    suspend fun sendAlertById(@Path("id") id: String): Response<AlertSendResponse>

    @Multipart
    @POST("predict")
    suspend fun predict(
        @Part audio: MultipartBody.Part,
        @Part("alert_id") alertId: RequestBody,
        @Part("window_ix") windowIx: RequestBody,
        @Part("start_ms") startMs: RequestBody,
        @Part("dur_ms") durMs: RequestBody,
        @Part("final") finalFlag: RequestBody
    ): Response<PredictResponse>

}

