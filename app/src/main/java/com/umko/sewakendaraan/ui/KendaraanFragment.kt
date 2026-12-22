package com.umko.sewakendaraan.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doOnTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.ApiClient
import com.umko.sewakendaraan.data.Favorit
import com.umko.sewakendaraan.data.Kendaraan
import com.umko.sewakendaraan.data.Resource
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.data.apiCall
import com.umko.sewakendaraan.databinding.FragmentKendaraanBinding
import com.umko.sewakendaraan.util.toast
import com.umko.sewakendaraan.util.visible
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime

/** Daftar kendaraan. Pelanggan: memilih kendaraan untuk disewa. Admin: kelola data kendaraan. */
class KendaraanFragment : Fragment() {
    companion object {
        /** Diisi dari Profil agar Beranda langsung menampilkan favorit. */
        var bukaFavorit = false
    }

    private var _b: FragmentKendaraanBinding? = null
    private val b get() = _b!!

    private val adapter = KendaraanAdapter(
        onClick = { k ->
            startActivity(
                Intent(requireContext(), DetailKendaraanActivity::class.java)
                    .putExtra(DetailKendaraanActivity.EXTRA, k)
            )
        },
        onFavoritChanged = { _, jadi ->
            // Saat filter favorit aktif, kartu yang dibatalkan langsung hilang dari daftar.
            if (!jadi && _b?.chipFavorit?.isChecked == true) terapkanFilter()
        }
    )

    private var searchJob: Job? = null
    private var jenis: String? = null
    private var semua: List<Kendaraan> = emptyList()
    private var urut = 0

    private val opsiUrut = listOf("Rekomendasi", "Harga termurah", "Harga termahal", "Tahun terbaru", "Nama A-Z")

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentKendaraanBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter

        // Header: sapaan sesuai jam + inisial pengguna
        val jam = LocalTime.now().hour
        val salam = when {
            jam < 11 -> "Selamat pagi"
            jam < 15 -> "Selamat siang"
            jam < 18 -> "Selamat sore"
            else -> "Selamat malam"
        }
        val namaDepan = Session.nama.trim().substringBefore(" ").ifEmpty { "Sobat" }
        b.tvSapaan.text = "$salam, $namaDepan"
        b.tvSubSapaan.text = if (Session.isAdmin) "Kelola armada rental Anda" else "Mau sewa apa hari ini?"
        b.tvInisial.text = namaDepan.take(1).uppercase()
        b.llStatistik.visible(Session.isAdmin)

        b.fabTambah.visible(Session.isAdmin)
        b.fabTambah.setOnClickListener {
            startActivity(Intent(requireContext(), FormKendaraanActivity::class.java))
        }

        // Favorit hanya untuk pelanggan
        b.chipFavorit.visible(!Session.isAdmin)
        if (bukaFavorit && !Session.isAdmin) {
            b.chipFavorit.isChecked = true
        }
        bukaFavorit = false

        b.chipGroup.setOnCheckedStateChangeListener { _, ids ->
            jenis = when (ids.firstOrNull()) {
                R.id.chipMobil -> "Mobil"
                R.id.chipMotor -> "Motor"
                else -> null
            }
            load()
        }

        // Filter tambahan dikerjakan di aplikasi (tanpa panggilan server)
        listOf(b.chipTersedia, b.chipOtomatis, b.chipManual, b.chipFavorit).forEach { chip ->
            chip.setOnCheckedChangeListener { _, _ -> terapkanFilter() }
        }
        // Otomatis dan Manual saling meniadakan
        b.chipOtomatis.setOnCheckedChangeListener { _, on ->
            if (on) b.chipManual.isChecked = false
            terapkanFilter()
        }
        b.chipManual.setOnCheckedChangeListener { _, on ->
            if (on) b.chipOtomatis.isChecked = false
            terapkanFilter()
        }

        b.tvUrut.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Urutkan kendaraan")
                .setSingleChoiceItems(opsiUrut.toTypedArray(), urut) { d, which ->
                    urut = which
                    b.tvUrut.text = "Urutkan: ${opsiUrut[which]}"
                    d.dismiss()
                    terapkanFilter()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        b.etSearch.doOnTextChanged { _, _, _, _ ->
            searchJob?.cancel()
            searchJob = viewLifecycleOwner.lifecycleScope.launch {
                delay(400)
                load()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        load()
        if (Session.isAdmin) muatStatistikPesanan()
    }

    private fun load() {
        val q = b.etSearch.text.toString().trim().ifEmpty { null }
        b.progress.visible(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val r = apiCall { ApiClient.service.kendaraanList(jenis, q) }
            if (_b == null) return@launch
            b.progress.visible(false)
            when (r) {
                is Resource.Success -> {
                    semua = r.data.orEmpty()
                    if (jenis == null && q == null) perbaruiStatistikArmada()
                    terapkanFilter()
                }
                is Resource.Error -> requireContext().toast(r.message)
            }
        }
    }

    private fun terapkanFilter() {
        if (_b == null) return
        val favorit = Favorit.ids()
        var list = semua
        if (b.chipTersedia.isChecked) list = list.filter { it.status == "Tersedia" }
        if (b.chipOtomatis.isChecked) list = list.filter { it.transmisi == "Otomatis" }
        if (b.chipManual.isChecked) list = list.filter { it.transmisi == "Manual" }
        if (b.chipFavorit.isChecked) list = list.filter { favorit.contains(it.id) }

        list = when (urut) {
            1 -> list.sortedBy { it.hargaPerHari }
            2 -> list.sortedByDescending { it.hargaPerHari }
            3 -> list.sortedByDescending { it.tahun }
            4 -> list.sortedBy { "${it.merek} ${it.nama}".lowercase() }
            else -> list
        }

        adapter.submit(list)
        b.tvJumlah.text = "${list.size} kendaraan ditemukan"
        b.tvKosong.text = if (b.chipFavorit.isChecked && favorit.isEmpty())
            "Belum ada favorit.\nKetuk ikon hati pada kendaraan untuk menyimpannya."
        else "Kendaraan tidak ditemukan"
        b.tvKosong.visible(list.isEmpty())
    }

    private fun perbaruiStatistikArmada() {
        if (!Session.isAdmin) return
        b.tvStatTotal.text = semua.size.toString()
        b.tvStatTersedia.text = semua.count { it.status == "Tersedia" }.toString()
    }

    private fun muatStatistikPesanan() {
        viewLifecycleOwner.lifecycleScope.launch {
            val r = apiCall { ApiClient.service.pesananList() }
            if (_b == null) return@launch
            if (r is Resource.Success) {
                b.tvStatMenunggu.text = r.data.orEmpty().count { it.status == "Menunggu" }.toString()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
