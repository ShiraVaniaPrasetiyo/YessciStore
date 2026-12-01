package main.java.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Aksesoris extends Produk {
    // Properti buat nyimpen jenis aksesoris (misal: topi, tas, ikat pinggang)
    private final StringProperty jenis = new SimpleStringProperty();

    // Constructor buat bikin objek Aksesoris baru
    public Aksesoris(String id, String nama, double harga, int stok, String jenis) {
        super(id, nama, harga, stok);
        setJenis(jenis);
    }

    // Getter, setter, sama property JavaFX buat jenis aksesoris
    public StringProperty jenisProperty() { return jenis; }
    public String getJenis() { return jenis.get(); }
    public void setJenis(String value) { jenis.set(value); }

    // Balikin nama kategori produk ini
    @Override
    public String getKategori() {
        return "Aksesoris";
    }

    // Implementasi method validate() buat ngecek ID, nama nggak kosong, serta harga dan stok nggak minus
    public boolean validate() {
        return getId() != null && !getId().isEmpty() &&
                getNama() != null && !getNama().isEmpty() &&
                getHarga() >= 0 && getStok() >= 0;
    }

    // Format tampilan teks pas objek Aksesoris ditampilin di ComboBox atau log
    @Override
    public String toString() {
        return getId() + " - " + getNama() + " (" + getJenis() + ")";
    }
}