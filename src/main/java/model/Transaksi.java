package main.java.model;

import java.time.LocalDateTime;
import java.util.ArrayList;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

public class Transaksi {
    // Data utama transaksi
    private int id;
    private final StringProperty idTransaksi = new SimpleStringProperty();
    private final ObjectProperty<LocalDateTime> tanggal = new SimpleObjectProperty<>();
    // Daftar barang, ukuran, jumlah beli, kasir, sama member yang terhubung ke transaksi ini
    private ArrayList<Produk> listBelanja = new ArrayList<>();
    private ArrayList<String> detailUkuran = new ArrayList<>();
    private ArrayList<Integer> jumlahBeli = new ArrayList<>();
    private final ObjectProperty<Kasir> kasir = new SimpleObjectProperty<>();
    private final ObjectProperty<Member> member = new SimpleObjectProperty<>();
    // Data pembayaran
    private final DoubleProperty totalBayar = new SimpleDoubleProperty();
    private final StringProperty metodePembayaran = new SimpleStringProperty();
    private final DoubleProperty uangDibayar = new SimpleDoubleProperty();
    private final DoubleProperty kembalian = new SimpleDoubleProperty();

    // Constructor buat bikin objek Transaksi baru
    public Transaksi(int id, String idTransaksi, LocalDateTime tanggal, 
        Kasir kasir, Member member) 
    {
        setId(id);
        setIdTransaksi(idTransaksi);
        setTanggal(tanggal);
        setKasir(kasir);
        setMember(member);
    }

    // Getter dan setter buat ID
    public int getId() { return id; }
    public void setId(int id) { this.id = id;}

    // Getter, setter, sama property JavaFX buat ID Transaksi
    public StringProperty idTransaksiProperty() { return idTransaksi; }
    public String getIdTransaksi() { return idTransaksi.get(); }
    public void setIdTransaksi(String value) { idTransaksi.set(value); }

    // Getter, setter, sama property JavaFX buat tanggal transaksi
    public ObjectProperty<LocalDateTime> tanggalProperty() { return tanggal; }
    public LocalDateTime getTanggal() { return tanggal.get(); }
    public void setTanggal(LocalDateTime value) { tanggal.set(value); }

    // Getter buat ngambil daftar barang, ukuran, dan jumlah belinya
    public ArrayList<Produk> getListBelanja() { return listBelanja; }
    public ArrayList<String> getDetailUkuran() { return detailUkuran; }
    public ArrayList<Integer> getJumlahBeli() { return jumlahBeli; }

    // Getter, setter, sama property JavaFX buat kasir
    public ObjectProperty<Kasir> kasirProperty() { return kasir; }
    public Kasir getKasir() { return kasir.get(); }
    public void setKasir(Kasir value) { kasir.set(value); }

    // Getter, setter, sama property JavaFX buat member
    public ObjectProperty<Member> memberProperty() { return member; }
    public Member getMember() { return member.get(); }
    public void setMember(Member value) { member.set(value); }

    // Getter, setter, sama property JavaFX buat total bayar
    public DoubleProperty totalBayarProperty() { return totalBayar; }
    public double getTotalBayar() { return totalBayar.get(); }
    public void setTotalBayar(double value) { totalBayar.set(value); }

    // Getter, setter, sama property JavaFX buat metode pembayaran
    public StringProperty metodePembayaranProperty() { return metodePembayaran; }
    public String getMetodePembayaran() { return metodePembayaran.get(); }
    public void setMetodePembayaran(String value) { metodePembayaran.set(value); }

    // Getter, setter, sama property JavaFX buat uang yang dibayar
    public DoubleProperty uangDibayarProperty() { return uangDibayar; }
    public double getUangDibayar() { return uangDibayar.get(); }
    public void setUangDibayar(double value) { uangDibayar.set(value); }

    // Getter, setter, sama property JavaFX buat uang kembalian
    public DoubleProperty kembalianProperty() { return kembalian; }
    public double getKembalian() { return kembalian.get(); }
    public void setKembalian(double value) { kembalian.set(value); }

    // Tambah produk ke keranjang; kalau produk dan ukurannya sama, jumlahnya tinggal digabung
    public void addProduk(Produk produk, String ukuran, int jumlah) {
        for (int i = 0; i < listBelanja.size(); i++) {
            if (listBelanja.get(i).getId().equals(produk.getId()) && detailUkuran.get(i).equals(ukuran)) {
                jumlahBeli.set(i, jumlahBeli.get(i) + jumlah);
                return;
            }
        }
        listBelanja.add(produk);
        detailUkuran.add(ukuran);
        jumlahBeli.add(jumlah);
    }

    // Hapus satu item dari keranjang berdasarkan urutan index-nya
    public void hapusProduk(int index) {
        listBelanja.remove(index);
        detailUkuran.remove(index);
        jumlahBeli.remove(index);
    }

    // Cek berapa jumlah barang (produk + ukuran tertentu) yang udah masuk di keranjang
    public int getJumlahDiKeranjang(Produk produk, String ukuran) {
        for (int i = 0; i < listBelanja.size(); i++) {
            if (listBelanja.get(i).getId().equals(produk.getId()) && detailUkuran.get(i).equals(ukuran)) {
                return jumlahBeli.get(i);
            }
        }
        return 0;
    }

    // Hitung total harga semua barang di keranjang sebelum kena diskon
    public double hitungSubtotal() {
        double subtotal = 0;
        for (int i = 0; i < listBelanja.size(); i++) {
            subtotal += listBelanja.get(i).getHarga() * jumlahBeli.get(i);
        }
        return subtotal;
    }

    // Hitung potongan harga lewat interface Diskon punya Member (kalau bukan member, diskon 0)
    public double hitungDiskon() {
        if (getMember() != null) {
            return getMember().hitungDiskon(hitungSubtotal());
        }
        return 0;
    }

    // Hitung total akhir yang harus dibayar (subtotal dikurangi diskon)
    public double hitungTotal() {
        setTotalBayar(hitungSubtotal() - hitungDiskon());
        return getTotalBayar();
    }

    // Hitung total keseluruhan jumlah barang yang dibeli
    public int hitungTotalQty() {
        int qty = 0;
        for (int j : jumlahBeli) {
            qty += j;
        }
        return qty;
    }

    // Proses pembayaran: kalau Tunai uangnya harus cukup, kalau QRIS/Kartu otomatis dibayar pas
    public boolean prosesPembayaran(String metode, double uang) {
        hitungTotal();
        if (!metode.equals("Tunai")) {
            uang = getTotalBayar();
        }
        if (uang < getTotalBayar()) {
            return false;
        }
        setMetodePembayaran(metode);
        setUangDibayar(uang);
        setKembalian(uang - getTotalBayar());
        return true;
    }

    // Format teks bawaan pas objek Transaksi ditampilin sebagai String
    @Override
    public String toString() {
        return getIdTransaksi();
    }
}