package com.umko.sewakendaraan.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/** Activity dengan tombol kembali (panah) di action bar. */
abstract class BaseActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
