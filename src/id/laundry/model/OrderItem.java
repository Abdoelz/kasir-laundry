package id.laundry.model;

public class OrderItem {
    private final String serviceKode;
    private final String serviceNama;
    private final long hargaSatuan;
    private double jumlah;
    private final String satuan;

    public OrderItem(String serviceKode, String serviceNama, long hargaSatuan, double jumlah, String satuan) {
        this.serviceKode = serviceKode;
        this.serviceNama = serviceNama;
        this.hargaSatuan = hargaSatuan;
        this.jumlah = jumlah;
        this.satuan = satuan;
    }

    public String getServiceKode() {
        return serviceKode;
    }

    public String getServiceNama() {
        return serviceNama;
    }

    public long getHargaSatuan() {
        return hargaSatuan;
    }

    public double getJumlah() {
        return jumlah;
    }

    public void setJumlah(double jumlah) {
        this.jumlah = jumlah;
    }

    public String getSatuan() {
        return satuan;
    }

    public long getSubtotal() {
        return Math.round(hargaSatuan * jumlah);
    }
}
