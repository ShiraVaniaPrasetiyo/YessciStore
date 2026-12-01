package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import main.java.model.*;

public class TransaksiDAO {

    // Ambil semua data transaksi dari database beserta detail kasir, member, dan barangnya
    public List<Transaksi> getAllTransaksi() throws SQLException {
        List<Transaksi> transaksiList = new ArrayList<>();
        PersonDAO personDAO = new PersonDAO();
        ProdukDAO produkDAO = new ProdukDAO();

        // Ambil data kasir, member, sama produk sekali aja di awal, terus simpen di Map biar gampang dicari pake ID
        Map<Integer, Kasir> mapKasir = new HashMap<>();
        for (Kasir k : personDAO.getAllKasir()) mapKasir.put(k.getId(), k);
        Map<Integer, Member> mapMember = new HashMap<>();
        for (Member m : personDAO.getAllMember()) mapMember.put(m.getId(), m);
        Map<String, Produk> mapProduk = new HashMap<>();
        for (Produk p : produkDAO.getAllProduk()) mapProduk.put(p.getId(), p);

        // Ambil isi keranjang tiap transaksi dari tabel detail_transaksi, terus kelompokin berdasarkan id transaksinya
        Map<Integer, List<Object[]>> mapDetail = new HashMap<>();
        String sqlDetail = "SELECT d.transaksi_id, d.produk_id, d.ukuran, d.jumlahbeli " +
                    "FROM detail_transaksi d ORDER BY d.id";
        try(Connection conn = PostgreSQLConnection.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sqlDetail)) 
        {
            while (rs.next()) {
                mapDetail.computeIfAbsent(rs.getInt("transaksi_id"), k -> new ArrayList<>())
                    .add(new Object[] {rs.getString("produk_id"), rs.getString("ukuran"), rs.getInt("jumlahbeli")});
            }
        }

        // Ambil data transaksinya, digabung sama tabel kasir dan member (member boleh kosong buat pembeli umum)
        String sql = "SELECT t.id, t.idtransaksi, t.tanggal, t.kasir, t.member, " +
                    "t.totalbayar, t.metodepembayaran, t.uangdibayar, t.kembalian " +
                    "FROM transaksi t " +
                    "INNER JOIN kasir k ON t.kasir = k.kasir_id " +
                    "LEFT JOIN member m ON t.member = m.member_id " +
                    "ORDER BY t.tanggal DESC";

