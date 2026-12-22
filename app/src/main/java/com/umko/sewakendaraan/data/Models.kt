package com.umko.sewakendaraan.data

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class ApiResponse<T>(
    val success: Boolean,
    val message: String?,
    val data: T?
)

data class User(
    val id: Int,
    val nama: String,
    val email: String,
    @SerializedName("no_hp") val noHp: String?,
    val role: String
)

data class AuthData(
    val token: String,
    val user: User
)

data class Kendaraan(
    val id: Int,
    val nama: String,
    val merek: String,
    val jenis: String,          // Mobil | Motor
    val plat: String,
    val tahun: Int,
    val transmisi: String,      // Manual | Otomatis
    val kapasitas: Int,
    @SerializedName("harga_per_hari") val hargaPerHari: Int,
    val deskripsi: String?,
    @SerializedName("gambar_url") val gambarUrl: String?,
    val status: String          // Tersedia | Perawatan
) : Serializable

data class Pesanan(
    val id: Int,
    @SerializedName("kendaraan_id") val kendaraanId: Int,
    @SerializedName("nama_kendaraan") val namaKendaraan: String,
    val plat: String,
    @SerializedName("gambar_url") val gambarUrl: String?,
    @SerializedName("nama_pelanggan") val namaPelanggan: String?,
    @SerializedName("no_hp") val noHp: String?,
    @SerializedName("tgl_mulai") val tglMulai: String,
    @SerializedName("tgl_selesai") val tglSelesai: String,
    @SerializedName("jumlah_hari") val jumlahHari: Int,
    @SerializedName("total_harga") val totalHarga: Int,
    val status: String,         // Menunggu | Disetujui | Berjalan | Selesai | Ditolak | Dibatalkan
    val catatan: String?
) : Serializable

sealed class Resource<out T> {
    data class Success<T>(val data: T?, val message: String) : Resource<T>()
    data class Error(val message: String) : Resource<Nothing>()
}
