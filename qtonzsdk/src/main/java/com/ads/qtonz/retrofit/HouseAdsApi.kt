package com.ads.qtonz.retrofit

import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface HouseAdsApi {

    @GET("v1/sdk/adpack")
    fun getAdPack(@Query("country") country: String? = null): Call<AdPackResponse>

    @POST("v1/sdk/events")
    fun sendImpression(@Body body: EventsRequest): Call<EventsResult>

    @POST("v1/sdk/clicks")
    fun sendClick(@Body body: ClickRequest): Call<ClickResult>

    @POST("v1/sdk/install")
    fun sendInstall(@Body body: InstallRequest): Call<InstallResult>


}
