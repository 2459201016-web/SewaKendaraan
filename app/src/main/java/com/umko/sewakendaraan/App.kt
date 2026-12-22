package com.umko.sewakendaraan

import android.app.Application
import com.umko.sewakendaraan.data.Favorit
import com.umko.sewakendaraan.data.Session

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Session.init(this)
        Favorit.init(this)
    }
}
