package id.laundry.storage;

import id.laundry.model.LaundryOrder;
import id.laundry.model.OrderItem;
import id.laundry.model.OrderStatus;
import id.laundry.model.PaymentStatus;
import id.laundry.model.ServiceItem;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CsvStorage implements StorageRepository {
    private final Path dataDir;
    private final Path layananFile;
    private final Path transaksiFile;
    private final Path transaksiItemFile;

    public CsvStorage(Path baseDir) {
        this.dataDir = baseDir.resolve("data");
        this.layananFile = dataDir.resolve("layanan.csv");
        this.transaksiFile = dataDir.resolve("transaksi.csv");
        this.transaksiItemFile = dataDir.resolve("transaksi_item.csv");
    }

    public Path getDataDir() {
        return dataDir;
    }

    private void ensureDataDir() throws IOException {
        if (!Files.exists(dataDir)) {
            Files.createDirectories(dataDir);
        }
    }

    @Override
    public List<ServiceItem> loadServices() throws IOException {
        ensureDataDir();
        if (!Files.exists(layananFile)) {
            return new ArrayList<>();
        }
        String content = Files.readString(layananFile, StandardCharsets.UTF_8);
        List<List<String>> rows = parseCsv(content);
        List<ServiceItem> result = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.size() < 6) continue;
            result.add(new ServiceItem(
                    row.get(0),
                    row.get(1),
                    row.get(2),
                    Long.parseLong(row.get(3).trim()),
                    row.get(4),
                    Integer.parseInt(row.get(5).trim())
            ));
        }
        return result;
    }

    @Override
    public void saveServices(List<ServiceItem> services) throws IOException {
        ensureDataDir();
        StringBuilder sb = new StringBuilder();
        sb.append("kode,nama,kategori,harga,satuan,estimasi_hari\n");
        for (ServiceItem s : services) {
            sb.append(escape(s.getKode())).append(',')
              .append(escape(s.getNama())).append(',')
              .append(escape(s.getKategori())).append(',')
              .append(s.getHarga()).append(',')
              .append(escape(s.getSatuan())).append(',')
              .append(s.getEstimasiHari()).append('\n');
        }
        Files.writeString(layananFile, sb.toString(), StandardCharsets.UTF_8);
    }

    @Override
    public List<LaundryOrder> loadOrders() throws IOException {
        ensureDataDir();
        if (!Files.exists(transaksiFile)) {
            return new ArrayList<>();
        }
        Map<String, List<OrderItem>> itemsByNota = new HashMap<>();
        if (Files.exists(transaksiItemFile)) {
            String itemContent = Files.readString(transaksiItemFile, StandardCharsets.UTF_8);
            List<List<String>> itemRows = parseCsv(itemContent);
            for (int i = 1; i < itemRows.size(); i++) {
                List<String> row = itemRows.get(i);
                if (row.size() < 6) continue;
                String idNota = row.get(0);
                OrderItem item = new OrderItem(
                        row.get(1),
                        row.get(2),
                        Long.parseLong(row.get(3).trim()),
                        Double.parseDouble(row.get(4).trim()),
                        row.get(5)
                );
                itemsByNota.computeIfAbsent(idNota, k -> new ArrayList<>()).add(item);
            }
        }

        String content = Files.readString(transaksiFile, StandardCharsets.UTF_8);
        List<List<String>> rows = parseCsv(content);
        List<LaundryOrder> orders = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            if (row.size() < 11) continue;
            String idNota = row.get(0);
            LocalDateTime masuk = LocalDateTime.parse(row.get(1).trim());
            LocalDateTime selesai = LocalDateTime.parse(row.get(2).trim());
            String nama = row.get(3);
            String noHp = row.get(4);
            double diskonPersen = Double.parseDouble(row.get(5).trim());
            long bayar = Long.parseLong(row.get(6).trim());
            OrderStatus statusPesanan = OrderStatus.fromString(row.get(7));
            PaymentStatus statusBayar = PaymentStatus.fromString(row.get(8));
            String catatan = row.get(9);
            // row.get(10) is stored total (recalculated from items on load for consistency)
            List<OrderItem> items = itemsByNota.getOrDefault(idNota, new ArrayList<>());
            orders.add(new LaundryOrder(
                    idNota, masuk, selesai, nama, noHp, items,
                    diskonPersen, bayar, statusPesanan, statusBayar, catatan
            ));
        }
        return orders;
    }

    @Override
    public void saveOrders(List<LaundryOrder> orders) throws IOException {
        ensureDataDir();
        StringBuilder orderSb = new StringBuilder();
        orderSb.append("id_nota,tanggal_masuk,tanggal_selesai,nama_pelanggan,no_hp,diskon_persen,bayar,status_pesanan,status_bayar,catatan,total\n");

        StringBuilder itemSb = new StringBuilder();
        itemSb.append("id_nota,kode_layanan,nama_layanan,harga_satuan,jumlah,satuan,subtotal\n");

        for (LaundryOrder o : orders) {
            orderSb.append(escape(o.getIdNota())).append(',')
                   .append(escape(o.getTanggalMasuk().toString())).append(',')
                   .append(escape(o.getTanggalSelesai().toString())).append(',')
                   .append(escape(o.getNamaPelanggan())).append(',')
                   .append(escape(o.getNoHp())).append(',')
                   .append(o.getDiskonPersen()).append(',')
                   .append(o.getBayar()).append(',')
                   .append(escape(o.getStatusPesanan().name())).append(',')
                   .append(escape(o.getStatusBayar().name())).append(',')
                   .append(escape(o.getCatatan())).append(',')
                   .append(o.getTotal()).append('\n');

            for (OrderItem it : o.getItems()) {
                itemSb.append(escape(o.getIdNota())).append(',')
                      .append(escape(it.getServiceKode())).append(',')
                      .append(escape(it.getServiceNama())).append(',')
                      .append(it.getHargaSatuan()).append(',')
                      .append(it.getJumlah()).append(',')
                      .append(escape(it.getSatuan())).append(',')
                      .append(it.getSubtotal()).append('\n');
            }
        }

        Files.writeString(transaksiFile, orderSb.toString(), StandardCharsets.UTF_8);
        Files.writeString(transaksiItemFile, itemSb.toString(), StandardCharsets.UTF_8);
    }

    @Override
    public boolean isMySql() {
        return false;
    }

    @Override
    public String getStatusLabel() {
        return "Mode CSV (Offline)";
    }

    @Override
    public String getLocationDescription() {
        return "CSV Lokal: " + dataDir.toAbsolutePath();
    }

    public static String escape(String value) {
        if (value == null) return "";
        boolean needQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        if (!needQuotes) return value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public static List<List<String>> parseCsv(String content) {
        List<List<String>> rows = new ArrayList<>();
        if (content == null || content.isEmpty()) {
            return rows;
        }
        // Strip UTF-8 BOM if present
        if (content.charAt(0) == '\uFEFF') {
            content = content.substring(1);
        }

        List<String> currentRow = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < content.length() && content.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    currentRow.add(field.toString());
                    field.setLength(0);
                } else if (c == '\r') {
                    // ignore, handle on \n
                    if (i + 1 >= content.length() || content.charAt(i + 1) != '\n') {
                        currentRow.add(field.toString());
                        field.setLength(0);
                        if (!(currentRow.size() == 1 && currentRow.get(0).isEmpty())) {
                            rows.add(currentRow);
                        }
                        currentRow = new ArrayList<>();
                    }
                } else if (c == '\n') {
                    currentRow.add(field.toString());
                    field.setLength(0);
                    if (!(currentRow.size() == 1 && currentRow.get(0).isEmpty())) {
                        rows.add(currentRow);
                    }
                    currentRow = new ArrayList<>();
                } else {
                    field.append(c);
                }
            }
        }
        if (field.length() > 0 || !currentRow.isEmpty()) {
            currentRow.add(field.toString());
            if (!(currentRow.size() == 1 && currentRow.get(0).isEmpty())) {
                rows.add(currentRow);
            }
        }
        return rows;
    }
}
