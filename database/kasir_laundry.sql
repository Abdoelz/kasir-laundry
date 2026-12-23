-- Database Kasir Laundry untuk Laragon / HeidiSQL (MySQL / MariaDB)
-- Cara pakai di HeidiSQL:
-- 1. Buka Laragon -> klik Start All (pastikan MySQL aktif)
-- 2. Klik tombol Database (HeidiSQL) di Laragon
-- 3. Menu File -> Load SQL file... -> pilih file kasir_laundry.sql ini
-- 4. Tekan F9 (Execute)

CREATE DATABASE IF NOT EXISTS `kasir_laundry`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `kasir_laundry`;

-- Tabel Master Layanan
CREATE TABLE IF NOT EXISTS `layanan` (
  `kode` VARCHAR(20) NOT NULL,
  `nama` VARCHAR(100) NOT NULL,
  `kategori` VARCHAR(30) NOT NULL DEFAULT 'Kiloan',
  `harga` BIGINT NOT NULL DEFAULT 0,
  `satuan` VARCHAR(20) NOT NULL DEFAULT 'kg',
  `estimasi_hari` INT NOT NULL DEFAULT 1,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`kode`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tabel Transaksi / Pesanan
CREATE TABLE IF NOT EXISTS `transaksi` (
  `id_nota` VARCHAR(30) NOT NULL,
  `tanggal_masuk` DATETIME NOT NULL,
  `tanggal_selesai` DATETIME NOT NULL,
  `nama_pelanggan` VARCHAR(120) NOT NULL,
  `no_hp` VARCHAR(30) NOT NULL DEFAULT '',
  `diskon_persen` DOUBLE NOT NULL DEFAULT 0,
  `bayar` BIGINT NOT NULL DEFAULT 0,
  `status_pesanan` ENUM('DITERIMA','DICUCI','SETRIKA','SELESAI','DIAMBIL') NOT NULL DEFAULT 'DITERIMA',
  `status_bayar` ENUM('BELUM_LUNAS','LUNAS') NOT NULL DEFAULT 'BELUM_LUNAS',
  `catatan` TEXT,
  `total` BIGINT NOT NULL DEFAULT 0,
  `created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id_nota`),
  KEY `idx_transaksi_tanggal` (`tanggal_masuk`),
  KEY `idx_transaksi_status` (`status_pesanan`),
  KEY `idx_transaksi_bayar` (`status_bayar`),
  KEY `idx_transaksi_pelanggan` (`nama_pelanggan`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Tabel Detail Item Transaksi
CREATE TABLE IF NOT EXISTS `transaksi_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `id_nota` VARCHAR(30) NOT NULL,
  `kode_layanan` VARCHAR(20) NOT NULL,
  `nama_layanan` VARCHAR(100) NOT NULL,
  `harga_satuan` BIGINT NOT NULL DEFAULT 0,
  `jumlah` DOUBLE NOT NULL DEFAULT 1,
  `satuan` VARCHAR(20) NOT NULL DEFAULT 'kg',
  `subtotal` BIGINT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_item_nota` (`id_nota`),
  KEY `idx_item_layanan` (`kode_layanan`),
  CONSTRAINT `fk_item_transaksi`
    FOREIGN KEY (`id_nota`) REFERENCES `transaksi` (`id_nota`)
    ON DELETE CASCADE
    ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Data Awal Layanan (Default)
INSERT INTO `layanan` (`kode`, `nama`, `kategori`, `harga`, `satuan`, `estimasi_hari`) VALUES
  ('LYN-01', 'Cuci Komplit Reguler', 'Kiloan', 7000, 'kg', 2),
  ('LYN-02', 'Cuci Komplit Express', 'Kiloan', 12000, 'kg', 1),
  ('LYN-03', 'Cuci Kering Lipat', 'Kiloan', 5000, 'kg', 2),
  ('LYN-04', 'Setrika Saja', 'Kiloan', 4000, 'kg', 1),
  ('LYN-05', 'Bed Cover Single', 'Satuan', 20000, 'pcs', 3),
  ('LYN-06', 'Bed Cover Double', 'Satuan', 30000, 'pcs', 3),
  ('LYN-07', 'Jaket / Jas', 'Satuan', 15000, 'pcs', 2),
  ('LYN-08', 'Sepatu', 'Satuan', 25000, 'pasang', 3)
ON DUPLICATE KEY UPDATE
  `nama` = VALUES(`nama`),
  `kategori` = VALUES(`kategori`),
  `harga` = VALUES(`harga`),
  `satuan` = VALUES(`satuan`),
  `estimasi_hari` = VALUES(`estimasi_hari`);

-- Contoh Transaksi Awal (dari data/transaksi.csv)
INSERT IGNORE INTO `transaksi` (`id_nota`, `tanggal_masuk`, `tanggal_selesai`, `nama_pelanggan`, `no_hp`, `diskon_persen`, `bayar`, `status_pesanan`, `status_bayar`, `catatan`, `total`) VALUES
  ('LDR-20261221-001', '2026-12-21 09:38:00', '2026-12-23 09:38:00', 'abdul Rojak', '08565948074', 0.0, 0, 'DITERIMA', 'BELUM_LUNAS', '', 7000);

INSERT INTO `transaksi_item` (`id_nota`, `kode_layanan`, `nama_layanan`, `harga_satuan`, `jumlah`, `satuan`, `subtotal`)
SELECT 'LDR-20261221-001', 'LYN-01', 'Cuci Komplit Reguler', 7000, 1.0, 'kg', 7000
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM `transaksi_item` WHERE `id_nota` = 'LDR-20261221-001' AND `kode_layanan` = 'LYN-01'
);
