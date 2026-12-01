package main.java.model;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public abstract class Person {
    // Data dasar yang dipunya semua person (baik Kasir maupun Member)
    private int id;
    private final StringProperty nama = new SimpleStringProperty();
    private final StringProperty role = new SimpleStringProperty();
    private final StringProperty noHP = new SimpleStringProperty();

    // Constructor buat ngisi data awal person
    public Person(int id, String nama, String role, String noHP) {
        setId(id);
        setNama(nama);
        setRole(role);
        setNoHP(noHP);
    }

    // Method abstract yang wajib diisi sama class turunannya (Kasir & Member) buat validasi input
    public abstract boolean validate();

    // Getter dan setter buat ID
    public int getId() { return id; }
    public void setId(int id) { this.id = id;}

    // Getter, setter, sama property JavaFX buat nama
    public StringProperty namaProperty() { return nama; }
    public String getNama() { return nama.get(); }
    public void setNama(String value) { nama.set(value); }

    // Getter, setter, sama property JavaFX buat role
    public StringProperty roleProperty() { return role; }
    public String getRole() { return role.get(); }
    public void setRole(String value) { role.set(value); }

    // Getter, setter, sama property JavaFX buat nomor HP
    public StringProperty noHPProperty() { return noHP; }
    public String getNoHP() { return noHP.get(); }
    public void setNoHP(String value) { noHP.set(value); }

    // Format teks bawaan yang bakal ditampilin kalau objek Person masuk ke ListView atau ComboBox
    @Override
    public String toString() {
        return getNama() + " (" + getRole() + ")";
    }
}