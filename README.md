Daily Activities

Aplikasi Android serbaguna untuk kebutuhan harian, dibuat dengan Kotlin. Tampilan bergaya kaca dengan warna burgundy, tema gelap dan terang.

Fitur

Mode	Kegunaan
Tugas Harian	Prioritas, tanggal, detail, tandai selesai
Utang Piutang	Sisa utang dan piutang, bayar cicilan
Pengingat Tagihan	Notifikasi, berulang harian sampai tahunan
Catatan Keuangan	Saldo, grafik pengeluaran bulanan, scan struk
Notes	Mengetik dan menggambar

Setiap mode punya fitur cari, ubah, hapus, dan bagikan. Tersedia juga kunci PIN serta cadangkan dan pulihkan data.

Cara membuat APK

1. Unggah DailyActivities.zip ke repositori ini.
2. Simpan file workflow di .github/workflows/build.yml.
3. Buka tab Actions dan tunggu sampai build berhasil.
4. Unduh DailyActivities-APK di bagian Artifacts, ekstrak, lalu pasang.

Jika build tidak berjalan otomatis, pilih Actions → Build APK → Run workflow.

Persyaratan

• Android 8.0 atau lebih baru

Izin

• Notifikasi: untuk pengingat tagihan.
• Mulai saat HP menyala: untuk memasang ulang pengingat.

Privasi

Data disimpan di HP dan tidak dienkripsi. PIN hanya mengunci tampilan aplikasi. File cadangan berisi data yang bisa dibaca, jadi simpan di tempat aman.

Keterbatasan

• Waktu notifikasi (sekitar pukul 09.00) bisa meleset.
• Hasil scan struk perlu diperiksa ulang.
• Setiap build memakai tanda tangan debug baru, jadi cadangkan data dan hapus versi lama sebelum memasang yang baru.

Developer

Gioo

Lisensi

MIT License © 2026 Gioo
