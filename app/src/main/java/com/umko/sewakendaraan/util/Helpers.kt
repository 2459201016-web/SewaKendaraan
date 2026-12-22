package com.umko.sewakendaraan.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import com.bumptech.glide.Glide
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.Config
import com.umko.sewakendaraan.data.Kendaraan
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fmt {
    private val id = Locale("in", "ID")
    private val uiFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", id)

    fun rupiah(value: Int): String = "Rp " + String.format(id, "%,d", value)

    /** 1250000 -> "Rp 1,25 jt" (untuk angka ringkas di kartu statistik). */
    fun rupiahRingkas(value: Int): String = when {
        value >= 1_000_000 -> "Rp " + String.format(id, "%.1f", value / 1_000_000.0).removeSuffix(",0") + " jt"
        value >= 1_000 -> "Rp ${value / 1_000} rb"
        else -> "Rp $value"
    }

    /** "2026-11-30" -> "30 Nov 2026" */
    fun tanggal(iso: String): String = try {
        LocalDate.parse(iso).format(uiFmt)
    } catch (e: Exception) {
        iso
    }

    fun tanggal(date: LocalDate): String = date.format(uiFmt)

    /** LocalDate -> "2026-11-30" (format yang diterima API) */
    fun iso(date: LocalDate): String = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
}

fun statusColor(status: String): Int = Color.parseColor(
    when (status) {
        "Tersedia", "Selesai" -> "#16A34A"
        "Menunggu", "Perawatan" -> "#F59E0B"
        "Disetujui" -> "#2563EB"
        "Berjalan" -> "#7C3AED"
        else -> "#DC2626" // Ditolak, Dibatalkan
    }
)

fun Context.toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

fun View.visible(show: Boolean) {
    visibility = if (show) View.VISIBLE else View.GONE
}

/** Memuat gambar dari URL. Jika kosong/gagal, tampil placeholder bergradasi sesuai jenis kendaraan. */
fun ImageView.loadUrl(url: String?, jenis: String? = null) {
    val ph = if (jenis == "Motor") R.drawable.bg_ph_motor else R.drawable.bg_ph_mobil
    Glide.with(this)
        .load(url?.takeIf { it.isNotBlank() })
        .placeholder(ph)
        .error(ph)
        .fallback(ph)
        .centerCrop()
        .into(this)
}

/** Fasilitas standar per kendaraan. Ubah daftar ini sesuai layanan rental yang sebenarnya. */
object Fasilitas {
    fun untuk(k: Kendaraan): List<String> {
        val list = mutableListOf<String>()
        if (k.jenis == "Motor") {
            list += listOf("Helm 2 buah", "Jas hujan", "Asuransi dasar", "Servis rutin", "Kondisi bersih")
        } else {
            list += listOf("AC dingin", "Audio & USB", "Asuransi dasar", "Servis rutin", "Kondisi bersih")
            if (k.kapasitas >= 7) list += "Bagasi luas"
        }
        if (k.transmisi == "Otomatis") list += "Transmisi otomatis"
        return list
    }

    val SYARAT = listOf(
        "KTP asli dan SIM yang masih berlaku (SIM A untuk mobil, SIM C untuk motor).",
        "Menyerahkan jaminan sesuai kesepakatan dengan admin saat serah terima.",
        "Bahan bakar dikembalikan seperti saat kendaraan diterima.",
        "Keterlambatan pengembalian dan kerusakan mengikuti kebijakan rental."
    )
}

/** Mengubah nomor lokal (08xx) atau +62 menjadi format wa.me (62xx). */
fun normalisasiNomor(hp: String?): String {
    val digit = hp.orEmpty().filter { it.isDigit() }
    return when {
        digit.startsWith("0") -> "62" + digit.drop(1)
        digit.startsWith("62") -> digit
        digit.startsWith("8") -> "62$digit"
        else -> digit
    }
}

fun Context.bukaWhatsApp(nomor: String?, pesan: String) {
    val n = normalisasiNomor(nomor)
    if (n.isEmpty()) {
        toast("Nomor WhatsApp tidak tersedia")
        return
    }
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$n?text=${Uri.encode(pesan)}")))
    } catch (e: ActivityNotFoundException) {
        toast("Tidak ada aplikasi untuk membuka WhatsApp")
    }
}

fun Context.bagikanTeks(judul: String, teks: String) {
    val i = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, teks)
    }
    startActivity(Intent.createChooser(i, judul))
}
