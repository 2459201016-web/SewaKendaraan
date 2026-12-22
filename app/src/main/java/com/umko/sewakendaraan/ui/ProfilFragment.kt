package com.umko.sewakendaraan.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.ApiClient
import com.umko.sewakendaraan.data.Config
import com.umko.sewakendaraan.data.Favorit
import com.umko.sewakendaraan.data.Resource
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.data.apiCall
import com.umko.sewakendaraan.databinding.FragmentProfilBinding
import com.umko.sewakendaraan.util.Fmt
import com.umko.sewakendaraan.util.bukaWhatsApp
import com.umko.sewakendaraan.util.visible
import kotlinx.coroutines.launch

class ProfilFragment : Fragment() {
    private var _b: FragmentProfilBinding? = null
    private val b get() = _b!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentProfilBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.tvNama.text = Session.nama
        b.tvInisial.text = Session.nama.trim().take(1).uppercase()
        b.tvRole.text = if (Session.isAdmin) "ADMIN RENTAL" else "PELANGGAN"
        b.tvEmail.text = Session.email
        b.tvHp.text = Session.noHp

        if (Session.isAdmin) {
            b.tvStatLabel1.text = "Pesanan"
            b.tvStatLabel2.text = "Perlu disetujui"
            b.tvStatLabel3.text = "Pendapatan"
            b.rowFavorit.visible(false)
            b.rowBantuan.visible(false)
        } else {
            b.tvStat3.text = Favorit.count().toString()
        }

        b.rowFavorit.setOnClickListener {
            KendaraanFragment.bukaFavorit = true
            (activity as? MainActivity)?.pindahKe(R.id.nav_kendaraan)
        }
        b.rowPesanan.setOnClickListener { (activity as? MainActivity)?.pindahKe(R.id.nav_pesanan) }
        b.rowBantuan.setOnClickListener {
            requireContext().bukaWhatsApp(Config.ADMIN_WA, "Halo admin, saya butuh bantuan terkait aplikasi ${Config.NAMA_USAHA}.")
        }
        b.rowTentang.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle(Config.NAMA_USAHA)
                .setMessage("Aplikasi sewa mobil dan motor.\nVersi 2.0\n\nCari kendaraan, simpan favorit, pesan, dan pantau status sewa dalam satu aplikasi.")
                .setPositiveButton("Tutup", null)
                .show()
        }
        b.btnKeluar.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Keluar")
                .setMessage("Yakin ingin keluar dari akun ini?")
                .setPositiveButton("Keluar") { _, _ ->
                    Session.clear()
                    startActivity(
                        Intent(requireContext(), LoginActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (!Session.isAdmin) b.tvStat3.text = Favorit.count().toString()
        viewLifecycleOwner.lifecycleScope.launch {
            val r = apiCall { ApiClient.service.pesananList() }
            if (_b == null || r !is Resource.Success) return@launch
            val list = r.data.orEmpty()
            b.tvStat1.text = list.size.toString()
            if (Session.isAdmin) {
                b.tvStat2.text = list.count { it.status == "Menunggu" }.toString()
                b.tvStat3.text = Fmt.rupiahRingkas(list.filter { it.status == "Selesai" }.sumOf { it.totalHarga })
            } else {
                b.tvStat2.text = list.count { it.status in listOf("Menunggu", "Disetujui", "Berjalan") }.toString()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
