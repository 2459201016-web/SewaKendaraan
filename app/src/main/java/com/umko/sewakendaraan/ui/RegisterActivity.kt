package com.umko.sewakendaraan.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.lifecycle.lifecycleScope
import com.umko.sewakendaraan.data.ApiClient
import com.umko.sewakendaraan.data.Resource
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.data.apiCall
import com.umko.sewakendaraan.databinding.ActivityRegisterBinding
import com.umko.sewakendaraan.util.toast
import com.umko.sewakendaraan.util.visible
import kotlinx.coroutines.launch

class RegisterActivity : BaseActivity() {
    private lateinit var b: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(b.root)
        b.btnDaftar.setOnClickListener { doRegister() }
    }

    private fun doRegister() {
        val nama = b.etNama.text.toString().trim()
        val email = b.etEmail.text.toString().trim()
        val hp = b.etHp.text.toString().trim()
        val pw = b.etPassword.text.toString()
        val konfirmasi = b.etKonfirmasi.text.toString()

        listOf(b.tilNama, b.tilEmail, b.tilHp, b.tilPassword, b.tilKonfirmasi).forEach { it.error = null }

        when {
            nama.isEmpty() -> { b.tilNama.error = "Nama wajib diisi"; return }
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> { b.tilEmail.error = "Email tidak valid"; return }
            hp.length < 9 -> { b.tilHp.error = "No. HP tidak valid"; return }
            pw.length < 6 -> { b.tilPassword.error = "Minimal 6 karakter"; return }
            pw != konfirmasi -> { b.tilKonfirmasi.error = "Kata sandi tidak sama"; return }
        }

        setLoading(true)
        lifecycleScope.launch {
            val body = mapOf("nama" to nama, "email" to email, "no_hp" to hp, "password" to pw)
            when (val r = apiCall { ApiClient.service.register(body) }) {
                is Resource.Success -> {
                    val auth = r.data
                    if (auth != null) {
                        Session.save(auth)
                        toast("Akun berhasil dibuat")
                        startActivity(
                            Intent(this@RegisterActivity, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    } else {
                        setLoading(false)
                    }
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
        b.btnDaftar.isEnabled = !loading
    }
}
