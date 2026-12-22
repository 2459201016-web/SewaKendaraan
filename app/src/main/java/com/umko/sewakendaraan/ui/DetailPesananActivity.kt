package com.umko.sewakendaraan.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.ApiClient
import com.umko.sewakendaraan.data.Config
import com.umko.sewakendaraan.data.Pesanan
import com.umko.sewakendaraan.data.Resource
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.data.apiCall
import com.umko.sewakendaraan.databinding.ActivityDetailPesananBinding
import com.umko.sewakendaraan.util.Fmt
import com.umko.sewakendaraan.util.bagikanTeks
import com.umko.sewakendaraan.util.bukaWhatsApp
import com.umko.sewakendaraan.util.loadUrl
import com.umko.sewakendaraan.util.statusColor
import com.umko.sewakendaraan.util.toast
import com.umko.sewakendaraan.util.visible
import kotlinx.coroutines.launch

/**
 * Alur status pesanan:
 *  Menunggu -> Disetujui -> Berjalan -> Selesai
 *  Menunggu -> Ditolak (admin) / Dibatalkan (pelanggan atau admin)
 */
class DetailPesananActivity : BaseActivity() {
    companion object {
        const val EXTRA = "pesanan"
    }

    private lateinit var b: ActivityDetailPesananBinding
    private lateinit var p: Pesanan

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityDetailPesananBinding.inflate(layoutInflater)
        setContentView(b.root)

