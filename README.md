# Catatan Uang

Aplikasi Android untuk mencatat keuangan pribadi mahasiswa. Dibuat untuk satu masalah nyata: **tahu ke mana uang pergi, tapi tidak pernah mencatat dan tidak pernah punya batas.**

Berjalan sepenuhnya offline. Semua data tersimpan di HP, tanpa akun, tanpa server, tanpa iklan, dan tanpa izin internet.

> Proyek ini saya bangun untuk dipakai sendiri. Semua angka, kategori, dan aturan hitungnya berasal dari kebiasaan keuangan saya sebagai mahasiswa penerima KIP.

## Screenshot

| Beranda | Catat | Riwayat |
|---|---|---|
| ![Beranda](docs/screenshots/home.png) | ![Catat](docs/screenshots/add.png) | ![Riwayat](docs/screenshots/history.png) |

| Anggaran | Grafik | Tabungan |
|---|---|---|
| ![Anggaran](docs/screenshots/budget.png) | ![Grafik](docs/screenshots/chart.png) | ![Tabungan](docs/screenshots/savings.png) |

## Latar belakang

Uang saku saya Rp50.000 per hari kuliah, ditambah dana KIP sekitar Rp4,8 juta per semester. Pengeluaran rutin saya (rokok, kopi, bensin, makan) hampir selalu lebih besar dari uang saku, dan selisihnya diam-diam diambil dari KIP. Percobaan menabung Rp10.000 per hari juga gagal karena targetnya kaku.

Dari situ rancangan produknya:

- Mencatat harus selesai dalam hitungan detik, kalau tidak kebiasaannya mati di minggu kedua.
- Pengeluaran terbesar harus punya batas sendiri dan peringatan yang tegas.
- Dana KIP harus terlihat sebagai penyangga yang bisa habis, bukan uang bebas.
- Menabung harus fleksibel dan tidak membuat merasa gagal.

## Fitur

**Mencatat**
- Tombol cepat sekali ketuk (nama, nominal, dan kategori bisa diatur, urutannya bisa digeser)
- Form lengkap untuk pengeluaran dan pemasukan, dengan pilihan tanggal dan jam
- Ubah dan hapus transaksi, dengan tombol Batalkan
- Tanda "dibayari teman" yang tidak dihitung ke saldo

**Anggaran dan peringatan**
- Batas per kategori: harian, mingguan, atau bulanan
- Status warna hijau, kuning, dan merah
- Notifikasi lembut di 70% batas dan notifikasi tegas saat batas terlewati, tidak berulang untuk level yang sama

**Uang saku dan KIP**
- Uang saku dihitung otomatis dari jadwal hari kuliah per semester
- Koreksi harian: tidak kuliah, kuliah tambahan, atau nominal berbeda
- Sisa KIP dihitung dari pengeluaran yang melebihi uang masuk tiap hari

**Tabungan fleksibel**
- Menabung dan mengambil kapan saja, berapa saja
- Satu tujuan opsional dengan progres, tanpa target harian

**Riwayat dan grafik**
- Filter per bulan dan per kategori, dengan total keluar dan masuk
- Donat per kategori, batang per hari, perbandingan dengan bulan lalu (periode yang sama), dan tren 6 bulan

**Data dan keamanan**
- Ekspor dan impor cadangan dalam satu file JSON
- Kunci PIN 4 digit, sidik jari, dan opsi menyembunyikan pratinjau di daftar aplikasi terbaru
- Pengingat harian dan pengingat cadangan mingguan

## Teknologi

| Bagian | Yang dipakai |
|---|---|
| Bahasa | Java |
| UI | XML layout, Material Components (Material 3), RecyclerView, ConstraintLayout |
| Database | Room (SQLite) dengan migrasi, saat ini versi 6 |
| Reaktif | LiveData |
| Latar belakang | WorkManager (pengingat), ExecutorService (akses database) |
| Keamanan | AndroidX Biometric, hash SHA-256 dengan salt acak untuk PIN |
| Grafik | Digambar sendiri dengan `Canvas` (donat, batang harian, tren), tanpa library grafik |
| Minimum | Android 9 (API 28) |

## Arsitektur

Tiga lapisan sederhana:

```
ui/    Activity, Fragment, Adapter: menampilkan data dan menerima ketukan
util/  Aturan hitung dan pembantu: DayUtil, KipHelper, BudgetHelper, BackupHelper, Notifier
data/  Room: entity, DAO, AppDatabase
```

Alur data: layar memanggil DAO, hasilnya kembali lewat `LiveData`, dan layar ikut berubah sendiri tanpa kode penyegaran manual. Semua penulisan database berjalan di thread latar belakang.

```
app/src/main/java/com/example/personalfinancialrecords/
├── data/   AppDatabase, entity (Category, TransactionEntity, Budget, Semester, ...), DAO
├── ui/     MainActivity, HomeFragment, HistoryFragment, BudgetFragment, SettingsFragment,
│           AddTransactionActivity, SavingsActivity, ChartActivity, LockActivity, ...
└── util/   DayUtil, KipHelper, BudgetHelper, BackupHelper, Notifier, PinManager, ...
```

### Rancangan database