        try(Connection conn = PostgreSQLConnection.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql)) 
        {
            while (rs.next()) {
                Kasir k = mapKasir.get(rs.getInt("kasir"));
                Member m = null;
                int idMember = rs.getInt("member");
                // Cek apakah kolom member di database nggak kosong (bukan pembeli umum)
                if (!rs.wasNull()) m = mapMember.get(idMember);

                Transaksi t = new Transaksi(rs.getInt("id"), rs.getString("idtransaksi"),
                        rs.getObject("tanggal", LocalDateTime.class), k, m);

                // Masukin barang yang dibeli (produk, ukuran, jumlah) dari detail_transaksi ke keranjang transaksi ini
                for (Object[] d : mapDetail.getOrDefault(t.getId(), new ArrayList<>())) {
                    Produk p = mapProduk.get((String) d[0]);
                    if (p != null) {
                        t.addProduk(p, (String) d[1], (Integer) d[2]);
                    }
                }
                t.setTotalBayar(rs.getDouble("totalbayar"));
                t.setMetodePembayaran(rs.getString("metodepembayaran"));
                t.setUangDibayar(rs.getDouble("uangdibayar"));
                t.setKembalian(rs.getDouble("kembalian"));
                transaksiList.add(t);
            }
        }
        return transaksiList;
    }

    // Bikin ID transaksi otomatis: tanggal hari ini + nomor urut 3 digit (contoh: 20261123001)
    public String generateIdTransaksi() throws SQLException {
        String hariIni = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String sql = "SELECT COUNT(*) FROM transaksi WHERE idtransaksi LIKE ?";
        int urutan = 1;
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, hariIni + "%");
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) urutan = rs.getInt(1) + 1;
        }
        return hariIni + String.format("%03d", urutan);
    }

    // Simpan transaksi baru ke database, sekalian ngurangin stok barang dan nambahin poin member
    public void saveTransaksi(Transaksi transaksi) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            // Matiin auto-commit biar kalau ada satu proses gagal, semuanya bisa dibatalin (rollback)
            conn.setAutoCommit(false);
            try {
                PersonDAO personDAO = new PersonDAO();
                int n = transaksi.getListBelanja().size();

                // Masukin data transaksi ke tabel transaksi, terus ambil ID yang baru ke-generate
                String query = "INSERT INTO transaksi (idtransaksi, tanggal, kasir, member, " +
                               "totalbayar, metodepembayaran, uangdibayar, kembalian) " +
                               "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                PreparedStatement pstmt = conn.prepareStatement(
                        query, Statement.RETURN_GENERATED_KEYS);
                pstmt.setString(1, transaksi.getIdTransaksi());
                pstmt.setObject(2, transaksi.getTanggal());
                pstmt.setInt(3, personDAO.getPerson(transaksi.getKasir()));
                if (transaksi.getMember() != null) {
                    pstmt.setInt(4, personDAO.getPerson(transaksi.getMember()));
                } else {
                    pstmt.setNull(4, Types.INTEGER);
                }
                pstmt.setDouble(5, transaksi.getTotalBayar());
                pstmt.setString(6, transaksi.getMetodePembayaran());
                pstmt.setDouble(7, transaksi.getUangDibayar());
                pstmt.setDouble(8, transaksi.getKembalian());
                pstmt.executeUpdate();

                // Pake ID transaksi tadi buat nyimpen tiap barang di keranjang ke tabel detail_transaksi
                int transaksiid;
                try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                    if (generatedKeys.next() &&
                        (transaksiid = generatedKeys.getInt(1)) != -1) {
                        transaksi.setId(transaksiid);
                        String subSql = "INSERT INTO detail_transaksi (transaksi_id, produk_id, ukuran, jumlahbeli) " +
                                        "VALUES (?, ?, ?, ?)";
                        for (int i = 0; i < n; i++) {
                            try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                                subStmt.setInt(1, transaksiid);
                                subStmt.setString(2, transaksi.getListBelanja().get(i).getId());
                                subStmt.setString(3, transaksi.getDetailUkuran().get(i));
                                subStmt.setInt(4, transaksi.getJumlahBeli().get(i));
                                subStmt.executeUpdate();
                            }
                        }
                    }
                }

                // Kurangin stok barang yang dibeli (kalau pakaian per ukuran, terus total stok di tabel produk)
                for (int i = 0; i < n; i++) {
                    ubahStok(conn, transaksi.getListBelanja().get(i), transaksi.getDetailUkuran().get(i),
                            -transaksi.getJumlahBeli().get(i));
                }

                // Kalau pembelinya member, tambahin poin sebesar 1% dari total bayar
                if (transaksi.getMember() != null) {
                    String subSql = "UPDATE member SET poin = poin + ? WHERE idmember = ?";
                    try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                        subStmt.setDouble(1, transaksi.getTotalBayar() * 0.01);
                        subStmt.setString(2, transaksi.getMember().getIdMember());
                        subStmt.executeUpdate();
                    }
                }
                // Simpan permanen semua perubahan ke database
                conn.commit();
            } catch (SQLException e) {
                // Batalin semua perubahan kalau ada error di tengah jalan
                conn.rollback();
                throw e;
            }
        }
    }

    // Hapus transaksi dari database, sekalian balikin stok barang sama poin member-nya
    public void deleteTransaksi(Transaksi transaksi) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Balikin lagi stok barang yang tadinya kejual
                for (int i = 0; i < transaksi.getListBelanja().size(); i++) {
                    ubahStok(conn, transaksi.getListBelanja().get(i), transaksi.getDetailUkuran().get(i),
                            transaksi.getJumlahBeli().get(i));
                }
                // Kurangin lagi poin member yang tadinya didapet dari transaksi ini (minimal 0)
                if (transaksi.getMember() != null) {
                    String subSql = "UPDATE member SET poin = GREATEST(poin - ?, 0) WHERE idmember = ?";
                    try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                        subStmt.setDouble(1, transaksi.getTotalBayar() * 0.01);
                        subStmt.setString(2, transaksi.getMember().getIdMember());
                        subStmt.executeUpdate();
                    }
                }
                // Hapus baris transaksinya dari tabel (isi detail_transaksi ikut kehapus karena ON DELETE CASCADE)
                String sql = "DELETE FROM transaksi WHERE id = ?";
                PreparedStatement stmt = conn.prepareStatement(sql); 
                stmt.setInt(1, transaksi.getId());
                stmt.executeUpdate();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Buat ngubah stok di database: kalau jumlah negatif berarti ngurangin, kalau positif berarti nambahin
    private void ubahStok(Connection conn, Produk produk, String ukuran, int jumlah) throws SQLException {
        if (produk instanceof Pakaian) {
            // Update stok di posisi array ukuran yang sesuai
            String subSql = "UPDATE pakaian SET stokukuran[array_position(ukuran, ?::varchar)] = " +
                            "stokukuran[array_position(ukuran, ?::varchar)] + ? " +
                            "WHERE pakaian_id = ? AND stokukuran[array_position(ukuran, ?::varchar)] + ? >= 0";
            try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                subStmt.setString(1, ukuran);
                subStmt.setString(2, ukuran);
                subStmt.setInt(3, jumlah);
                subStmt.setString(4, produk.getId());
                subStmt.setString(5, ukuran);
                subStmt.setInt(6, jumlah);
                if (subStmt.executeUpdate() == 0) {
                    throw new SQLException("Stok " + produk.getNama() + " ukuran " + ukuran + " tidak cukup");
                }
            }
        }
        // Update total stok di tabel utama produk
        String sql = "UPDATE produk SET stok = stok + ? WHERE id = ? AND stok + ? >= 0";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, jumlah);
            stmt.setString(2, produk.getId());
            stmt.setInt(3, jumlah);
            if (stmt.executeUpdate() == 0) {
                throw new SQLException("Stok " + produk.getNama() + " tidak cukup");
            }
        }
    }
}