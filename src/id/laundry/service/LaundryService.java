package id.laundry.service;

import id.laundry.model.LaundryOrder;
import id.laundry.model.OrderItem;
import id.laundry.model.OrderStatus;
import id.laundry.model.PaymentStatus;
import id.laundry.model.ServiceItem;
import id.laundry.storage.CsvStorage;
import id.laundry.storage.DatabaseConfig;
import id.laundry.storage.MySqlStorage;
import id.laundry.storage.StorageRepository;
import id.laundry.util.FormatUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class LaundryService {
    public static final String STORE_NAME = "BERSIH WANGI LAUNDRY";
    public static final String STORE_ADDRESS = "Jl. Merdeka No. 12, Tasikmalaya";
    public static final String STORE_PHONE = "Telp/WA: 0812-3456-7890";

    private final Path baseDir;
    private DatabaseConfig dbConfig;
    private StorageRepository storage;
    private String lastStorageNotice = "";
    private final List<ServiceItem> services = new ArrayList<>();
    private final List<LaundryOrder> orders = new ArrayList<>();

    public LaundryService(Path baseDir) throws IOException {
        this.baseDir = baseDir;
        this.dbConfig = DatabaseConfig.load(baseDir);
        initStorage(this.dbConfig, true);
        load();
    }

    public LaundryService(Path baseDir, StorageRepository customStorage) throws IOException {
        this.baseDir = baseDir;
        this.dbConfig = DatabaseConfig.load(baseDir);
        this.storage = customStorage;
        load();
    }

    private void initStorage(DatabaseConfig cfg, boolean allowFallback) throws IOException {
        this.lastStorageNotice = "";
        if (cfg.isMySqlMode()) {
            try {
                MySqlStorage mysql = new MySqlStorage(cfg);
                mysql.initializeSchema();
                this.storage = mysql;
                // Auto-import CSV data on very first MySQL connection if database is empty
                autoSeedMySqlFromCsvIfEmpty(mysql);
                return;
            } catch (IOException ex) {
                if (!allowFallback) {
                    throw ex;
                }
                this.lastStorageNotice = ex.getMessage() + " Sementara menggunakan penyimpanan CSV lokal.";
                this.storage = new CsvStorage(baseDir);
                return;
            }
        }
        this.storage = new CsvStorage(baseDir);
    }

    private void autoSeedMySqlFromCsvIfEmpty(MySqlStorage mysql) throws IOException {
        List<ServiceItem> existingServices = mysql.loadServices();
        List<LaundryOrder> existingOrders = mysql.loadOrders();
        if (!existingServices.isEmpty() || !existingOrders.isEmpty()) {
            return;
        }
        CsvStorage csv = new CsvStorage(baseDir);
        List<ServiceItem> csvServices = csv.loadServices();
        List<LaundryOrder> csvOrders = csv.loadOrders();
        if (!csvServices.isEmpty()) {
            mysql.saveServices(csvServices);
        }
        if (!csvOrders.isEmpty()) {
            mysql.saveOrders(csvOrders);
        }
    }

    public DatabaseConfig getDatabaseConfig() {
        return dbConfig;
    }

    public boolean isUsingMySql() {
        return storage != null && storage.isMySql();
    }

    public String getStorageStatusLabel() {
        return storage == null ? "Offline" : storage.getStatusLabel();
    }

    public String getStorageLocation() {
        return storage == null ? "-" : storage.getLocationDescription();
    }

    public String getLastStorageNotice() {
        return lastStorageNotice;
    }

    public void applyDatabaseConfig(DatabaseConfig newConfig) throws IOException {
        initStorage(newConfig, false);
        newConfig.save(baseDir);
        this.dbConfig = newConfig;
        load();
    }

    public String migrateCsvToMySql(DatabaseConfig targetConfig) throws IOException {
        CsvStorage csv = new CsvStorage(baseDir);
        List<ServiceItem> csvServices = csv.loadServices();
        List<LaundryOrder> csvOrders = csv.loadOrders();

        MySqlStorage mysql = new MySqlStorage(targetConfig);
        mysql.initializeSchema();

        if (!csvServices.isEmpty()) {
            mysql.saveServices(csvServices);
        } else {
            // Ensure defaults exist if CSV had none
            List<ServiceItem> defaults = new ArrayList<>();
            defaults.add(new ServiceItem("LYN-01", "Cuci Komplit Reguler", "Kiloan", 7000, "kg", 2));
            defaults.add(new ServiceItem("LYN-02", "Cuci Komplit Express", "Kiloan", 12000, "kg", 1));
            defaults.add(new ServiceItem("LYN-03", "Cuci Kering Lipat", "Kiloan", 5000, "kg", 2));
            defaults.add(new ServiceItem("LYN-04", "Setrika Saja", "Kiloan", 4000, "kg", 1));
            defaults.add(new ServiceItem("LYN-05", "Bed Cover Single", "Satuan", 20000, "pcs", 3));
            defaults.add(new ServiceItem("LYN-06", "Bed Cover Double", "Satuan", 30000, "pcs", 3));
            defaults.add(new ServiceItem("LYN-07", "Jaket / Jas", "Satuan", 15000, "pcs", 2));
            defaults.add(new ServiceItem("LYN-08", "Sepatu", "Satuan", 25000, "pasang", 3));
            mysql.saveServices(defaults);
            csvServices = defaults;
        }
        if (!csvOrders.isEmpty()) {
            mysql.saveOrders(csvOrders);
        }

        targetConfig.setMode("mysql");
        targetConfig.save(baseDir);
        this.dbConfig = targetConfig;
        this.storage = mysql;
        this.lastStorageNotice = "";
        load();
        return "Migrasi berhasil: " + csvServices.size() + " layanan dan " + csvOrders.size() + " transaksi dipindahkan ke MySQL.";
    }

    public Path getBaseDir() {
        return baseDir;
    }

    private void load() throws IOException {
        services.clear();
        services.addAll(storage.loadServices());
        if (services.isEmpty()) {
            seedDefaultServices();
            storage.saveServices(services);
        }
        orders.clear();
        orders.addAll(storage.loadOrders());
        sortOrdersNewestFirst();
    }

    private void seedDefaultServices() {
        services.add(new ServiceItem("LYN-01", "Cuci Komplit Reguler", "Kiloan", 7000, "kg", 2));
        services.add(new ServiceItem("LYN-02", "Cuci Komplit Express", "Kiloan", 12000, "kg", 1));
        services.add(new ServiceItem("LYN-03", "Cuci Kering Lipat", "Kiloan", 5000, "kg", 2));
        services.add(new ServiceItem("LYN-04", "Setrika Saja", "Kiloan", 4000, "kg", 1));
        services.add(new ServiceItem("LYN-05", "Bed Cover Single", "Satuan", 20000, "pcs", 3));
        services.add(new ServiceItem("LYN-06", "Bed Cover Double", "Satuan", 30000, "pcs", 3));
        services.add(new ServiceItem("LYN-07", "Jaket / Jas", "Satuan", 15000, "pcs", 2));
        services.add(new ServiceItem("LYN-08", "Sepatu", "Satuan", 25000, "pasang", 3));
    }

    private void sortOrdersNewestFirst() {
        orders.sort(Comparator.comparing(LaundryOrder::getTanggalMasuk).reversed()
                .thenComparing(LaundryOrder::getIdNota, Comparator.reverseOrder()));
    }

    // ---- Layanan ----
    public List<ServiceItem> getServices() {
        return new ArrayList<>(services);
    }

    public Optional<ServiceItem> findServiceByCode(String kode) {
        return services.stream().filter(s -> s.getKode().equalsIgnoreCase(kode.trim())).findFirst();
    }

    public ServiceItem addService(String kode, String nama, String kategori, long harga, String satuan, int estimasiHari) throws IOException {
        validateServiceInput(kode, nama, harga, satuan, estimasiHari);
        if (findServiceByCode(kode).isPresent()) {
            throw new IllegalArgumentException("Kode layanan '" + kode + "' sudah terdaftar.");
        }
        ServiceItem item = new ServiceItem(kode, nama, kategori, harga, satuan, estimasiHari);
        services.add(item);
        storage.saveServices(services);
        return item;
    }

    public void updateService(String oldKode, String nama, String kategori, long harga, String satuan, int estimasiHari) throws IOException {
        validateServiceInput(oldKode, nama, harga, satuan, estimasiHari);
        ServiceItem existing = findServiceByCode(oldKode)
                .orElseThrow(() -> new IllegalArgumentException("Layanan tidak ditemukan: " + oldKode));
        existing.setNama(nama);
        existing.setKategori(kategori);
        existing.setHarga(harga);
        existing.setSatuan(satuan);
        existing.setEstimasiHari(estimasiHari);
        storage.saveServices(services);
    }

    public void deleteService(String kode) throws IOException {
        boolean removed = services.removeIf(s -> s.getKode().equalsIgnoreCase(kode.trim()));
        if (!removed) {
            throw new IllegalArgumentException("Layanan tidak ditemukan: " + kode);
        }
        storage.saveServices(services);
    }

    private void validateServiceInput(String kode, String nama, long harga, String satuan, int estimasiHari) {
        if (kode == null || kode.trim().isEmpty()) {
            throw new IllegalArgumentException("Kode layanan wajib diisi.");
        }
        if (nama == null || nama.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama layanan wajib diisi.");
        }
        if (harga < 0) {
            throw new IllegalArgumentException("Harga tidak boleh negatif.");
        }
        if (satuan == null || satuan.trim().isEmpty()) {
            throw new IllegalArgumentException("Satuan wajib diisi.");
        }
        if (estimasiHari < 0) {
            throw new IllegalArgumentException("Estimasi hari tidak boleh negatif.");
        }
    }

    // ---- Transaksi ----
    public List<LaundryOrder> getOrders() {
        return new ArrayList<>(orders);
    }

    public List<LaundryOrder> searchOrders(String keyword, OrderStatus filterStatus, PaymentStatus filterPayment) {
        String kw = keyword == null ? "" : keyword.trim().toLowerCase();
        return orders.stream()
                .filter(o -> filterStatus == null || o.getStatusPesanan() == filterStatus)
                .filter(o -> filterPayment == null || o.getStatusBayar() == filterPayment)
                .filter(o -> kw.isEmpty()
                        || o.getIdNota().toLowerCase().contains(kw)
                        || o.getNamaPelanggan().toLowerCase().contains(kw)
                        || o.getNoHp().toLowerCase().contains(kw))
                .collect(Collectors.toList());
    }

    public Optional<LaundryOrder> findOrderById(String idNota) {
        return orders.stream().filter(o -> o.getIdNota().equalsIgnoreCase(idNota.trim())).findFirst();
    }

    public String generateNotaId(LocalDate date) {
        String prefix = "LDR-" + date.format(FormatUtil.ISO_DATE_FMT) + "-";
        int maxSeq = 0;
        for (LaundryOrder o : orders) {
            if (o.getIdNota().startsWith(prefix)) {
                String suffix = o.getIdNota().substring(prefix.length());
                try {
                    int seq = Integer.parseInt(suffix);
                    if (seq > maxSeq) maxSeq = seq;
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return prefix + String.format("%03d", maxSeq + 1);
    }

    public LaundryOrder createOrder(
            String namaPelanggan,
            String noHp,
            List<OrderItem> items,
            double diskonPersen,
            long bayar,
            String catatan
    ) throws IOException {
        if (namaPelanggan == null || namaPelanggan.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama pelanggan wajib diisi.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Keranjang layanan masih kosong.");
        }
        if (diskonPersen < 0 || diskonPersen > 100) {
            throw new IllegalArgumentException("Diskon harus di antara 0% sampai 100%.");
        }
        if (bayar < 0) {
            throw new IllegalArgumentException("Nominal bayar tidak boleh negatif.");
        }

        LocalDateTime now = LocalDateTime.now().withSecond(0).withNano(0);
        int maxEstimasiHari = 0;
        for (OrderItem item : items) {
            Optional<ServiceItem> svc = findServiceByCode(item.getServiceKode());
            if (svc.isPresent() && svc.get().getEstimasiHari() > maxEstimasiHari) {
                maxEstimasiHari = svc.get().getEstimasiHari();
            }
        }
        LocalDateTime estimasiSelesai = now.plusDays(maxEstimasiHari);
        String idNota = generateNotaId(now.toLocalDate());

        LaundryOrder order = new LaundryOrder(
                idNota,
                now,
                estimasiSelesai,
                namaPelanggan.trim(),
                noHp == null ? "" : noHp.trim(),
                items,
                diskonPersen,
                bayar,
                OrderStatus.DITERIMA,
                PaymentStatus.BELUM_LUNAS,
                catatan == null ? "" : catatan.trim()
        );
        orders.add(order);
        sortOrdersNewestFirst();
        storage.saveOrders(orders);
        return order;
    }

    public void updateOrderStatus(String idNota, OrderStatus newStatus) throws IOException {
        LaundryOrder order = findOrderById(idNota)
                .orElseThrow(() -> new IllegalArgumentException("Nota tidak ditemukan: " + idNota));
        order.setStatusPesanan(newStatus);
        storage.saveOrders(orders);
    }

    public void updateOrderPayment(String idNota, long jumlahBayar) throws IOException {
        LaundryOrder order = findOrderById(idNota)
                .orElseThrow(() -> new IllegalArgumentException("Nota tidak ditemukan: " + idNota));
        order.recordPayment(jumlahBayar);
        storage.saveOrders(orders);
    }

    public void deleteOrder(String idNota) throws IOException {
        boolean removed = orders.removeIf(o -> o.getIdNota().equalsIgnoreCase(idNota.trim()));
        if (!removed) {
            throw new IllegalArgumentException("Nota tidak ditemukan: " + idNota);
        }
        storage.saveOrders(orders);
    }

    // ---- Struk ----
    public String formatReceipt(LaundryOrder order) {
        int width = 42;
        String sep = "=".repeat(width);
        String dash = "-".repeat(width);
        StringBuilder sb = new StringBuilder();

        sb.append(sep).append('\n');
        sb.append(center(STORE_NAME, width)).append('\n');
        sb.append(center(STORE_ADDRESS, width)).append('\n');
        sb.append(center(STORE_PHONE, width)).append('\n');
        sb.append(sep).append('\n');
        sb.append(line("No. Nota", order.getIdNota(), width)).append('\n');
        sb.append(line("Masuk", order.getTanggalMasuk().format(FormatUtil.DATE_TIME_FMT), width)).append('\n');
        sb.append(line("Est. Selesai", order.getTanggalSelesai().format(FormatUtil.DATE_TIME_FMT), width)).append('\n');
        sb.append(line("Pelanggan", order.getNamaPelanggan(), width)).append('\n');
        if (!order.getNoHp().isEmpty()) {
            sb.append(line("No. HP", order.getNoHp(), width)).append('\n');
        }
        sb.append(line("Status", order.getStatusPesanan().getLabel(), width)).append('\n');
        sb.append(dash).append('\n');

        for (OrderItem it : order.getItems()) {
            sb.append(it.getServiceNama()).append('\n');
            String left = String.format("  %s %s x %s",
                    FormatUtil.formatQty(it.getJumlah()),
                    it.getSatuan(),
                    FormatUtil.formatRupiah(it.getHargaSatuan()));
            String right = FormatUtil.formatRupiah(it.getSubtotal());
            sb.append(padPair(left, right, width)).append('\n');
        }

        sb.append(dash).append('\n');
        sb.append(padPair("Subtotal", FormatUtil.formatRupiah(order.getSubtotal()), width)).append('\n');
        if (order.getDiskonPersen() > 0) {
            String discLabel = "Diskon (" + FormatUtil.formatQty(order.getDiskonPersen()) + "%)";
            sb.append(padPair(discLabel, "-" + FormatUtil.formatRupiah(order.getDiskonNominal()), width)).append('\n');
        }
        sb.append(padPair("TOTAL", FormatUtil.formatRupiah(order.getTotal()), width)).append('\n');
        sb.append(padPair("Bayar", FormatUtil.formatRupiah(order.getBayar()), width)).append('\n');
        if (order.getStatusBayar() == PaymentStatus.LUNAS) {
            sb.append(padPair("Kembalian", FormatUtil.formatRupiah(order.getKembalian()), width)).append('\n');
        } else {
            sb.append(padPair("Sisa Tagihan", FormatUtil.formatRupiah(order.getSisaTagihan()), width)).append('\n');
        }
        sb.append(padPair("Pembayaran", order.getStatusBayar().getLabel().toUpperCase(), width)).append('\n');

        if (!order.getCatatan().isEmpty()) {
            sb.append(dash).append('\n');
            sb.append("Catatan: ").append(order.getCatatan()).append('\n');
        }

        sb.append(sep).append('\n');
        sb.append(center("Terima kasih atas kepercayaan Anda!", width)).append('\n');
        sb.append(center("Harap simpan struk ini saat pengambilan", width)).append('\n');
        sb.append(sep).append('\n');
        return sb.toString();
    }

    public Path saveReceiptToFile(LaundryOrder order) throws IOException {
        Path strukDir = baseDir.resolve("struk");
        if (!Files.exists(strukDir)) {
            Files.createDirectories(strukDir);
        }
        Path file = strukDir.resolve(order.getIdNota() + ".txt");
        Files.writeString(file, formatReceipt(order), StandardCharsets.UTF_8);
        return file;
    }

    private String center(String text, int width) {
        if (text.length() >= width) return text;
        int leftPad = (width - text.length()) / 2;
        return " ".repeat(leftPad) + text;
    }

    private String line(String label, String value, int width) {
        return String.format("%-13s: %s", label, value);
    }

    private String padPair(String left, String right, int width) {
        int spaces = width - left.length() - right.length();
        if (spaces < 1) {
            return left + " " + right;
        }
        return left + " ".repeat(spaces) + right;
    }

    // ---- Laporan ----
    public ReportSummary buildReportSummary() {
        LocalDate today = LocalDate.now();
        int todayCount = 0;
        long todayOmzet = 0L;
        int totalCount = orders.size();
        long totalLunas = 0L;
        long totalPiutang = 0L;
        int aktifCount = 0;
        int selesaiCount = 0;

        Map<LocalDate, DailyRow> dailyMap = new LinkedHashMap<>();

        for (LaundryOrder o : orders) {
            LocalDate date = o.getTanggalMasuk().toLocalDate();
            DailyRow row = dailyMap.computeIfAbsent(date, DailyRow::new);
            row.jumlahTransaksi++;
            if (o.getStatusBayar() == PaymentStatus.LUNAS) {
                row.omzetLunas += o.getTotal();
                totalLunas += o.getTotal();
            } else {
                long paid = Math.min(o.getBayar(), o.getTotal());
                row.omzetLunas += paid;
                row.piutang += o.getSisaTagihan();
                totalLunas += paid;
                totalPiutang += o.getSisaTagihan();
            }

            if (date.equals(today)) {
                todayCount++;
                todayOmzet += (o.getStatusBayar() == PaymentStatus.LUNAS)
                        ? o.getTotal()
                        : Math.min(o.getBayar(), o.getTotal());
            }

            if (o.getStatusPesanan() == OrderStatus.SELESAI || o.getStatusPesanan() == OrderStatus.DIAMBIL) {
                selesaiCount++;
            } else {
                aktifCount++;
            }
        }

        List<DailyRow> dailyRows = new ArrayList<>(dailyMap.values());
        dailyRows.sort(Comparator.comparing((DailyRow d) -> d.tanggal).reversed());

        return new ReportSummary(todayCount, todayOmzet, totalCount, totalLunas, totalPiutang, aktifCount, selesaiCount, dailyRows);
    }

    public static class DailyRow {
        public final LocalDate tanggal;
        public int jumlahTransaksi;
        public long omzetLunas;
        public long piutang;

        public DailyRow(LocalDate tanggal) {
            this.tanggal = tanggal;
        }
    }

    public static class ReportSummary {
        public final int todayCount;
        public final long todayOmzet;
        public final int totalCount;
        public final long totalUangMasuk;
        public final long totalPiutang;
        public final int aktifCount;
        public final int selesaiCount;
        public final List<DailyRow> dailyRows;

        public ReportSummary(int todayCount, long todayOmzet, int totalCount,
                             long totalUangMasuk, long totalPiutang,
                             int aktifCount, int selesaiCount, List<DailyRow> dailyRows) {
            this.todayCount = todayCount;
            this.todayOmzet = todayOmzet;
            this.totalCount = totalCount;
            this.totalUangMasuk = totalUangMasuk;
            this.totalPiutang = totalPiutang;
            this.aktifCount = aktifCount;
            this.selesaiCount = selesaiCount;
            this.dailyRows = dailyRows;
        }
    }
}
