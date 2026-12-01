package main.java.database;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import main.java.model.*;

public class ProdukDAO {

    // Ambil semua data produk yang kategorinya Pakaian aja
    public List<Pakaian> getAllPakaian() throws SQLException {
        List<Pakaian> produkList = new ArrayList<>();
        for (Produk p : getAllProduk()) {
            if (p instanceof Pakaian) produkList.add((Pakaian) p);
        }
        return produkList;
    }

    // Ambil semua data produk yang kategorinya Aksesoris aja
    public List<Aksesoris> getAllAksesoris() throws SQLException {
        List<Aksesoris> produkList = new ArrayList<>();
        for (Produk p : getAllProduk()) {
            if (p instanceof Aksesoris) produkList.add((Aksesoris) p);
        }
        return produkList;
    }

    // Ambil semua data produk (gabungan Pakaian dan Aksesoris) dari database
    public List<Produk> getAllProduk() throws SQLException {
        List<Produk> produkList = new ArrayList<>();

        String sql = "SELECT p.id, p.nama, p.harga, p.stok, p.kategori, " +
                    "k.bahan, k.ukuran, k.stokukuran, a.jenis "+
                    "FROM produk p " +
                    "LEFT JOIN pakaian k ON p.id = k.pakaian_id " +
                    "LEFT JOIN aksesoris a ON p.id = a.aksesoris_id ORDER BY p.kategori DESC, p.id"; 

        try(Connection conn = PostgreSQLConnection.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql)) 
        {
            while (rs.next()) {
                String kategori = rs.getString("kategori");
                if("Pakaian".equals(kategori)) {
                    Pakaian pakaian = new Pakaian(
                        rs.getString("id"), rs.getString("nama"),
                        rs.getDouble("harga"), rs.getString("bahan"));
                    // Data stok per ukuran disimpen sebagai 2 array di database: ukuran[] dan stokukuran[]
                    Array sqlUkuran = rs.getArray("ukuran");
                    Array sqlStok = rs.getArray("stokukuran");
                    if (sqlUkuran != null && sqlStok != null) {
                        String[] ukuran = (String[]) sqlUkuran.getArray();
                        Integer[] stokUkuran = (Integer[]) sqlStok.getArray();
                        for (int i = 0; i < ukuran.length; i++) {
                            pakaian.tambahStok(ukuran[i], stokUkuran[i]);
                        }
                    }
                    produkList.add(pakaian);
                } else if("Aksesoris".equals(kategori)) {
                    produkList.add(new Aksesoris(
                        rs.getString("id"), rs.getString("nama"),
                        rs.getDouble("harga"), rs.getInt("stok"),
                        rs.getString("jenis")));
                }
            }
        }
        return produkList;
    }

    // Simpan data produk baru ke database (tabel produk + tabel pakaian/aksesoris)
    public void saveProduk(Produk produk) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            // Matiin auto-commit biar bisa kontrol transaksi manual
            conn.setAutoCommit(false);
            // Masukin data umum dulu ke tabel produk
            String query = "INSERT INTO produk (id, nama, harga, stok, kategori) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(query);
            pstmt.setString(1, produk.getId());
            pstmt.setString(2, produk.getNama());
            pstmt.setDouble(3, produk.getHarga());
            pstmt.setInt(4, produk.getStok());
            pstmt.setString(5, produk.getKategori());
            pstmt.executeUpdate();

            if(produk instanceof Pakaian) {
                String subSql = "INSERT INTO pakaian (pakaian_id, bahan, ukuran, stokukuran) "+
                                "VALUES (?, ?, ?, ?)";
                try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                    subStmt.setString(1, produk.getId());
                    subStmt.setString(2, ((Pakaian) produk).getBahan());
                    subStmt.setArray(3, conn.createArrayOf("varchar", ukuranArray((Pakaian) produk)));
                    subStmt.setArray(4, conn.createArrayOf("integer", stokArray((Pakaian) produk)));
                    subStmt.executeUpdate();
                }
            } else if(produk instanceof Aksesoris) {
                String subSql = "INSERT INTO aksesoris (aksesoris_id, jenis) "+
                                "VALUES (?, ?)";
                try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                    subStmt.setString(1, produk.getId());
                    subStmt.setString(2, ((Aksesoris) produk).getJenis());
                    subStmt.executeUpdate();
                }
            }
            // Simpan permanen semua perubahan ke database
            conn.commit();
        } 
    }

    // Update data produk yang udah ada di database berdasarkan ID-nya
    public void updateProduk(Produk produk, String id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            // Matiin auto-commit biar bisa kontrol transaksi manual
            conn.setAutoCommit(false);
            // Update data umum di tabel produk
            String sql = "UPDATE produk set nama = ?, harga = ?, stok = ? WHERE id = ?";    
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, produk.getNama());
            pstmt.setDouble(2, produk.getHarga());
            pstmt.setInt(3, produk.getStok());
            pstmt.setString(4, id);
            pstmt.executeUpdate();

            if(produk instanceof Pakaian) {
                String subSql = "UPDATE pakaian SET bahan = ?, ukuran = ?, stokukuran = ? " + 
                                "WHERE pakaian_id = ?";
                try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                    subStmt.setString(1, ((Pakaian) produk).getBahan());
                    subStmt.setArray(2, conn.createArrayOf("varchar", ukuranArray((Pakaian) produk)));
                    subStmt.setArray(3, conn.createArrayOf("integer", stokArray((Pakaian) produk)));
                    subStmt.setString(4, id);
                    subStmt.executeUpdate();
                }
            } else if(produk instanceof Aksesoris) {
                String subSql = "UPDATE aksesoris SET jenis = ? " + 
                                "WHERE aksesoris_id = ?";
                try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                    subStmt.setString(1, ((Aksesoris) produk).getJenis());
                    subStmt.setString(2, id);
                    subStmt.executeUpdate();
                }
            }

            // Simpan permanen semua perubahan ke database
            conn.commit();
        } 
    }

    // Cek apakah produk udah pernah terjual (ada di tabel detail_transaksi)
    public boolean isProdukTerjual(String id) throws SQLException {
        String sql = "SELECT COUNT(*) FROM detail_transaksi WHERE produk_id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, id);
            ResultSet rs = stmt.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    // Hapus data produk dari database berdasarkan ID
    public void deleteProduk(String id) throws SQLException {
        // Karena di database udah pake ON DELETE CASCADE, hapus di tabel produk otomatis ngehapus di pakaian/aksesoris juga
        String sql = "DELETE FROM produk WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(sql); 
            stmt.setString(1, id);
            stmt.executeUpdate();
        }
    }

    // Ubah daftar key ukuran dari Map jadi array String biar bisa masuk ke database
    private String[] ukuranArray(Pakaian pakaian) {
        return pakaian.getStokPerUkuran().keySet().toArray(new String[0]);
    }

    // Ubah daftar nilai stok dari Map jadi array Integer biar bisa masuk ke database
    private Integer[] stokArray(Pakaian pakaian) {
        Map<String, Integer> map = pakaian.getStokPerUkuran();
        return map.values().toArray(new Integer[0]);
    }
}