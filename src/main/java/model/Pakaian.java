package main.java.model;

import java.util.LinkedHashMap;
import java.util.Map;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Pakaian extends Produk {
    // Properti JavaFX buat nyimpen jenis bahan pakaian (misal: katun, denim)
    private final StringProperty bahan = new SimpleStringProperty();
    // Map buat nyimpen jumlah stok per ukuran (S, M, L, XL, ALL SIZE) secara berurutan
    private Map<String, Integer> stokPerUkuran = new LinkedHashMap<>();

    // Constructor buat bikin objek Pakaian baru (stok awal 0, nanti diisi lewat tambahStok)
    public Pakaian(String id, String nama, double harga, String bahan) {
        super(id, nama, harga, 0);
        setBahan(bahan);
    }

    // Getter, setter, sama property buat bahan pakaian
    public StringProperty bahanProperty() { return bahan; }
    public String getBahan() { return bahan.get(); }
    public void setBahan(String value) { bahan.set(value); }

    // Nambahin stok buat ukuran tertentu, terus update total stok keseluruhan
    public void tambahStok(String ukuran, int jumlah) {
        stokPerUkuran.put(ukuran, getStokUkuran(ukuran) + jumlah);
        setStok(getStok());
    }

    // Ambil sisa stok untuk ukuran tertentu (balikin 0 kalau ukurannya belum ada)
    public int getStokUkuran(String ukuran) {
        return stokPerUkuran.getOrDefault(ukuran, 0);
    }

    // Ngurangin stok buat ukuran tertentu, terus update total stok keseluruhan
    public void kurangiStok(String ukuran, int jumlah) {
        stokPerUkuran.put(ukuran, getStokUkuran(ukuran) - jumlah);
        setStok(getStok());
    }

    // Ambil seluruh data stok per ukuran dalam bentuk Map
    public Map<String, Integer> getStokPerUkuran() {
        return stokPerUkuran;
    }

    // Hitung total stok pakaian dari gabungan semua ukuran yang ada
    @Override
    public int getStok() {
        int total = 0;
        for (int s : stokPerUkuran.values()) {
            total += s;
        }
        return total;
    }

    // Balikin nama kategori produk ini
    @Override
    public String getKategori() {
        return "Pakaian";
    }

    // Implementasi method validate() buat ngecek ID, nama, harga, ukuran, dan stok nggak boleh aneh-aneh
    public boolean validate() {
        // Pastiin ID sama nama nggak kosong, dan harga nggak minus
        if (getId() == null || getId().isEmpty() || getNama() == null || getNama().isEmpty() || getHarga() < 0) {
            return false;
        }
        // Cek tiap ukuran harus sesuai daftar yang dibolehin dan stoknya nggak boleh minus
        for (Map.Entry<String, Integer> e : stokPerUkuran.entrySet()) {
            if (!e.getKey().matches("S|M|L|XL|ALL SIZE") || e.getValue() < 0) {
                return false;
            }
        }
        return true;
    }

    // Format tampilan teks pas objek Pakaian ditampilin di ComboBox atau log
    @Override
    public String toString() {
        return getId() + " - " + getNama() + " (" + getBahan() + ")";
    }
}