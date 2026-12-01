package main.java.model;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Member extends Person implements Diskon {
    // Properti JavaFX buat nyimpen ID Member sama jumlah poinnya
    private final StringProperty idMember = new SimpleStringProperty();
    private final DoubleProperty poin = new SimpleDoubleProperty();

    // Constructor buat bikin objek Member baru
    public Member(int id, String nama, String role, String noHP,
        String idMember, double poin) 
    {
        super(id, nama, role, noHP);
        setIdMember(idMember);
        setPoin(poin);
    }

    // Getter, setter, sama property buat ID Member
    public StringProperty idMemberProperty() { return idMember; }
    public String getIdMember() { return idMember.get(); }
    public void setIdMember(String value) { idMember.set(value); }

    // Getter, setter, sama property buat poin
    public DoubleProperty poinProperty() { return poin; }
    public double getPoin() { return poin.get(); }
    public void setPoin(double value) { poin.set(value); }

    // Implementasi dari interface Diskon: kasih potongan harga 10% buat member
    @Override
    public double hitungDiskon(double totalHarga) {
        return totalHarga * 0.10;
    }

    // Nambahin poin member sebesar 1% dari total yang dibayar
    public void tambahPoin(double totalBayar) {
        setPoin(getPoin() + (totalBayar * 0.01));
    }

    // Implementasi method validate() buat ngecek nomor HP harus angka semua dan maksimal 13 digit
    public boolean validate() {
        return (getNoHP() != null && 
                getNoHP().matches("\\d+") && 
                getNoHP().length() <= 13);
    }

    // Format tampilan teks pas objek Member ditampilin di ComboBox atau log
    @Override
    public String toString() {
        return getIdMember() + " - " + getNama();
    }
}