| Tabel | Isi |
|---|---|
| `categories` | Kategori pengeluaran dan pemasukan (bisa diarsipkan) |
| `transactions` | Pengeluaran dan pemasukan, merujuk ke kategori |
| `budgets` | Satu batas per kategori |
| `semesters` | Tanggal semester, total KIP, uang saku, hari kuliah |
| `day_overrides` | Koreksi harian: tidak kuliah atau kuliah tambahan |
| `savings`, `saving_goals` | Catatan tabungan dan tujuan |
| `quick_templates` | Tombol cepat beserta urutannya |

Nominal disimpan sebagai bilangan bulat rupiah, bukan desimal, supaya hitungan uang tidak meleset.

## Keputusan teknis yang menarik

**Hari keuangan berganti jam 03.00, bukan tengah malam.** Saya sering ngopi lewat tengah malam, dan itu secara logis masih "hari yang sama". Semua perhitungan (batas harian, grafik, KIP) memakai satu kelas `DayUtil` supaya konsisten.

**Sisa KIP dihitung per hari.** Pengeluaran yang melebihi uang masuk hari itu dianggap mengurangi KIP. Hari yang hemat tidak "mengembalikan" KIP ke hari yang boros, sehingga angkanya mencerminkan kebocoran sebenarnya. Pemasukan manual dipakai dulu sebelum KIP berkurang.

**Migrasi database yang menjaga data.** Database sudah berubah enam kali. Setiap perubahan struktur punya migrasi eksplisit, jadi data pemakaian nyata tidak hilang saat fitur baru ditambah.

**Impor cadangan yang aman.** File dibaca dan divalidasi dulu sebelum database disentuh, lalu penggantian data berjalan dalam satu transaksi. Kalau gagal di tengah, data lama tidak berubah. File cadangan versi lama tetap bisa dipulihkan, bagian yang belum ada dibuat dari nilai bawaan.

**Peringatan batas tidak berulang.** Level terakhir tiap kategori diingat per periode, jadi mengetuk tombol cepat berkali-kali tidak membanjiri notifikasi. Kalau transaksi dibatalkan dan levelnya turun, notifikasinya dihapus.

**Layar kunci lewat satu kelas dasar.** Semua layar mewarisi `BaseActivity`, jadi form yang sedang terbuka pun ikut terkunci kalau HP ditinggal lebih dari 30 detik. Layar kunci sendiri sengaja tidak mewarisinya supaya tidak mengunci dirinya sendiri.

**Grafik tanpa library.** Donat dan batang digambar langsung dengan `Canvas`. Lebih sedikit dependensi dan kontrol penuh atas tampilan, dengan biaya kode yang lebih panjang.

## Cara menjalankan

1. Clone repository ini
   ```bash
   git clone https://github.com/<username>/catatan-uang.git
   ```
2. Buka di **Android Studio**, tunggu Gradle sync selesai
3. Jalankan di emulator atau HP dengan Android 9 ke atas

Setelah terpasang, buka **Pengaturan** dan isi semester (total KIP, uang saku, hari kuliah). Kategori dan tombol cepat bawaan sudah tersedia.

## Izin aplikasi

- `POST_NOTIFICATIONS` (Android 13 ke atas) untuk peringatan dan pengingat
- Izin sidik jari dari library biometrik

Tidak ada izin internet, kontak, lokasi, atau penyimpanan. Berkas cadangan dipilih lewat pemilih file bawaan Android.

## Privasi

- Data hanya ada di HP
- `allowBackup` dimatikan, jadi data tidak ikut tersalin otomatis ke akun Google
- Notifikasi memakai versi layar kunci tanpa nominal

## Keterbatasan

- File cadangan **tidak dienkripsi**, jadi simpan di tempat pribadi
- Lupa PIN tidak bisa direset. Jalannya: hapus data aplikasi, lalu impor cadangan
- Pengingat bisa tertunda di HP yang agresif menghemat baterai
- Sisa KIP adalah perkiraan, bergantung pada jadwal hari kuliah dan koreksi yang diisi
- Belum ada pengujian otomatis, pengujian dilakukan manual di HP
- Teks masih tertulis langsung di kode (belum di `strings.xml`), belum ada mode gelap

## Rencana ke depan

- Enkripsi file cadangan dengan kata sandi
- Banyak dompet (tunai, rekening, e-wallet)
- Ekspor laporan ke PDF atau Excel
- Pengujian otomatis untuk aturan hitung (`DayUtil`, `KipHelper`)
- Pindahkan teks ke `strings.xml` dan tambahkan mode gelap
- Sinkronisasi ke server (Laravel) bila suatu saat dipakai lebih dari satu perangkat

## Yang saya pelajari

- Merancang aplikasi dari masalah nyata: wawancara kebutuhan, PRD, user story, lalu fitur wajib dan opsional
- Room: relasi, migrasi bertahap, query dengan JOIN, dan akses database di luar thread utama
- Siklus hidup Android: Fragment, LiveData, WorkManager, notifikasi, dan izin
- Membagi logika (aturan hitung) dari tampilan supaya mudah diubah

## Pembuat

**<Sifaul Rahman>**
Mahasiswa <Sistem Informasi>, <Institut Teknologi Dan Bisnis Tuban>
GitHub: [@<SifaulRahman01>](https://github.com/<username>) · Email: <sifaulrohman01@gmail.com>
