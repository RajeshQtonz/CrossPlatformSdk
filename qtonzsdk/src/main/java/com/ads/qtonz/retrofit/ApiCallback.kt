package com.ads.qtonz.retrofit

import com.google.gson.Gson
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/** On Android both methods run on the main thread. */
interface ApiCallback<T> {
    fun onSuccess(data: T)
    fun onError(error: ApiError)
}

data class ApiError(
    /** HTTP code, or 0 when no valid response was received */
    val code: Int,
    val message: String,
    /** Only for 429, when the server sends Retry-After */
    val retryAfterSec: Long? = null,
    /** true = no internet / timeout: safe to send again */
    val isNetworkError: Boolean = false
)

object HouseAdsClient {

    private const val BASE_URL = "https://api-houseads.qtonzapps.in/"
    const val MAX_EVENTS_PER_BATCH = 100

    private val gson = Gson()

    @Volatile
    private var api: HouseAdsApi? = null

    /** Call once in Application.onCreate() */
    fun init(packageName: String, appKey: String) {
        val okHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("X-Package-Name", packageName)
                        .header("X-App-Key", appKey)
                        .build()
                )
            }
            .build()

        api = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(HouseAdsApi::class.java)
    }

    private fun api(): HouseAdsApi =
        checkNotNull(api) { "Call HouseAdsClient.init() first" }

    /** 1. All house ads. Call on app start and again after ttlSec. */
    fun getAdPack(country: String? = null, callback: ApiCallback<AdPackResponse>): Call<AdPackResponse> =
        api().getAdPack(country).send(callback)

    /** 2. Impressions, 1 to 100 per call. */
    fun sendImpressions(events: List<SdkEvent>, callback: ApiCallback<EventsResult>): Call<EventsResult> {
        require(events.size in 1..MAX_EVENTS_PER_BATCH) {
            "Send 1 to $MAX_EVENTS_PER_BATCH events per call (use events.chunked($MAX_EVENTS_PER_BATCH))"
        }
        return api().sendImpression(EventsRequest(events)).send(callback)
    }

    /** 3. Ad click. Returns the Play Store links. */
    fun sendClick(token: String, deviceId: String? = null, callback: ApiCallback<ClickResult>): Call<ClickResult> =
        api().sendClick(ClickRequest(token, deviceId)).send(callback)

    /** 4. First launch install report. Pass the raw Play Install Referrer string. */
    fun sendInstall(
        installReferrer: String?,
        clickId: String? = null,
        deviceId: String? = null,
        callback: ApiCallback<InstallResult>
    ): Call<InstallResult> =
        api().sendInstall(InstallRequest(installReferrer, clickId, deviceId)).send(callback)

    // ---------- Common Retrofit callback for all APIs ----------

    private fun <T> Call<T>.send(callback: ApiCallback<T>): Call<T> {
        enqueue(object : Callback<T> {
            override fun onResponse(call: Call<T>, response: Response<T>) {
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    callback.onSuccess(body)
                } else {
                    callback.onError(parseError(response))
                }
            }

            override fun onFailure(call: Call<T>, t: Throwable) {
                if (call.isCanceled) return
                callback.onError(
                    ApiError(
                        code = 0,
                        message = t.message ?: "Request failed",
                        isNetworkError = t is IOException
                    )
                )
            }
        })
        return this
    }

    private fun parseError(response: Response<*>): ApiError {
        val message = try {
            val element = gson.fromJson(response.errorBody()?.string(), ErrorBody::class.java)?.message
            when {
                element == null || element.isJsonNull -> null
                element.isJsonArray -> element.asJsonArray.joinToString("\n") { it.asString }
                else -> element.asString
            }
        } catch (e: Exception) {
            null // not JSON, for example an HTML page from a proxy
        }
        return ApiError(
            code = response.code(),
            message = message ?: "HTTP ${response.code()}",
            retryAfterSec = response.headers()["Retry-After"]?.toLongOrNull()
        )
    }
}