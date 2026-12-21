# Aplikasi Kasir Laundry (Java Swing)

Aplikasi kasir laundry desktop berbasis Java Swing (tanpa dependency eksternal / database server), mendukung penyimpanan otomatis ke file CSV lokal.

## Fitur
- Kasir (Transaksi Baru): input pelanggan, no HP, catatan, multi-item layanan (dukung desimal kg seperti 2.5 atau 2,5), diskon (%), tombol cepat uang pas/50rb/100rb, hitung subtotal/diskon/total/kembalian atau sisa tagihan (DP/Belum Lunas).
- Struk Transaksi: preview struk rapi, simpan ke file `.txt` (folder `struk/`), dan cetak ke printer.
- Data Pesanan: pencarian nota/nama/no HP, filter status pesanan & status bayar, ubah status (Diterima -> Dicuci -> Setrika -> Selesai -> Diambil), input/pelunasan pembayaran, cetak ulang struk, hapus pesanan.
- Daftar Layanan: tambah, ubah, dan hapus jenis layanan, harga, satuan, dan estimasi hari (sudah termasuk 8 layanan default).
- Laporan: ringkasan transaksi hari ini, uang masuk hari ini, total transaksi, total uang masuk, total piutang belum lunas, pesanan aktif, serta tabel rekap harian.

## Struktur Proyek
- `src/id/laundry/Main.java` — titik masuk aplikasi
- `src/id/laundry/model/` — model data (ServiceItem, OrderItem, LaundryOrder, OrderStatus, PaymentStatus)
- `src/id/laundry/storage/CsvStorage.java` — baca/tulis CSV aman (UTF-8, escaping koma/kutip)
- `src/id/laundry/service/LaundryService.java` — logika bisnis, struk, dan laporan
- `src/id/laundry/ui/` — tampilan Swing (MainFrame, ReceiptDialog)
- `src/id/laundry/util/FormatUtil.java` — format Rupiah & parsing angka
- `data/` — dibuat otomatis saat aplikasi dijalankan (`layanan.csv`, `transaksi.csv`, `transaksi_item.csv`)
- `struk/` — hasil ekspor struk `.txt`

## Cara Menjalankan
Cara cepat (Windows): klik dua kali `run.bat`.

Manual lewat terminal (PowerShell / CMD / Git Bash):
```
javac -encoding UTF-8 -d out src/id/laundry/model/*.java src/id/laundry/util/*.java src/id/laundry/storage/*.java src/id/laundry/service/*.java src/id/laundry/ui/*.java src/id/laundry/Main.java
java -cp out id.laundry.Main
```

## Kustomisasi Nama Toko
Ubah konstanta `STORE_NAME`, `STORE_ADDRESS`, dan `STORE_PHONE` di `src/id/laundry/service/LaundryService.java`.
