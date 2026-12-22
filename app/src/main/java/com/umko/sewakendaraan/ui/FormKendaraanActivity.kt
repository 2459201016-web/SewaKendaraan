package com.umko.sewakendaraan.ui

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.umko.sewakendaraan.data.ApiClient
import com.umko.sewakendaraan.data.Kendaraan
import com.umko.sewakendaraan.data.Resource
import com.umko.sewakendaraan.data.apiCall
import com.umko.sewakendaraan.databinding.ActivityFormKendaraanBinding
import com.umko.sewakendaraan.util.toast
import com.umko.sewakendaraan.util.visible
import kotlinx.coroutines.launch

/** Tambah / ubah / hapus kendaraan (khusus admin). */
class FormKendaraanActivity : BaseActivity() {
    private lateinit var b: ActivityFormKendaraanBinding
    private var kendaraan: Kendaraan? = null

    private val jenisList = listOf("Mobil", "Motor")
    private val transmisiList = listOf("Manual", "Otomatis")
    private val statusList = listOf("Tersedia", "Perawatan")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityFormKendaraanBinding.inflate(layoutInflater)
        setContentView(b.root)

        isiSpinner(b.spJenis, jenisList)
        isiSpinner(b.spTransmisi, transmisiList)
        isiSpinner(b.spStatus, statusList)

        kendaraan = IntentCompat.getSerializableExtra(intent, DetailKendaraanActivity.EXTRA, Kendaraan::class.java)
        kendaraan?.let { isiForm(it) }
        title = if (kendaraan == null) "Tambah Kendaraan" else "Ubah Kendaraan"

        b.btnSimpan.setOnClickListener { simpan() }
        b.btnHapus.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hapus kendaraan")
                .setMessage("Kendaraan yang dihapus tidak dapat dikembalikan. Lanjutkan?")
                .setPositiveButton("Hapus") { _, _ -> hapus() }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun isiSpinner(sp: Spinner, data: List<String>) {
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, data)
    }

    private fun isiForm(k: Kendaraan) {
        b.etNama.setText(k.nama)
        b.etMerek.setText(k.merek)
        b.spJenis.setSelection(jenisList.indexOf(k.jenis).coerceAtLeast(0))
        b.etPlat.setText(k.plat)
        b.etTahun.setText(k.tahun.toString())
        b.spTransmisi.setSelection(transmisiList.indexOf(k.transmisi).coerceAtLeast(0))
        b.etKapasitas.setText(k.kapasitas.toString())
        b.etHarga.setText(k.hargaPerHari.toString())
        b.spStatus.setSelection(statusList.indexOf(k.status).coerceAtLeast(0))
        b.etGambar.setText(k.gambarUrl ?: "")
        b.etDeskripsi.setText(k.deskripsi ?: "")
        b.btnHapus.visible(true)
    }

    private fun simpan() {
        val nama = b.etNama.text.toString().trim()
        val merek = b.etMerek.text.toString().trim()
        val plat = b.etPlat.text.toString().trim()
        val tahun = b.etTahun.text.toString().toIntOrNull()
        val kapasitas = b.etKapasitas.text.toString().toIntOrNull()
        val harga = b.etHarga.text.toString().toIntOrNull()

        if (nama.isEmpty() || merek.isEmpty() || plat.isEmpty()) {
            toast("Nama, merek, dan plat wajib diisi")
            return
        }
        if (tahun == null || kapasitas == null || harga == null || harga <= 0) {
            toast("Tahun, kapasitas, dan harga harus berupa angka yang valid")
            return
        }

        val body = mutableMapOf<String, Any?>(
            "nama" to nama,
            "merek" to merek,
            "jenis" to jenisList[b.spJenis.selectedItemPosition],
            "plat" to plat,
            "tahun" to tahun,
            "transmisi" to transmisiList[b.spTransmisi.selectedItemPosition],
            "kapasitas" to kapasitas,
            "harga_per_hari" to harga,
            "status" to statusList[b.spStatus.selectedItemPosition],
            "gambar_url" to b.etGambar.text.toString().trim(),
            "deskripsi" to b.etDeskripsi.text.toString().trim()
        )
        val lama = kendaraan
        if (lama != null) body["id"] = lama.id

        setLoading(true)
        lifecycleScope.launch {
            val r = apiCall {
                if (lama == null) ApiClient.service.kendaraanCreate(body)
                else ApiClient.service.kendaraanUpdate(body)
            }
            when (r) {
                is Resource.Success -> {
                    toast("Data kendaraan disimpan")
                    val hasil = Intent()
                    r.data?.let { hasil.putExtra(DetailKendaraanActivity.EXTRA, it) }
                    setResult(RESULT_OK, hasil)
                    finish()
                }
                is Resource.Error -> {
                    setLoading(false)
                    toast(r.message)
                }
            }
        }
    }

    private fun hapus() {
        val k = kendaraan ?: return
        setLoading(true)
        lifecycleScope.launch {
            when (val r = apiCall { ApiClient.service.kendaraanDelete(mapOf("id" to k.id)) }) {
                is Resource.Success -> {
                    toast("Kendaraan dihapus")
                    setResult(RESULT_OK, Intent().putExtra(DetailKendaraanActivity.EXTRA_DELETED, true))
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
        b.btnSimpan.isEnabled = !loading
        b.btnHapus.isEnabled = !loading
    }
}
