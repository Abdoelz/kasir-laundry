package id.laundry.storage;

import id.laundry.model.LaundryOrder;
import id.laundry.model.OrderItem;
import id.laundry.model.OrderStatus;
import id.laundry.model.PaymentStatus;
import id.laundry.model.ServiceItem;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MySqlStorage implements StorageRepository {
    private final DatabaseConfig config;

    public MySqlStorage(DatabaseConfig config) {
        this.config = config;
    }

    public static void ensureDriverLoaded() throws IOException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            throw new IOException("Driver MySQL (mysql-connector-j) tidak ditemukan di folder lib/.", ex);
        }
    }

    public static String testConnection(DatabaseConfig cfg) {
        try {
            ensureDriverLoaded();
            try (Connection conn = DriverManager.getConnection(
                    cfg.getServerJdbcUrl(), cfg.getUser(), cfg.getPassword())) {
                String dbInfo = conn.getMetaData().getDatabaseProductName() + " "
                        + conn.getMetaData().getDatabaseProductVersion();
                return "Berhasil terhubung ke " + dbInfo + " (" + cfg.getHost() + ":" + cfg.getPort() + ")";
            }
        } catch (IOException | SQLException ex) {
            throw new RuntimeException(friendlyError(ex), ex);
        }
    }

    public void initializeSchema() throws IOException {
        ensureDriverLoaded();
        String safeDbName = sanitizeIdentifier(config.getDatabase());
        try (Connection serverConn = DriverManager.getConnection(
                config.getServerJdbcUrl(), config.getUser(), config.getPassword());
             Statement st = serverConn.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + safeDbName + "` "
                    + "CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        } catch (SQLException ex) {
            throw new IOException(friendlyError(ex), ex);
        }

        try (Connection conn = openConnection();
             Statement st = conn.createStatement()) {
            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS `layanan` ("
                            + "`kode` VARCHAR(20) NOT NULL,"
                            + "`nama` VARCHAR(100) NOT NULL,"
                            + "`kategori` VARCHAR(30) NOT NULL DEFAULT 'Kiloan',"
                            + "`harga` BIGINT NOT NULL DEFAULT 0,"
                            + "`satuan` VARCHAR(20) NOT NULL DEFAULT 'kg',"
                            + "`estimasi_hari` INT NOT NULL DEFAULT 1,"
                            + "`created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                            + "`updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,"
                            + "PRIMARY KEY (`kode`)"
                            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
            );

            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS `transaksi` ("
                            + "`id_nota` VARCHAR(30) NOT NULL,"
                            + "`tanggal_masuk` DATETIME NOT NULL,"
                            + "`tanggal_selesai` DATETIME NOT NULL,"
                            + "`nama_pelanggan` VARCHAR(120) NOT NULL,"
                            + "`no_hp` VARCHAR(30) NOT NULL DEFAULT '',"
                            + "`diskon_persen` DOUBLE NOT NULL DEFAULT 0,"
                            + "`bayar` BIGINT NOT NULL DEFAULT 0,"
                            + "`status_pesanan` ENUM('DITERIMA','DICUCI','SETRIKA','SELESAI','DIAMBIL') NOT NULL DEFAULT 'DITERIMA',"
                            + "`status_bayar` ENUM('BELUM_LUNAS','LUNAS') NOT NULL DEFAULT 'BELUM_LUNAS',"
                            + "`catatan` TEXT,"
                            + "`total` BIGINT NOT NULL DEFAULT 0,"
                            + "`created_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                            + "`updated_at` TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,"
                            + "PRIMARY KEY (`id_nota`),"
                            + "KEY `idx_transaksi_tanggal` (`tanggal_masuk`),"
                            + "KEY `idx_transaksi_status` (`status_pesanan`),"
                            + "KEY `idx_transaksi_bayar` (`status_bayar`),"
                            + "KEY `idx_transaksi_pelanggan` (`nama_pelanggan`)"
                            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
            );

            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS `transaksi_item` ("
                            + "`id` BIGINT NOT NULL AUTO_INCREMENT,"
                            + "`id_nota` VARCHAR(30) NOT NULL,"
                            + "`kode_layanan` VARCHAR(20) NOT NULL,"
                            + "`nama_layanan` VARCHAR(100) NOT NULL,"
                            + "`harga_satuan` BIGINT NOT NULL DEFAULT 0,"
                            + "`jumlah` DOUBLE NOT NULL DEFAULT 1,"
                            + "`satuan` VARCHAR(20) NOT NULL DEFAULT 'kg',"
                            + "`subtotal` BIGINT NOT NULL DEFAULT 0,"
                            + "PRIMARY KEY (`id`),"
                            + "KEY `idx_item_nota` (`id_nota`),"
                            + "KEY `idx_item_layanan` (`kode_layanan`),"
                            + "CONSTRAINT `fk_item_transaksi` FOREIGN KEY (`id_nota`) "
                            + "REFERENCES `transaksi` (`id_nota`) ON DELETE CASCADE ON UPDATE CASCADE"
                            + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
            );
        } catch (SQLException ex) {
            throw new IOException(friendlyError(ex), ex);
        }
    }

    private Connection openConnection() throws SQLException, IOException {
        ensureDriverLoaded();
        DriverManager.setLoginTimeout(4);
        return DriverManager.getConnection(
                config.getDatabaseJdbcUrl(), config.getUser(), config.getPassword());
    }

    @Override
    public List<ServiceItem> loadServices() throws IOException {
        List<ServiceItem> result = new ArrayList<>();
        String sql = "SELECT kode, nama, kategori, harga, satuan, estimasi_hari FROM layanan ORDER BY kode ASC";
        try (Connection conn = openConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new ServiceItem(
                        rs.getString("kode"),
                        rs.getString("nama"),
                        rs.getString("kategori"),
                        rs.getLong("harga"),
                        rs.getString("satuan"),
                        rs.getInt("estimasi_hari")
                ));
            }
        } catch (SQLException ex) {
            throw new IOException("Gagal membaca layanan dari MySQL: " + friendlyError(ex), ex);
        }
        return result;
    }

    @Override
    public void saveServices(List<ServiceItem> services) throws IOException {
        String deleteSql = "DELETE FROM layanan";
        String insertSql = "INSERT INTO layanan (kode, nama, kategori, harga, satuan, estimasi_hari) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(deleteSql);
                }
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    for (ServiceItem s : services) {
                        ps.setString(1, s.getKode());
                        ps.setString(2, s.getNama());
                        ps.setString(3, s.getKategori());
                        ps.setLong(4, s.getHarga());
                        ps.setString(5, s.getSatuan());
                        ps.setInt(6, s.getEstimasiHari());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IOException("Gagal menyimpan layanan ke MySQL: " + friendlyError(ex), ex);
        }
    }

    @Override
    public List<LaundryOrder> loadOrders() throws IOException {
        Map<String, List<OrderItem>> itemsByNota = new HashMap<>();
        String itemSql = "SELECT id_nota, kode_layanan, nama_layanan, harga_satuan, jumlah, satuan "
                + "FROM transaksi_item ORDER BY id ASC";
        String orderSql = "SELECT id_nota, tanggal_masuk, tanggal_selesai, nama_pelanggan, no_hp, "
                + "diskon_persen, bayar, status_pesanan, status_bayar, catatan "
                + "FROM transaksi ORDER BY tanggal_masuk DESC, id_nota DESC";

        try (Connection conn = openConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(itemSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String idNota = rs.getString("id_nota");
                    OrderItem item = new OrderItem(
                            rs.getString("kode_layanan"),
                            rs.getString("nama_layanan"),
                            rs.getLong("harga_satuan"),
                            rs.getDouble("jumlah"),
                            rs.getString("satuan")
                    );
                    itemsByNota.computeIfAbsent(idNota, k -> new ArrayList<>()).add(item);
                }
            }

            List<LaundryOrder> orders = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(orderSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String idNota = rs.getString("id_nota");
                    Timestamp tsMasuk = rs.getTimestamp("tanggal_masuk");
                    Timestamp tsSelesai = rs.getTimestamp("tanggal_selesai");
                    LocalDateTime masuk = tsMasuk != null ? tsMasuk.toLocalDateTime() : LocalDateTime.now();
                    LocalDateTime selesai = tsSelesai != null ? tsSelesai.toLocalDateTime() : masuk;
                    String catatan = rs.getString("catatan");
                    orders.add(new LaundryOrder(
                            idNota,
                            masuk,
                            selesai,
                            rs.getString("nama_pelanggan"),
                            rs.getString("no_hp") == null ? "" : rs.getString("no_hp"),
                            itemsByNota.getOrDefault(idNota, new ArrayList<>()),
                            rs.getDouble("diskon_persen"),
                            rs.getLong("bayar"),
                            OrderStatus.fromString(rs.getString("status_pesanan")),
                            PaymentStatus.fromString(rs.getString("status_bayar")),
                            catatan == null ? "" : catatan
                    ));
                }
            }
            return orders;
        } catch (SQLException ex) {
            throw new IOException("Gagal membaca transaksi dari MySQL: " + friendlyError(ex), ex);
        }
    }

    @Override
    public void saveOrders(List<LaundryOrder> orders) throws IOException {
        String deleteItems = "DELETE FROM transaksi_item";
        String deleteOrders = "DELETE FROM transaksi";
        String insertOrder = "INSERT INTO transaksi "
                + "(id_nota, tanggal_masuk, tanggal_selesai, nama_pelanggan, no_hp, diskon_persen, bayar, "
                + "status_pesanan, status_bayar, catatan, total) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        String insertItem = "INSERT INTO transaksi_item "
                + "(id_nota, kode_layanan, nama_layanan, harga_satuan, jumlah, satuan, subtotal) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = openConnection()) {
            conn.setAutoCommit(false);
            try {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(deleteItems);
                    st.executeUpdate(deleteOrders);
                }
                try (PreparedStatement psOrder = conn.prepareStatement(insertOrder);
                     PreparedStatement psItem = conn.prepareStatement(insertItem)) {
                    for (LaundryOrder o : orders) {
                        psOrder.setString(1, o.getIdNota());
                        psOrder.setTimestamp(2, Timestamp.valueOf(o.getTanggalMasuk()));
                        psOrder.setTimestamp(3, Timestamp.valueOf(o.getTanggalSelesai()));
                        psOrder.setString(4, o.getNamaPelanggan());
                        psOrder.setString(5, o.getNoHp());
                        psOrder.setDouble(6, o.getDiskonPersen());
                        psOrder.setLong(7, o.getBayar());
                        psOrder.setString(8, o.getStatusPesanan().name());
                        psOrder.setString(9, o.getStatusBayar().name());
                        psOrder.setString(10, o.getCatatan());
                        psOrder.setLong(11, o.getTotal());
                        psOrder.addBatch();

                        for (OrderItem it : o.getItems()) {
                            psItem.setString(1, o.getIdNota());
                            psItem.setString(2, it.getServiceKode());
                            psItem.setString(3, it.getServiceNama());
                            psItem.setLong(4, it.getHargaSatuan());
                            psItem.setDouble(5, it.getJumlah());
                            psItem.setString(6, it.getSatuan());
                            psItem.setLong(7, it.getSubtotal());
                            psItem.addBatch();
                        }
                    }
                    psOrder.executeBatch();
                    psItem.executeBatch();
                }
                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IOException("Gagal menyimpan transaksi ke MySQL: " + friendlyError(ex), ex);
        }
    }

    @Override
    public boolean isMySql() {
        return true;
    }

    @Override
    public String getStatusLabel() {
        return "MySQL Aktif";
    }

    @Override
    public String getLocationDescription() {
        return "MySQL " + config.getHost() + ":" + config.getPort() + "/" + config.getDatabase() + " (Laragon / HeidiSQL)";
    }

    private static String sanitizeIdentifier(String name) {
        String cleaned = name.replaceAll("[^a-zA-Z0-9_]", "");
        return cleaned.isEmpty() ? "kasir_laundry" : cleaned;
    }

    private static String friendlyError(Exception ex) {
        String msg = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        String lower = msg.toLowerCase();
        if (lower.contains("communications link failure") || lower.contains("connection refused")) {
            return "Tidak dapat terhubung ke MySQL. Pastikan Laragon / MySQL sudah dijalankan (Start All).";
        }
        if (lower.contains("access denied")) {
            return "Username atau password MySQL salah. Periksa Pengaturan Database.";
        }
        return msg;
    }
}
