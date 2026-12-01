package main.java.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.mindrot.jbcrypt.BCrypt;

import main.java.model.*;

public class PersonDAO {

    // Ambil ID person dari database (dipake di TransaksiDAO)
    public int getPerson(Person person) throws SQLException{
        int id = -1;
        String sql = "";
        if(person instanceof Kasir) {
           sql = "SELECT p.id, p.nama, p.role, p.nohp, " +
                    "k.username, k.password "+
                    "FROM person p " +
                    "LEFT JOIN kasir k ON p.id = k.kasir_id " +
                    "WHERE k.username = '" + ((Kasir)person).getUsername() + "'";
        } else if(person instanceof Member) {
            sql = "SELECT p.id, p.nama, p.role, p.nohp, " +
                    "m.idmember, m.poin "+
                    "FROM person p "+
                    "LEFT JOIN member m ON p.id = m.member_id " +
                    "WHERE m.idmember = '" + ((Member)person).getIdMember() + "'"; 
        }
        try(Connection conn = PostgreSQLConnection.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql)) 
        {
            if(rs.next()) id = rs.getInt("id");
        }
        return id;
    }

    // Buat proses login: cocokin username sama password pake BCrypt.checkpw
    public Kasir findPerson(String username, String password){
        List<Person> personList = new ArrayList<>();
        Kasir kasir = null;
        
        try { 
            personList = getAllPerson();
            for(Person p: personList) {
                if(p instanceof Kasir) {
                    String uname = ((Kasir) p).getUsername();
                    String hashed = ((Kasir) p).getPassword();
                    // Cek apakah password yang diketik cocok sama hash yang udah kesimpen di database
                    if (uname.equals(username) && hashed != null && hashed.startsWith("$2")
                            && BCrypt.checkpw(password, hashed)) {
                        kasir = (Kasir) p;
                        break;
                    }
                }
            }
        } catch (SQLException s) {
            s.printStackTrace();
        }

        return kasir;
    }

    // Ambil semua data yang role-nya Member aja dari database
    public List<Member> getAllMember() throws SQLException {
        List<Member> personList = new ArrayList<>();

        String sql = "SELECT p.id, p.nama, p.role, p.nohp, " +
                    "m.idmember, m.poin "+
                    "FROM person p " +
                    "LEFT JOIN member m ON p.id = m.member_id " +
                    "WHERE p.role = 'Member' ORDER BY p.id"; 

        try(Connection conn = PostgreSQLConnection.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql)) 
        {
            while (rs.next()) {
                personList.add(new Member (
                        rs.getInt("id"), rs.getString("nama"), 
                        rs.getString("role"), rs.getString("nohp"), 
                        rs.getString("idmember"),
                        rs.getDouble("poin"))); 
            }
        }
        return personList;
    }

    // Ambil semua data yang role-nya Kasir aja dari database
    public List<Kasir> getAllKasir() throws SQLException {
        List<Kasir> personList = new ArrayList<>();

        String sql = "SELECT p.id, p.nama, p.role, p.nohp, " +
                    "k.username, k.password "+
                    "FROM person p " +
                    "LEFT JOIN kasir k ON p.id = k.kasir_id " +
                    "WHERE p.role = 'Kasir' ORDER BY p.id"; 

        try(Connection conn = PostgreSQLConnection.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql)) 
        {
            while (rs.next()) {
                personList.add(new Kasir (
                    rs.getInt("id"), rs.getString("nama"), 
                    rs.getString("role"), rs.getString("nohp"), 
                    rs.getString("username"),
                    rs.getString("password")));
            }
        }
        return personList;
    }

    // Ambil semua data person (gabungan Kasir dan Member) dari database
    public List<Person> getAllPerson() throws SQLException {
        List<Person> personList = new ArrayList<>();

        String sql = "SELECT p.id, p.nama, p.role, p.nohp, " +
                    "k.username, k.password, m.idmember, m.poin "+
                    "FROM person p " +
                    "LEFT JOIN kasir k ON p.id = k.kasir_id " +
                    "LEFT JOIN member m ON p.id = m.member_id ORDER BY p.id"; 

        try(Connection conn = PostgreSQLConnection.getConnection();
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql)) 
        {
            while (rs.next()) {
                String role = rs.getString("role");
                if("Kasir".equals(role)) {
                    personList.add(new Kasir (
                        rs.getInt("id"), rs.getString("nama"), 
                        role, rs.getString("nohp"), 
                        rs.getString("username"),
                        rs.getString("password")));
                } else if("Member".equals(role)) {
                    personList.add(new Member (
                        rs.getInt("id"), rs.getString("nama"), 
                        role, rs.getString("nohp"), 
                        rs.getString("idmember"),
                        rs.getDouble("poin")));
                }
            }
        }
        return personList;
    }

    // Simpan data person baru ke database (tabel person + tabel kasir/member)
    public void savePerson(Person person) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            // Matiin auto-commit biar bisa kontrol transaksi manual
            conn.setAutoCommit(false);
            // Masukin data umum dulu ke tabel person
            String query = "INSERT INTO person (nama, role, nohp) VALUES (?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(
                    query, Statement.RETURN_GENERATED_KEYS);
            pstmt.setString(1, person.getNama());
            pstmt.setString(2, person.getRole());
            pstmt.setString(3, person.getNoHP());
            pstmt.executeUpdate();
            
            int personid;
            // Ambil ID yang baru aja ke-generate buat disambungin ke tabel kasir atau member
            try (ResultSet generatedKeys = pstmt.getGeneratedKeys()) {
                if (generatedKeys.next() && 
                    (personid = generatedKeys.getInt(1)) != -1) {
                    if(person instanceof Kasir) {
                        // Enkripsi password pake BCrypt sebelum disimpen ke database
                        String hashed = BCrypt.hashpw(((Kasir) person).getPassword(), BCrypt.gensalt(12));
                        String subSql = "INSERT INTO kasir (kasir_id, username, password) "+
                                    "VALUES (?, ?, ?)";
                        try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                            subStmt.setInt(1, personid);
                            subStmt.setString(2, ((Kasir) person).getUsername());
                            subStmt.setString(3, hashed);
                            subStmt.executeUpdate();
                        }
                    } else if(person instanceof Member) {
                        String subSql = "INSERT INTO member (member_id, idmember, poin) "+
                                    "VALUES (?, ?, ?)";
                        try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                            subStmt.setInt(1, personid);
                            subStmt.setString(2, ((Member) person).getIdMember());
                            subStmt.setDouble(3, ((Member) person).getPoin());
                            subStmt.executeUpdate();
                        }
                    }
                }
            }
            // Simpan permanen semua perubahan ke database
            conn.commit();
        } 
    }

    // Update data person yang udah ada di database berdasarkan ID-nya
    public void updatePerson(Person person, int id) throws SQLException {
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            // Matiin auto-commit biar bisa kontrol transaksi manual
            conn.setAutoCommit(false);
            // Update data umum di tabel person
            String sql = "UPDATE person set nama = ?, role = ?, nohp = ? WHERE id = ?";    
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, person.getNama());
            pstmt.setString(2, person.getRole());
            pstmt.setString(3, person.getNoHP());
            pstmt.setInt(4, id);
            pstmt.executeUpdate();

            if(person instanceof Kasir) {
                // Hash ulang password barunya pake BCrypt
                String hashed = BCrypt.hashpw(((Kasir) person).getPassword(), BCrypt.gensalt(12));
                String subSql = "UPDATE kasir SET username = ?, password = ? " + 
                                "WHERE kasir_id = ?";
                try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                    subStmt.setString(1, ((Kasir) person).getUsername());
                    subStmt.setString(2, hashed);
                    subStmt.setInt(3, id);
                    subStmt.executeUpdate();
                }
            } else if(person instanceof Member) {
                String subSql = "UPDATE member SET idmember = ? " + 
                                "WHERE member_id = ?";
                try (PreparedStatement subStmt = conn.prepareStatement(subSql)) {
                    subStmt.setString(1, ((Member) person).getIdMember());
                    subStmt.setInt(2, id);
                    subStmt.executeUpdate();
                }
            }

            // Simpan permanen semua perubahan ke database
            conn.commit();
        } 
    }

    // Hapus data person dari database berdasarkan ID
    public void deletePerson(int id) throws SQLException {
        // Karena di database udah pake ON DELETE CASCADE, hapus di tabel person otomatis ngehapus di kasir/member juga
        String sql = "DELETE FROM person WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection()) {
            PreparedStatement stmt = conn.prepareStatement(sql); 
            stmt.setInt(1, id);
            stmt.executeUpdate();
        }
    }
}