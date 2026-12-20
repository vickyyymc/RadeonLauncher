package com.israadev.nuxlauncher

/**
 * Tautan yang dipakai di dalam aplikasi. Ubah di sini saja.
 */
object AppLinks {
    /**
     * Tautan dukungan (tombol Buy me a coffee di dialog Tentang).
     * Kalau dikosongkan, tombolnya otomatis disembunyikan.
     */
    const val DONATE_URL = "https://sociabuzz.com/bang_vicky"

    /**
     * Server Discord komunitas (ide, laporan bug, tanya jawab). Ikonnya tampil di dialog Tentang dan
     * membuka tautan di peramban. Tautan undangan ini dibuat tanpa masa berlaku; kalau diganti,
     * cukup ubah di sini. Kalau dikosongkan, ikonnya otomatis disembunyikan.
     */
    const val DISCORD_URL = "https://whatsapp.com/channel/0029VbCaAOfI7BeNrg5u8q1w"

    /** Akun TikTok RadeonLauncher (ikon di dialog Tentang). Kalau dikosongkan, ikonnya otomatis disembunyikan. */
    const val TIKTOK_URL = "https://www.tiktok.com/@v_forvickyy?_r=1&_t=ZS-9CNlRefusTd"

    /**
     * Repo GitHub tempat rilis APK diterbitkan ("pemilik/nama"). Dipakai pengecek pembaruan
     * (core/update/UpdateChecker) untuk membaca daftar Release.
     */
    const val GITHUB_REPO = "vickyyymc/RadeonLauncher"
}