        p = IntentCompat.getSerializableExtra(intent, EXTRA, Pesanan::class.java) ?: run {
            finish()
            return
        }
        bind()
    }

    private fun bind() {
        b.tvKode.text = "#${p.id}"
        b.tvStatus.text = p.status
        b.tvStatus.backgroundTintList = ColorStateList.valueOf(statusColor(p.status))
        b.ivFoto.loadUrl(p.gambarUrl)
        b.tvKendaraan.text = p.namaKendaraan
        b.tvPlat.text = p.plat
        (b.tvPelanggan.parent as View).visible(Session.isAdmin)
        b.tvPelanggan.text = "${p.namaPelanggan ?: "-"}\n${p.noHp ?: "-"}"
        b.tvTanggal.text = "${Fmt.tanggal(p.tglMulai)} s/d ${Fmt.tanggal(p.tglSelesai)}"
        b.tvDurasi.text = "${p.jumlahHari} hari"
        b.tvTotal.text = Fmt.rupiah(p.totalHarga)
        b.tvCatatan.text = p.catatan?.takeIf { it.isNotBlank() } ?: "-"
        renderTimeline()
        renderKontak()
        renderTombol()
    }

    /** Garis waktu: Menunggu -> Disetujui -> Berjalan -> Selesai. */
    private fun renderTimeline() {
        val tahap = listOf("Menunggu", "Disetujui", "Berjalan", "Selesai")
        val gagal = p.status == "Ditolak" || p.status == "Dibatalkan"
        b.llTimeline.visible(!gagal)

        val aktif = tahap.indexOf(p.status)          // -1 jika ditolak/dibatalkan
        val dots = listOf(b.dot1, b.dot2, b.dot3, b.dot4)
        val labels = listOf(b.lbl1, b.lbl2, b.lbl3, b.lbl4)
        val lines = listOf(b.line1, b.line2, b.line3)
        val hijau = getColor(R.color.primary)
        val abu = Color.parseColor("#D1D5DB")

        dots.forEachIndexed { i, dot ->
            val selesaiTahap = i <= aktif
            dot.backgroundTintList = ColorStateList.valueOf(if (selesaiTahap) hijau else abu)
            dot.text = if (i < aktif || p.status == "Selesai") "\u2713" else (i + 1).toString()
            labels[i].setTextColor(if (selesaiTahap) hijau else getColor(R.color.text_secondary))
        }
        lines.forEachIndexed { i, line ->
            line.setBackgroundColor(if (i < aktif) hijau else abu)
        }

        b.tvBanner.setTextColor(getColor(R.color.text_primary))
        b.tvBanner.text = when (p.status) {
            "Menunggu" -> "Pesanan menunggu persetujuan admin."
            "Disetujui" -> "Pesanan disetujui. Hubungi admin untuk serah terima kendaraan pada tanggal mulai."
            "Berjalan" -> "Kendaraan sedang disewa. Kembalikan paling lambat pada ${Fmt.tanggal(p.tglSelesai)}."
            "Selesai" -> "Sewa selesai. Terima kasih sudah menggunakan layanan kami!"
            "Ditolak" -> "Maaf, pesanan ini ditolak admin. Silakan pilih kendaraan atau tanggal lain."
            else -> "Pesanan ini telah dibatalkan."
        }
    }

    private fun renderKontak() {
        if (Session.isAdmin) {
            b.btnWa.text = "Hubungi Pelanggan"
            b.btnWa.visible(!p.noHp.isNullOrBlank())
            b.btnWa.setOnClickListener {
                bukaWhatsApp(
                    p.noHp,
                    "Halo ${p.namaPelanggan ?: ""}, terkait pesanan #${p.id} (${p.namaKendaraan}) " +
                        "tanggal ${Fmt.tanggal(p.tglMulai)} - ${Fmt.tanggal(p.tglSelesai)}, status: ${p.status}."
                )
            }
        } else {
            b.btnWa.text = "Hubungi Admin"
            b.btnWa.visible(true)
            b.btnWa.setOnClickListener {
                bukaWhatsApp(
                    Config.ADMIN_WA,
                    "Halo admin, saya ingin menanyakan pesanan #${p.id} (${p.namaKendaraan}) " +
                        "tanggal ${Fmt.tanggal(p.tglMulai)} - ${Fmt.tanggal(p.tglSelesai)}."
                )
            }
        }
        b.btnBagikan.setOnClickListener {
            bagikanTeks(
                "Bagikan pesanan",
                "Pesanan #${p.id} - ${p.namaKendaraan} (${p.plat})\n" +
                    "Periode: ${Fmt.tanggal(p.tglMulai)} s/d ${Fmt.tanggal(p.tglSelesai)} (${p.jumlahHari} hari)\n" +
                    "Total: ${Fmt.rupiah(p.totalHarga)}\nStatus: ${p.status}"
            )
        }
    }

    private fun renderTombol() {
        b.btnAksi1.visibility = View.GONE
        b.btnAksi2.visibility = View.GONE

        if (Session.isAdmin) {
            when (p.status) {
                "Menunggu" -> {
                    atur(b.btnAksi1, "Setujui Pesanan", "Disetujui")
                    atur(b.btnAksi2, "Tolak Pesanan", "Ditolak")
                }
                "Disetujui" -> {
                    atur(b.btnAksi1, "Mulai Sewa (Serahkan Kendaraan)", "Berjalan")
                    atur(b.btnAksi2, "Batalkan Pesanan", "Dibatalkan")
                }
                "Berjalan" -> atur(b.btnAksi1, "Selesaikan Sewa (Kendaraan Kembali)", "Selesai")
            }
        } else if (p.status == "Menunggu") {
            atur(b.btnAksi1, "Batalkan Pesanan", "Dibatalkan")
        }
    }

    private fun atur(btn: MaterialButton, label: String, statusBaru: String) {
        btn.text = label
        btn.visibility = View.VISIBLE
        btn.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(label)
                .setMessage("Ubah status pesanan #${p.id} menjadi \"$statusBaru\"?")
                .setPositiveButton("Ya") { _, _ -> ubahStatus(statusBaru) }
                .setNegativeButton("Tidak", null)
                .show()
        }
    }

    private fun ubahStatus(statusBaru: String) {
        b.progress.visible(true)
        b.btnAksi1.isEnabled = false
        b.btnAksi2.isEnabled = false
        lifecycleScope.launch {
            val r = apiCall { ApiClient.service.pesananUpdateStatus(mapOf("id" to p.id, "status" to statusBaru)) }
            b.progress.visible(false)
            b.btnAksi1.isEnabled = true
            b.btnAksi2.isEnabled = true
            when (r) {
                is Resource.Success -> {
                    r.data?.let { p = it }
                    toast("Status diperbarui: ${p.status}")
                    setResult(RESULT_OK)
                    bind()
                }
                is Resource.Error -> toast(r.message)
            }
        }
    }
}
