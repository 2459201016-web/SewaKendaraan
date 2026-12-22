package com.umko.sewakendaraan.ui

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.Favorit
import com.umko.sewakendaraan.data.Kendaraan
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.databinding.ItemKendaraanBinding
import com.umko.sewakendaraan.util.Fmt
import com.umko.sewakendaraan.util.loadUrl
import com.umko.sewakendaraan.util.statusColor
import com.umko.sewakendaraan.util.visible

class KendaraanAdapter(
    private val onClick: (Kendaraan) -> Unit,
    private val onFavoritChanged: (Kendaraan, Boolean) -> Unit = { _, _ -> }
) : RecyclerView.Adapter<KendaraanAdapter.VH>() {

    private val items = mutableListOf<Kendaraan>()

    fun submit(list: List<Kendaraan>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    class VH(val b: ItemKendaraanBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemKendaraanBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val k = items[position]
        with(holder.b) {
            tvNama.text = "${k.merek} ${k.nama}"
            tvInfo.text = k.plat
            tvJenis.text = k.jenis.uppercase()
            tvTransmisi.text = k.transmisi
            tvKapasitas.text = "${k.kapasitas} orang"
            tvTahun.text = k.tahun.toString()
            tvHarga.text = "${Fmt.rupiah(k.hargaPerHari)} / hari"
            tvStatus.text = k.status
            tvStatus.backgroundTintList = ColorStateList.valueOf(statusColor(k.status))
            ivFoto.loadUrl(k.gambarUrl, k.jenis)
            root.setOnClickListener { onClick(k) }

            // Tombol favorit hanya untuk pelanggan
            btnFavorit.visible(!Session.isAdmin)
            btnFavorit.setImageResource(if (Favorit.isFavorit(k.id)) R.drawable.ic_heart_filled else R.drawable.ic_heart)
            btnFavorit.setOnClickListener {
                val jadi = Favorit.toggle(k.id)
                btnFavorit.setImageResource(if (jadi) R.drawable.ic_heart_filled else R.drawable.ic_heart)
                onFavoritChanged(k, jadi)
            }
            tvAksi.text = if (Session.isAdmin) "Kelola" else if (k.status == "Tersedia") "Sewa" else "Lihat"
        }
    }
}
