package com.umko.sewakendaraan.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.umko.sewakendaraan.data.ApiClient
import com.umko.sewakendaraan.data.Resource
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.data.apiCall
import com.umko.sewakendaraan.databinding.ActivityLoginBinding
import com.umko.sewakendaraan.util.toast
import com.umko.sewakendaraan.util.visible
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var b: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Session.isLoggedIn) {
            goMain()
            return
        }
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.btnLogin.setOnClickListener { doLogin() }
        b.tvDaftar.setOnClickListener { startActivity(Intent(this, RegisterActivity::class.java)) }
    }

    private fun doLogin() {
        val email = b.etEmail.text.toString().trim()
        val password = b.etPassword.text.toString()
        b.tilEmail.error = null
        b.tilPassword.error = null

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.error = "Email tidak valid"
            return
        }
        if (password.isEmpty()) {
            b.tilPassword.error = "Kata sandi wajib diisi"
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            when (val r = apiCall { ApiClient.service.login(mapOf("email" to email, "password" to password)) }) {
                is Resource.Success -> {
                    val auth = r.data
                    if (auth != null) {
                        Session.save(auth)
                        goMain()
                    } else {
                        setLoading(false)
                        toast("Respons server tidak valid")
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
        b.btnLogin.isEnabled = !loading
    }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
