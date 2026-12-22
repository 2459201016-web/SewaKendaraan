package com.umko.sewakendaraan.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.umko.sewakendaraan.data.Pesanan
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.databinding.ItemPesananBinding
import com.umko.sewakendaraan.util.Fmt
import com.umko.sewakendaraan.util.loadUrl
import com.umko.sewakendaraan.util.statusColor
import com.umko.sewakendaraan.util.visible

class PesananAdapter(
    private val onClick: (Pesanan) -> Unit
) : RecyclerView.Adapter<PesananAdapter.VH>() {

    private val items = mutableListOf<Pesanan>()

    fun submit(list: List<Pesanan>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class VH(val b: ItemPesananBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemPesananBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val p = items[position]
        with(holder.b) {
            tvKendaraan.text = p.namaKendaraan
            tvPlat.text = "Pesanan #${p.id}  \u2022  ${p.plat}"
            ivFoto.loadUrl(p.gambarUrl)
            vStrip.setBackgroundColor(statusColor(p.status))
            tvStatus.text = p.status
            tvStatus.backgroundTintList = ColorStateList.valueOf(statusColor(p.status))
            tvPelanggan.visible(Session.isAdmin)
            tvPelanggan.text = p.namaPelanggan ?: "-"
            tvTanggal.text = "${Fmt.tanggal(p.tglMulai)} - ${Fmt.tanggal(p.tglSelesai)} (${p.jumlahHari} hari)"
            tvTotal.text = Fmt.rupiah(p.totalHarga)
            root.setOnClickListener { onClick(p) }
        }
    }
}
