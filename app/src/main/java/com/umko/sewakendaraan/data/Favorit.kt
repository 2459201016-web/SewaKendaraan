package com.umko.sewakendaraan.data

import android.content.Context
import android.content.SharedPreferences

/** Daftar kendaraan favorit, disimpan di perangkat per akun. */
object Favorit {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences("favorit", Context.MODE_PRIVATE)
    }

    private fun key() = "ids_${Session.id}"

    fun ids(): Set<Int> =
        prefs.getStringSet(key(), emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()

    fun isFavorit(id: Int) = ids().contains(id)

    fun count() = ids().size

    /** Mengembalikan true jika sekarang menjadi favorit. */
    fun toggle(id: Int): Boolean {
        val now = ids().toMutableSet()
        val jadi = if (now.contains(id)) { now.remove(id); false } else { now.add(id); true }
        prefs.edit().putStringSet(key(), now.map { it.toString() }.toSet()).apply()
        return jadi
    }
}
