package com.umko.sewakendaraan.ui

import android.content.Intent
import android.os.Bundle
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.ApiClient
import com.umko.sewakendaraan.data.Kendaraan
import com.umko.sewakendaraan.data.Resource
import com.umko.sewakendaraan.data.apiCall
import com.umko.sewakendaraan.databinding.ActivityBookingBinding
import com.umko.sewakendaraan.util.Fmt
import com.umko.sewakendaraan.util.loadUrl
import com.umko.sewakendaraan.util.toast
import com.umko.sewakendaraan.util.visible
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

class BookingActivity : BaseActivity() {
    private lateinit var b: ActivityBookingBinding
    private lateinit var k: Kendaraan
    private var mulai: LocalDate? = null
    private var selesai: LocalDate? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityBookingBinding.inflate(layoutInflater)
        setContentView(b.root)

        k = IntentCompat.getSerializableExtra(intent, DetailKendaraanActivity.EXTRA, Kendaraan::class.java)
            ?: run {
                finish()
                return
            }

        b.tvKendaraan.text = "${k.merek} ${k.nama} (${k.plat})"
        b.tvHarga.text = "${Fmt.rupiah(k.hargaPerHari)} / hari"
        b.ivFoto.loadUrl(k.gambarUrl, k.jenis)
        perbarui()

        b.btnMulai.setOnClickListener {
            pilihTanggal(mulai) {
                mulai = it
                // jika tanggal selesai sebelum tanggal mulai, reset
                if (selesai?.isBefore(it) == true) selesai = null
                perbarui()
            }
        }
        b.btnSelesai.setOnClickListener {
            pilihTanggal(selesai ?: mulai) {
                selesai = it
                perbarui()
            }
        }
        b.btnPesan.setOnClickListener { kirim() }

        pasangListenerDurasi()

        // Pengantaran
        b.chipAmbil.setOnCheckedStateChangeListener { _, ids ->
            val antar = ids.firstOrNull() == R.id.chipAntar
            b.tilLokasi.visible(antar)
            b.tvInfoAntar.visible(antar)
        }
    }

    /** Durasi cepat: tanggal mulai otomatis hari ini jika belum dipilih. */
    private fun pasangListenerDurasi() {
        val durasi = mapOf(R.id.chipD1 to 1, R.id.chipD2 to 2, R.id.chipD3 to 3, R.id.chipD7 to 7, R.id.chipD14 to 14)
        b.chipDurasi.setOnCheckedStateChangeListener { _, ids ->
            val hari = durasi[ids.firstOrNull()] ?: return@setOnCheckedStateChangeListener
            val awal = mulai ?: LocalDate.now().also { mulai = it }
            selesai = awal.plusDays(hari - 1L)
            perbarui()
        }
    }

    private fun pilihTanggal(awal: LocalDate?, onPicked: (LocalDate) -> Unit) {
        val batas = CalendarConstraints.Builder()
            .setValidator(DateValidatorPointForward.now())
            .build()
        val builder = MaterialDatePicker.Builder.datePicker()
            .setTitleText("Pilih tanggal")
            .setCalendarConstraints(batas)
        awal?.let { builder.setSelection(it.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()) }

        val picker = builder.build()
        picker.addOnPositiveButtonClickListener { ms ->
            onPicked(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
        }
        picker.show(supportFragmentManager, "tanggal")
    }

    /** Jumlah hari dihitung inklusif: mulai = selesai berarti 1 hari. */
    private fun hitungHari(): Int? {
        val m = mulai ?: return null
        val s = selesai ?: return null
        return (ChronoUnit.DAYS.between(m, s) + 1).toInt()
    }

    private fun perbarui() {
        b.btnMulai.text = mulai?.let { Fmt.tanggal(it) } ?: "Pilih tanggal mulai"
        b.btnSelesai.text = selesai?.let { Fmt.tanggal(it) } ?: "Pilih tanggal selesai"
        val hari = hitungHari()
        if (hari == null) {
            b.tvDurasi.text = "Durasi: -"
            b.tvPeriode.text = "Pilih tanggal mulai dan selesai"
            b.tvTotal.text = "Total: -"
        } else {
            b.tvDurasi.text = "Durasi: $hari hari x ${Fmt.rupiah(k.hargaPerHari)}"
            b.tvPeriode.text = "${Fmt.tanggal(mulai!!)} - ${Fmt.tanggal(selesai!!)}"
            b.tvTotal.text = "Total: ${Fmt.rupiah(hari * k.hargaPerHari)}"
        }
        // Sorot chip durasi yang cocok (tanpa memicu perubahan tanggal)
        val cocok = when (hari) {
            1 -> R.id.chipD1; 2 -> R.id.chipD2; 3 -> R.id.chipD3; 7 -> R.id.chipD7; 14 -> R.id.chipD14
            else -> null
        }
        b.chipDurasi.setOnCheckedStateChangeListener(null)
        b.chipDurasi.clearCheck()
        cocok?.let { b.chipDurasi.check(it) }
        pasangListenerDurasi()
    }

    private fun kirim() {
        val m = mulai
        val s = selesai
        if (m == null || s == null) {
            toast("Pilih tanggal mulai dan selesai terlebih dahulu")
            return
        }
        if (s.isBefore(m)) {
            toast("Tanggal selesai tidak boleh sebelum tanggal mulai")
            return
        }

        val antar = b.chipAmbil.checkedChipId == R.id.chipAntar
        val lokasi = b.etLokasi.text.toString().trim()
        if (antar && lokasi.isEmpty()) {
            b.tilLokasi.error = "Isi alamat pengantaran"
            return
        }
        b.tilLokasi.error = null
        if (!b.cbSetuju.isChecked) {
            toast("Centang persetujuan syarat sewa terlebih dahulu")
            return
        }

        // Cara pengambilan disimpan di kolom catatan (maks. 255 karakter di database)
        val awalan = if (antar) "[Diantar ke: $lokasi]" else "[Ambil di kantor]"
        val catatan = listOf(awalan, b.etCatatan.text.toString().trim())
            .filter { it.isNotEmpty() }.joinToString(" ").take(255)

        val body = mapOf(
            "kendaraan_id" to k.id,
            "tgl_mulai" to Fmt.iso(m),
            "tgl_selesai" to Fmt.iso(s),
            "catatan" to catatan
        )
        setLoading(true)
        lifecycleScope.launch {
            when (val r = apiCall { ApiClient.service.pesananCreate(body) }) {
                is Resource.Success -> {
                    toast("Pesanan terkirim, menunggu persetujuan admin")
                    r.data?.let {
                        startActivity(
                            Intent(this@BookingActivity, DetailPesananActivity::class.java)
                                .putExtra(DetailPesananActivity.EXTRA, it)
                        )
                    }
                    finish()
                }
                is Resource.Error -> {
                    setLoading(false)
                    toast(r.message)
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        b.progress.visible(loading)
        b.btnPesan.isEnabled = !loading
    }
}
