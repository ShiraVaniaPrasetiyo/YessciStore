package main.java.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class PostgreSQLConnection {
    // Alamat database lokal, username, sama password buat login ke PostgreSQL
    private static final String URL = "jdbc:postgresql://localhost:5432/yessci_store_db";
    private static final String USER = "postgres";
    private static final String PASSWORD = "masadepancerah";

    // Method buat ngebuka koneksi baru ke database PostgreSQL
    public static Connection getConnection() throws SQLException {
        // Daftarin driver PostgreSQL secara manual biar nggak error kalau project-nya jalan tanpa build tool
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL Driver jar missing from lib/ folder", e);
        }
        // Sambungin ke database pake URL, user, dan password di atas
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}