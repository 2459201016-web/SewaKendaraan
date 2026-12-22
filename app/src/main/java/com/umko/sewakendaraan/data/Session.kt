package com.umko.sewakendaraan.data

import android.content.Context
import android.content.SharedPreferences

/** Menyimpan token dan data pengguna yang sedang login. */
object Session {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)
    }

    fun save(auth: AuthData) {
        prefs.edit()
            .putString("token", auth.token)
            .putInt("id", auth.user.id)
            .putString("nama", auth.user.nama)
            .putString("email", auth.user.email)
            .putString("no_hp", auth.user.noHp)
            .putString("role", auth.user.role)
            .apply()
    }

    fun clear() = prefs.edit().clear().apply()

    val id: Int get() = prefs.getInt("id", 0)
    val token: String? get() = prefs.getString("token", null)
    val nama: String get() = prefs.getString("nama", "") ?: ""
    val email: String get() = prefs.getString("email", "") ?: ""
    val noHp: String get() = prefs.getString("no_hp", "") ?: ""
    val role: String get() = prefs.getString("role", "pelanggan") ?: "pelanggan"
    val isLoggedIn: Boolean get() = !token.isNullOrEmpty()
    val isAdmin: Boolean get() = role == "admin"
}
