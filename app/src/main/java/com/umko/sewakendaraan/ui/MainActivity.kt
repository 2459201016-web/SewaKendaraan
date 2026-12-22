package com.umko.sewakendaraan.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.umko.sewakendaraan.R
import com.umko.sewakendaraan.data.Session
import com.umko.sewakendaraan.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        // Setiap tab punya header sendiri, jadi action bar disembunyikan
        supportActionBar?.hide()

        if (Session.isAdmin) {
            b.bottomNav.menu.findItem(R.id.nav_kendaraan).title = "Kendaraan"
        }

        b.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_kendaraan -> show(KendaraanFragment())
                R.id.nav_pesanan -> show(PesananFragment())
                R.id.nav_profil -> show(ProfilFragment())
            }
            true
        }

        if (savedInstanceState == null) {
            b.bottomNav.selectedItemId = R.id.nav_kendaraan
        }
    }

    /** Dipakai fragment lain untuk berpindah tab. */
    fun pindahKe(menuId: Int) {
        b.bottomNav.selectedItemId = menuId
    }

    private fun show(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.container, fragment)
            .commit()
    }
}
