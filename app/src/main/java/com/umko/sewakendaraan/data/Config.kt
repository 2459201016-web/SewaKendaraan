package com.umko.sewakendaraan.data

object Config {
    /**
     * Alamat folder sewa_api di server XAMPP.
     * - Emulator Android Studio : http://10.0.2.2/sewa_api/
     * - HP asli (satu WiFi)     : http://IP_LAPTOP/sewa_api/   (contoh 192.168.1.10)
     * Wajib diakhiri tanda "/".
     */
    const val BASE_URL = "http://10.27.150.25/sewa_api/"

    /** Nomor WhatsApp admin rental (format internasional tanpa tanda +). Ganti sesuai nomor asli. */
    const val ADMIN_WA = "6281234567890"

    const val NAMA_USAHA = "Sewa Kendaraan"
}
