package main.java.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public abstract class Produk {
    // Data dasar yang dipunya semua produk (baik Pakaian maupun Aksesoris)
    private final StringProperty id = new SimpleStringProperty();
    private final StringProperty nama = new SimpleStringProperty();
    private final DoubleProperty harga = new SimpleDoubleProperty();
    private final IntegerProperty stok = new SimpleIntegerProperty();

    // Constructor buat ngisi data awal produk
    public Produk(String id, String nama, double harga, int stok) {
        setId(id);
        setNama(nama);
        setHarga(harga);
        setStok(stok);
    }

    // Method abstract yang wajib diisi sama class turunannya (Pakaian & Aksesoris)
    public abstract String getKategori();
    public abstract boolean validate();

    // Getter, setter, sama property JavaFX buat ID produk
    public StringProperty idProperty() { return id; }
    public String getId() { return id.get(); }
    public void setId(String value) { id.set(value); }

    // Getter, setter, sama property JavaFX buat nama produk
    public StringProperty namaProperty() { return nama; }
    public String getNama() { return nama.get(); }
    public void setNama(String value) { nama.set(value); }

    // Getter, setter, sama property JavaFX buat harga produk
    public DoubleProperty hargaProperty() { return harga; }
    public double getHarga() { return harga.get(); }
    public void setHarga(double value) { harga.set(value); }

    // Getter, setter, sama property JavaFX buat stok produk
    public IntegerProperty stokProperty() { return stok; }
    public int getStok() { return stok.get(); }
    public void setStok(int value) { stok.set(value); }

    // Format tampilan teks pas objek Produk ditampilin di ComboBox atau log
    @Override
    public String toString() {
        return getId() + " - " + getNama();
    }
}