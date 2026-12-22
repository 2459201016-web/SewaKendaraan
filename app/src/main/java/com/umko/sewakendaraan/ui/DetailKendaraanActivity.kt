package com.umko.sewakendaraan.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.IntentCompat
import androidx.appcompat.content.res.AppCompatResources
import com.google.android.material.chip.Chip
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.Config
import com.umko.sewakendaraan.data.Favorit
import com.umko.sewakendaraan.data.Kendaraan
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.databinding.ActivityDetailKendaraanBinding
import com.umko.sewakendaraan.util.Fasilitas
import com.umko.sewakendaraan.util.Fmt
import com.umko.sewakendaraan.util.bagikanTeks
import com.umko.sewakendaraan.util.bukaWhatsApp
import com.umko.sewakendaraan.util.toast
import com.umko.sewakendaraan.util.visible
import com.umko.sewakendaraan.util.loadUrl
import com.umko.sewakendaraan.util.statusColor

class DetailKendaraanActivity : BaseActivity() {
    companion object {
        const val EXTRA = "kendaraan"
        const val EXTRA_DELETED = "deleted"
    }

    private lateinit var b: ActivityDetailKendaraanBinding
    private lateinit var k: Kendaraan

    // Hasil dari layar ubah/hapus kendaraan (khusus admin)
    private val editLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == RESULT_OK) {
            val data = res.data ?: return@registerForActivityResult
            if (data.getBooleanExtra(EXTRA_DELETED, false)) {
                finish()
            } else {
                IntentCompat.getSerializableExtra(data, EXTRA, Kendaraan::class.java)?.let {
                    k = it
                    bind()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityDetailKendaraanBinding.inflate(layoutInflater)
        setContentView(b.root)

        k = IntentCompat.getSerializableExtra(intent, EXTRA, Kendaraan::class.java) ?: run {
            finish()
            return
        }
        bind()
    }

    private fun bind() {
        b.ivFoto.loadUrl(k.gambarUrl, k.jenis)
        b.tvNama.text = "${k.merek} ${k.nama}"
        b.tvPlat.text = "Plat ${k.plat}"
        b.tvJenis.text = k.jenis.uppercase()
        b.tvStatus.text = k.status
        b.tvStatus.backgroundTintList = ColorStateList.valueOf(statusColor(k.status))
        b.tvHarga.text = "${Fmt.rupiah(k.hargaPerHari)} / hari"
        b.tvSpecTransmisi.text = k.transmisi
        b.tvSpecKapasitas.text = "${k.kapasitas} orang"
        b.tvSpecTahun.text = k.tahun.toString()
        b.tvDeskripsi.text = k.deskripsi?.takeIf { it.isNotBlank() } ?: "Tidak ada deskripsi."

        b.tvTarif1.text = Fmt.rupiah(k.hargaPerHari)
        b.tvTarif3.text = Fmt.rupiah(k.hargaPerHari * 3)
        b.tvTarif7.text = Fmt.rupiah(k.hargaPerHari * 7)

        // Fasilitas sebagai chip
        b.chipFasilitas.removeAllViews()
        Fasilitas.untuk(k).forEach { f ->
            val chip = Chip(this).apply {
                text = f
                isCheckable = false
                isClickable = false
                chipBackgroundColor = ColorStateList.valueOf(getColor(R.color.primary_soft))
                chipStrokeColor = ColorStateList.valueOf(getColor(R.color.primary_light))
                chipStrokeWidth = 1f * resources.displayMetrics.density
                setTextColor(getColor(R.color.primary_dark))
                textSize = 13f
                chipIcon = AppCompatResources.getDrawable(context, R.drawable.ic_check_circle)
                chipIconTint = ColorStateList.valueOf(getColor(R.color.primary))
                isChipIconVisible = true
            }
            b.chipFasilitas.addView(chip)
        }

        b.tvSyarat.text = Fasilitas.SYARAT.joinToString("\n") { "\u2022  $it" }

        // Favorit & bagikan
        b.btnFavorit.visible(!Session.isAdmin)
        renderFavorit()
        b.btnFavorit.setOnClickListener {
            val jadi = Favorit.toggle(k.id)
            renderFavorit()
            toast(if (jadi) "Ditambahkan ke favorit" else "Dihapus dari favorit")
        }
        b.btnBagikan.setOnClickListener {
            bagikanTeks(
                "Bagikan kendaraan",
                "${k.merek} ${k.nama} (${k.tahun}) - ${k.transmisi}, ${k.kapasitas} orang\n" +
                    "Sewa ${Fmt.rupiah(k.hargaPerHari)} / hari di ${Config.NAMA_USAHA}."
            )
        }
        b.btnTanya.visible(!Session.isAdmin)
        b.btnTanya.setOnClickListener {
            bukaWhatsApp(
                Config.ADMIN_WA,
                "Halo admin, saya ingin bertanya tentang ${k.merek} ${k.nama} (${k.plat})."
            )
        }

        if (Session.isAdmin) {
            b.btnAksi.text = "Ubah / Hapus Kendaraan"
            b.btnAksi.isEnabled = true
            b.btnAksi.setOnClickListener {
                editLauncher.launch(
                    Intent(this, FormKendaraanActivity::class.java).putExtra(EXTRA, k)
                )
            }
        } else {
            val tersedia = k.status == "Tersedia"
            b.btnAksi.text = if (tersedia) "Sewa Sekarang" else "Sedang Perawatan"
            b.btnAksi.isEnabled = tersedia
            b.btnAksi.setOnClickListener {
                startActivity(Intent(this, BookingActivity::class.java).putExtra(EXTRA, k))
            }
        }
    }

    private fun renderFavorit() {
        val fav = Favorit.isFavorit(k.id)
        b.btnFavorit.setImageResource(if (fav) R.drawable.ic_heart_filled else R.drawable.ic_heart)
    }
}
