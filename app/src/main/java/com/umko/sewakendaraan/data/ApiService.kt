package com.umko.sewakendaraan.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

@JvmSuppressWildcards
interface ApiService {

    // ---- Autentikasi (F01) ----
    @POST("auth/register.php")
    suspend fun register(@Body body: Map<String, Any?>): Response<ApiResponse<AuthData>>

    @POST("auth/login.php")
    suspend fun login(@Body body: Map<String, Any?>): Response<ApiResponse<AuthData>>

    // ---- Kendaraan ----
    @GET("kendaraan/list.php")
    suspend fun kendaraanList(
        @Query("jenis") jenis: String?,
        @Query("q") q: String?
    ): Response<ApiResponse<List<Kendaraan>>>

    @POST("kendaraan/create.php")
    suspend fun kendaraanCreate(@Body body: Map<String, Any?>): Response<ApiResponse<Kendaraan>>

    @POST("kendaraan/update.php")
    suspend fun kendaraanUpdate(@Body body: Map<String, Any?>): Response<ApiResponse<Kendaraan>>

    @POST("kendaraan/delete.php")
    suspend fun kendaraanDelete(@Body body: Map<String, Any?>): Response<ApiResponse<Any>>

    // ---- Pesanan ----
    @POST("pesanan/create.php")
    suspend fun pesananCreate(@Body body: Map<String, Any?>): Response<ApiResponse<Pesanan>>

    @GET("pesanan/list.php")
    suspend fun pesananList(): Response<ApiResponse<List<Pesanan>>>

    @POST("pesanan/update_status.php")
    suspend fun pesananUpdateStatus(@Body body: Map<String, Any?>): Response<ApiResponse<Pesanan>>
}
