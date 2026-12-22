package com.umko.sewakendaraan.data

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException

/** Membungkus pemanggilan API: menangani sukses, error dari server, dan gangguan jaringan. */
suspend fun <T> apiCall(block: suspend () -> Response<ApiResponse<T>>): Resource<T> =
    withContext(Dispatchers.IO) {
        try {
            val response = block()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                if (body.success) Resource.Success(body.data, body.message ?: "")
                else Resource.Error(body.message ?: "Permintaan gagal")
            } else {
                val msg = try {
                    Gson().fromJson(response.errorBody()?.string(), ApiResponse::class.java)?.message
                } catch (e: Exception) {
                    null
                }
                Resource.Error(msg ?: "Terjadi kesalahan pada server (${response.code()})")
            }
        } catch (e: IOException) {
            Resource.Error("Tidak dapat terhubung ke server. Periksa XAMPP dan alamat BASE_URL.")
        } catch (e: Exception) {
            Resource.Error("Terjadi kesalahan: ${e.localizedMessage}")
        }
    }
