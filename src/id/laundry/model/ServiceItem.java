package id.laundry.model;

public class ServiceItem {
    private String kode;
    private String nama;
    private String kategori;
    private long harga;
    private String satuan;
    private int estimasiHari;

    public ServiceItem(String kode, String nama, String kategori, long harga, String satuan, int estimasiHari) {
        this.kode = kode.trim();
        this.nama = nama.trim();
        this.kategori = kategori.trim();
        this.harga = harga;
        this.satuan = satuan.trim();
        this.estimasiHari = Math.max(0, estimasiHari);
    }

    public String getKode() {
        return kode;
    }

    public void setKode(String kode) {
        this.kode = kode.trim();
    }

    public String getNama() {
        return nama;
    }

    public void setNama(String nama) {
        this.nama = nama.trim();
    }

    public String getKategori() {
        return kategori;
    }

    public void setKategori(String kategori) {
        this.kategori = kategori.trim();
    }

    public long getHarga() {
        return harga;
    }

    public void setHarga(long harga) {
        this.harga = harga;
    }

    public String getSatuan() {
        return satuan;
    }

    public void setSatuan(String satuan) {
        this.satuan = satuan.trim();
    }

    public int getEstimasiHari() {
        return estimasiHari;
    }

    public void setEstimasiHari(int estimasiHari) {
        this.estimasiHari = Math.max(0, estimasiHari);
    }

    @Override
    public String toString() {
        return nama + " (Rp " + String.format("%,d", harga).replace(',', '.') + "/" + satuan + ")";
    }
}
