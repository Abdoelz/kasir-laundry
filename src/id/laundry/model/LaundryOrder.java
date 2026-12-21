package id.laundry.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LaundryOrder {
    private final String idNota;
    private final LocalDateTime tanggalMasuk;
    private LocalDateTime tanggalSelesai;
    private String namaPelanggan;
    private String noHp;
    private final List<OrderItem> items;
    private double diskonPersen;
    private long subtotal;
    private long diskonNominal;
    private long total;
    private long bayar;
    private long kembalian;
    private OrderStatus statusPesanan;
    private PaymentStatus statusBayar;
    private String catatan;

    public LaundryOrder(
            String idNota,
            LocalDateTime tanggalMasuk,
            LocalDateTime tanggalSelesai,
            String namaPelanggan,
            String noHp,
            List<OrderItem> items,
            double diskonPersen,
            long bayar,
            OrderStatus statusPesanan,
            PaymentStatus statusBayar,
            String catatan
    ) {
        this.idNota = idNota;
        this.tanggalMasuk = tanggalMasuk;
        this.tanggalSelesai = tanggalSelesai;
        this.namaPelanggan = namaPelanggan;
        this.noHp = noHp == null ? "" : noHp;
        this.items = new ArrayList<>(items);
        this.diskonPersen = Math.max(0.0, Math.min(100.0, diskonPersen));
        this.bayar = Math.max(0L, bayar);
        this.statusPesanan = statusPesanan == null ? OrderStatus.DITERIMA : statusPesanan;
        this.statusBayar = statusBayar == null ? PaymentStatus.BELUM_LUNAS : statusBayar;
        this.catatan = catatan == null ? "" : catatan;
        recalculateTotals();
    }

    public final void recalculateTotals() {
        long sum = 0L;
        for (OrderItem item : items) {
            sum += item.getSubtotal();
        }
        this.subtotal = sum;
        this.diskonNominal = Math.round(sum * (diskonPersen / 100.0));
        if (this.diskonNominal > sum) {
            this.diskonNominal = sum;
        }
        this.total = Math.max(0L, sum - this.diskonNominal);
        if (this.bayar >= this.total && this.total > 0) {
            this.kembalian = this.bayar - this.total;
            this.statusBayar = PaymentStatus.LUNAS;
        } else if (this.total == 0 && !items.isEmpty()) {
            this.kembalian = this.bayar;
            this.statusBayar = PaymentStatus.LUNAS;
        } else {
            this.kembalian = 0L;
            this.statusBayar = PaymentStatus.BELUM_LUNAS;
        }
    }

    public void recordPayment(long jumlahBayar) {
        if (jumlahBayar < 0) {
            throw new IllegalArgumentException("Jumlah pembayaran tidak boleh negatif.");
        }
        this.bayar = jumlahBayar;
        recalculateTotals();
    }

    public long getSisaTagihan() {
        return Math.max(0L, total - bayar);
    }

    public String getIdNota() {
        return idNota;
    }

    public LocalDateTime getTanggalMasuk() {
        return tanggalMasuk;
    }

    public LocalDateTime getTanggalSelesai() {
        return tanggalSelesai;
    }

    public void setTanggalSelesai(LocalDateTime tanggalSelesai) {
        this.tanggalSelesai = tanggalSelesai;
    }

    public String getNamaPelanggan() {
        return namaPelanggan;
    }

    public void setNamaPelanggan(String namaPelanggan) {
        this.namaPelanggan = namaPelanggan;
    }

    public String getNoHp() {
        return noHp;
    }

    public void setNoHp(String noHp) {
        this.noHp = noHp == null ? "" : noHp;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public double getDiskonPersen() {
        return diskonPersen;
    }

    public void setDiskonPersen(double diskonPersen) {
        this.diskonPersen = Math.max(0.0, Math.min(100.0, diskonPersen));
        recalculateTotals();
    }

    public long getSubtotal() {
        return subtotal;
    }

    public long getDiskonNominal() {
        return diskonNominal;
    }

    public long getTotal() {
        return total;
    }

    public long getBayar() {
        return bayar;
    }

    public long getKembalian() {
        return kembalian;
    }

    public OrderStatus getStatusPesanan() {
        return statusPesanan;
    }

    public void setStatusPesanan(OrderStatus statusPesanan) {
        this.statusPesanan = statusPesanan;
    }

    public PaymentStatus getStatusBayar() {
        return statusBayar;
    }

    public String getCatatan() {
        return catatan;
    }

    public void setCatatan(String catatan) {
        this.catatan = catatan == null ? "" : catatan;
    }
}
