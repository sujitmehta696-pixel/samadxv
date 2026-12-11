package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class WinGoHistoryResponse(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "msg") val msg: String? = null,
    @Json(name = "data") val data: WinGoHistoryData? = null
)

@JsonClass(generateAdapter = true)
data class WinGoHistoryData(
    @Json(name = "list") val list: List<WinGoDrawItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WinGoDrawItem(
    @Json(name = "issueNumber") val issueNumber: String = "",
    @Json(name = "number") val number: String = "0",
    @Json(name = "colour") val colour: String? = null
)

interface WinGoApiService {
    @Headers("Cache-Control: no-store", "Pragma: no-cache")
    @GET("WinGo/WinGo_1M/GetHistoryIssuePage.json")
    suspend fun getHistory(
        @Query("ts") timestamp: Long = System.currentTimeMillis()
    ): WinGoHistoryResponse

    companion object {
        private const val BASE_URL = "https://draw.ar-lottery01.com/"

        fun create(): WinGoApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(WinGoApiService::class.java)
        }
    }
}
