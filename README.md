# Aplikasi Kasir Laundry (Java Swing Modern + MySQL Laragon / HeidiSQL)

Aplikasi kasir laundry desktop berbasis **Java Swing + FlatLaf** dengan tampilan modern (sidebar navigasi gelap, kartu membulat, KPI dashboard, badge status berwarna) dan dukungan database **MySQL / MariaDB (Laragon & HeidiSQL)** serta fallback otomatis ke CSV lokal.

## Fitur Utama
- **Tampilan Modern**: sidebar navigasi (`Kasir Baru`, `Data Pesanan`, `Daftar Layanan`, `Laporan`), header bersih dengan jam realtime, status database klik-untuk-atur, kartu KPI, dan badge status berwarna.
- **Database MySQL (Laragon / HeidiSQL)**:
  - Driver JDBC `lib/mysql-connector-j-8.4.0.jar` sudah terpasang.
  - Database `kasir_laundry` dan tabel (`layanan`, `transaksi`, `transaksi_item`) **dibuat otomatis** saat terhubung ke MySQL.
  - Tersedia file SQL siap import di HeidiSQL: `database/kasir_laundry.sql`.
  - Menu **Pengaturan DB** di sidebar untuk mengatur Host, Port, Database, Username, Password, **Test Koneksi**, dan **Migrasi CSV → MySQL**.
  - Jika Laragon/MySQL belum dinyalakan, aplikasi tetap bisa dibuka dengan fallback otomatis ke CSV lokal.
- **Kasir (Transaksi Baru)**: multi-item (dukungan desimal kg), diskon (%), tombol cepat uang (`Pas`, `20rb`, `50rb`, `100rb`), hitung subtotal/diskon/total/kembalian atau sisa tagihan (DP/Belum Lunas).
- **Struk Transaksi**: preview struk modern, simpan `.txt`, dan cetak printer.
- **Data Pesanan**: live search, filter status pesanan & bayar, ubah status (`Diterima → Dicuci → Setrika → Selesai → Diambil`), pelunasan, cetak ulang struk, hapus pesanan.
- **Daftar Layanan & Laporan**: CRUD layanan lengkap serta rekap pendapatan harian & piutang.

## Cara Menghubungkan ke Laragon / HeidiSQL
1. Buka **Laragon** lalu klik **Start All** (pastikan layanan MySQL aktif di port `3306`).
2. *(Opsional)* Klik tombol **Database (HeidiSQL)** di Laragon → `File` → `Load SQL file...` → pilih `database/kasir_laundry.sql` → tekan **F9**.
   - Anda juga bisa langsung menjalankan `run.bat` tanpa import manual karena aplikasi akan membuat database & tabel otomatis serta memigrasikan data CSV awal jika tabel masih kosong.
3. Konfigurasi default di `config/db.properties`:
   - Host: `127.0.0.1`
   - Port: `3306`
   - Database: `kasir_laundry`
   - User: `root`
   - Password: *(kosong)*

## Cara Menjalankan
Klik dua kali `run.bat`, atau jalankan manual di PowerShell:
```powershell
javac -encoding UTF-8 -cp "lib/*" -d out src/id/laundry/model/*.java src/id/laundry/util/*.java src/id/laundry/storage/*.java src/id/laundry/service/*.java src/id/laundry/ui/*.java src/id/laundry/Main.java
java -cp "out;lib/*" id.laundry.Main
```
