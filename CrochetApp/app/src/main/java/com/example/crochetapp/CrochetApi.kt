package com.example.crochetapp

import okhttp3.MultipartBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

// Representa o JSON que o seu CrochetController devolve
data class CrochetResponse(
    val description: String,
    val previewUrl: String
)

interface CrochetApi {
    @Multipart
    @POST("api/crochet/analyze")
    suspend fun analyzePattern(
        @Part image: MultipartBody.Part
    ): CrochetResponse
}

object RetrofitClient {
    // IMPORTANTE:
    // - Se usar o EMULADOR do Android: use http://10.0.2.2:8080/
    // - Se usar CELULAR FÍSICO no mesmo Wi-Fi: troque pelo IP do seu PC (ex: http://192.168.1.15:8080/)
    private const val BASE_URL = "http://192.168.0.111:8080/"

    val api: CrochetApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CrochetApi::class.java)
    }
}