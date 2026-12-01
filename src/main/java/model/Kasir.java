package main.java.model;

import java.util.regex.Pattern;

import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Kasir extends Person {
    // Properti JavaFX buat nyimpen username (email) sama password kasir
    private final StringProperty username = new SimpleStringProperty();
    private final StringProperty password = new SimpleStringProperty();

    // Constructor buat bikin objek Kasir baru
    public Kasir(int id, String nama, String role, String noHP,
        String username, String password) 
    {
        super(id, nama, role, noHP);
        setUsername(username);
        setPassword(password);
    }

    // Getter, setter, sama property buat username
    public StringProperty usernameProperty() { return username; }
    public String getUsername() { return username.get(); }
    public void setUsername(String value) { username.set(value); }

    // Getter, setter, sama property buat password
    public StringProperty passwordProperty() { return password; }
    public String getPassword() { return password.get(); }
    public void setPassword(String value) { password.set(value); }

    // Implementasi method validate() buat ngecek format email sama kekuatan password kasir
    public boolean validate() {
        // Pola regex buat ngecek format email yang valid
        final String EMAIL_REGEX = 
            "^[a-zA-Z0-9_!#$%&'*+/=?`{|}~^-]+(?:\\.[a-zA-Z0-9_!#$%&'*+/=?`{|}~^-]+)*" +
            "@[a-zA-Z0-9-]+(?:\\.[a-zA-Z0-9-]+)*$";
        // Syarat password: 8-20 karakter, minimal ada 1 angka, 1 huruf kecil, 1 huruf besar, 1 simbol, dan tanpa spasi
        final String PASSWORD_REGEX = 
            "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&-+=()])(?=\\S+$).{8,20}$";

        final Pattern EMAIL_PATTERN = Pattern.compile(EMAIL_REGEX);
        final Pattern PATTERN = Pattern.compile(PASSWORD_REGEX);
        // Pastiin username sama password nggak kosong/null dulu
        if (getUsername() == null || getPassword() == null) {
            return false;
        }
        // Balikin true kalau dua-duanya sesuai sama aturan pola regex di atas
        return EMAIL_PATTERN.matcher(getUsername()).matches() && 
                PATTERN.matcher(getPassword()).matches();
    }

    // Format tampilan teks pas objek Kasir ditampilin di ComboBox atau log
    @Override
    public String toString() {
        return getNama() + " (" + getUsername() + ")";
    }
}