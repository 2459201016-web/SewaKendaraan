package com.umko.sewakendaraan.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.ApiClient
import com.umko.sewakendaraan.data.Pesanan
import com.umko.sewakendaraan.data.Resource
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.data.apiCall
import com.umko.sewakendaraan.databinding.FragmentPesananBinding
import com.umko.sewakendaraan.util.toast
import com.umko.sewakendaraan.util.visible
import kotlinx.coroutines.launch

/** Riwayat pesanan. Pelanggan melihat pesanan miliknya, admin melihat semua pesanan. */
class PesananFragment : Fragment() {
    private var _b: FragmentPesananBinding? = null
    private val b get() = _b!!

    private val adapter = PesananAdapter { p ->
        startActivity(
            Intent(requireContext(), DetailPesananActivity::class.java)
                .putExtra(DetailPesananActivity.EXTRA, p)
        )
    }
    private var semua: List<Pesanan> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentPesananBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter
        b.chipGroup.setOnCheckedStateChangeListener { _, _ -> tampilkan() }
        b.tvJudul.text = if (Session.isAdmin) "Kelola Pesanan" else "Pesanan Saya"
        b.tvRingkasan.text = if (Session.isAdmin) "Setujui dan pantau semua pesanan" else "Pantau status sewa kendaraanmu"
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        b.progress.visible(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val r = apiCall { ApiClient.service.pesananList() }
            if (_b == null) return@launch
            b.progress.visible(false)
            when (r) {
                is Resource.Success -> {
                    semua = r.data.orEmpty()
                    b.tvAngkaTotal.text = semua.size.toString()
                    b.tvAngkaAktif.text = semua.count { it.status in listOf("Menunggu", "Disetujui", "Berjalan") }.toString()
                    b.tvAngkaSelesai.text = semua.count { it.status == "Selesai" }.toString()
                    tampilkan()
                }
                is Resource.Error -> requireContext().toast(r.message)
            }
        }
    }

    private fun tampilkan() {
        val list = when (b.chipGroup.checkedChipId) {
            R.id.chipMenunggu -> semua.filter { it.status == "Menunggu" }
            R.id.chipDisetujui -> semua.filter { it.status == "Disetujui" }
            R.id.chipBerjalan -> semua.filter { it.status == "Berjalan" }
            R.id.chipSelesai -> semua.filter { it.status == "Selesai" }
            R.id.chipLainnya -> semua.filter { it.status == "Ditolak" || it.status == "Dibatalkan" }
            else -> semua
        }
        adapter.submit(list)
        b.tvKosong.text = if (semua.isEmpty()) {
            if (Session.isAdmin) "Belum ada pesanan masuk" else "Belum ada pesanan.\nPilih kendaraan di Beranda untuk mulai menyewa."
        } else "Tidak ada pesanan dengan status ini"
        b.tvKosong.visible(list.isEmpty())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
