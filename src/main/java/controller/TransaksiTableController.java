package main.java.controller;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

import main.java.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.converter.LocalDateTimeStringConverter;
import main.java.database.*;

public class TransaksiTableController implements Invoice{
    // Nyambungin komponen UI dari FXML berdasarkan fx:id
    @FXML private TextField idTransaksiField;
    @FXML private ComboBox<Kasir> kasirComboBox;
    @FXML private CheckBox memberCheckBox;
    @FXML private ComboBox<Member> memberComboBox;
    @FXML private ComboBox<Produk> produkComboBox;
    @FXML private ComboBox<String> ukuranComboBox;
    @FXML private TextField jumlahField;
    @FXML private ListView<String> keranjangListView;
    @FXML private Label subtotalLabel;
    @FXML private Label diskonLabel;
    @FXML private Label totalLabel;
    @FXML private ComboBox<String> metodeComboBox;
    @FXML private TextField uangField;
    @FXML private TableView<Transaksi> transaksiTable = new TableView<>();
    @FXML private TableColumn<Transaksi, String> tanggalColumn;
    @FXML private TableColumn<Transaksi, String> produkList;
    @FXML private TableColumn<Transaksi, String> totalColumn;

    // Objek DAO buat ngurus data transaksi, person, sama produk ke database
    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final PersonDAO personDAO = new PersonDAO();
    private final ProdukDAO produkDAO = new ProdukDAO();

    private Transaksi keranjang;   // Transaksi yang lagi diisi di keranjang
    
    // Buat muat ulang isi tabel transaksi, daftar produk, sama daftar member dari database
    private void refreshTable() {
        try {
            transaksiTable.setItems(FXCollections.observableArrayList(transaksiDAO.getAllTransaksi()));
            produkComboBox.setItems(FXCollections.observableArrayList(produkDAO.getAllProduk()));
            memberComboBox.setItems(FXCollections.observableArrayList(personDAO.getAllMember()));
        } catch (SQLException e) {
            showError("Database Error", e.getMessage());
        }
    }

    // Nampilin popup pesan error kalau ada masalah
    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Dipanggil dari DashboardController buat otomatis milih kasir yang lagi login
    public void setKasir(Kasir kasir) {
        if (kasir == null) return;
        int index = 0;
        for (Kasir k : kasirComboBox.getItems()) {
            if(k.getUsername().equals(kasir.getUsername())) {
                kasirComboBox.getSelectionModel().select(index);
                break;
            }
            ++index;
        }
    }

    // Dijalankan otomatis pas halaman transaksi pertama kali dibuka
    @FXML
    public void initialize() {
        try {
            // Isi pilihan kasir dari database, terus pilih yang paling atas sebagai default
            kasirComboBox.setItems(FXCollections.observableArrayList(personDAO.getAllKasir()));
            kasirComboBox.getSelectionModel().selectFirst();
        } catch (SQLException e) {
            showError("Database Error", e.getMessage());
        }

        // Siapin pilihan metode pembayaran
        metodeComboBox.setItems(FXCollections.observableArrayList("Tunai", "QRIS", "Kartu Debit/Kredit"));
        metodeComboBox.setValue("Tunai");
        // Kotak input uang cuma aktif kalau metode bayarnya "Tunai"
        metodeComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            uangField.setDisable(!"Tunai".equals(newValue));
            if (!"Tunai".equals(newValue)) uangField.clear();
        });

        // Pilihan member cuma bisa diklik kalau checkbox member dicentang
        memberComboBox.setDisable(true);
        memberCheckBox.selectedProperty().addListener((observable, oldValue, newValue) -> {
            memberComboBox.setDisable(!newValue);
            if (!newValue) memberComboBox.setValue(null);
            tampilkanKeranjang();
        });
        // Hitung ulang keranjang tiap kali member diganti (ngaruh ke diskon)
        memberComboBox.valueProperty().addListener((observable, oldValue, newValue) -> tampilkanKeranjang());

        // Pilihan ukuran cuma aktif buat produk kategori Pakaian, dan cuma nampilin ukuran yang stoknya masih ada
        produkComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            ukuranComboBox.getItems().clear();
            if (newValue instanceof Pakaian) {
                Pakaian pakaian = (Pakaian) newValue;
                for (String ukuran : pakaian.getStokPerUkuran().keySet()) {
                    if (pakaian.getStokUkuran(ukuran) > 0) ukuranComboBox.getItems().add(ukuran);
                }
                ukuranComboBox.setDisable(false);
            } else {
                ukuranComboBox.setDisable(true);
            }
        });

        // Format tampilan kolom tanggal di tabel
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        tanggalColumn.setCellValueFactory(cellData -> new SimpleStringProperty(
                cellData.getValue().getTanggal() == null ? "" : cellData.getValue().getTanggal().format(formatter)));
        // Format isi kolom daftar belanja biar enak dibaca (contoh: P001(M) x2)
        produkList.setCellValueFactory(cellData -> {
            Transaksi t = cellData.getValue();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < t.getListBelanja().size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(t.getListBelanja().get(i).getId());
                if (!t.getDetailUkuran().get(i).equals("-")) sb.append("(").append(t.getDetailUkuran().get(i)).append(")");
                sb.append(" x").append(t.getJumlahBeli().get(i));
            }
            return new SimpleStringProperty(sb.toString());
        });
        // Format kolom total bayar jadi format Rupiah
        totalColumn.setCellValueFactory(cellData -> new SimpleStringProperty(rupiah(cellData.getValue().getTotalBayar())));
        refreshTable();
        clearForm();
    }

    // Dipanggil pas tombol Tambah Produk ke keranjang diklik
    @FXML
    private void handleTambahProduk() {
        Produk p = produkComboBox.getValue();
        if (p == null) {
            showAlert("Produk", "Pilih produk terlebih dahulu.");
            return;
        }
        int jumlah;
        try {
            jumlah = Integer.parseInt(jumlahField.getText().trim());
        } catch (NumberFormatException e) {
            showAlert("Jumlah", "Jumlah harus berupa angka.");
            return;
        }
        if (jumlah <= 0) {
            showAlert("Jumlah", "Jumlah minimal 1.");
            return;
        }
        String ukuran = "-";
        int stokTersedia = p.getStok();
        // Kalau produknya Pakaian, wajib pilih ukuran dulu terus cek stok ukuran itu
        if (p instanceof Pakaian) {
            ukuran = ukuranComboBox.getValue();
            if (ukuran == null) {
                showAlert("Ukuran", "Pilih ukuran untuk " + p.getNama() + ".");
                return;
            }
            stokTersedia = ((Pakaian) p).getStokUkuran(ukuran);
        }
        // Pastiin jumlah yang mau dibeli ditambah yang udah ada di keranjang nggak melebihi stok
        if (keranjang.getJumlahDiKeranjang(p, ukuran) + jumlah > stokTersedia) {
            showAlert("Stok", "Stok " + p.getNama() + " tidak cukup. Sisa stok: " + stokTersedia);
            return;
        }
        // Masukin produk ke keranjang, balikin jumlah ke 1, terus update tampilan keranjang
        keranjang.addProduk(p, ukuran, jumlah);
        jumlahField.setText("1");
        tampilkanKeranjang();
    }

    // Dipanggil pas tombol Hapus dari keranjang diklik
    @FXML
    private void handleHapusProduk() {
        int index = keranjangListView.getSelectionModel().getSelectedIndex();
        if (index < 0) {
            showAlert("Keranjang", "Pilih item di keranjang yang akan dihapus.");
            return;
        }
        keranjang.hapusProduk(index);
        tampilkanKeranjang();
    }

    // Nampilin isi keranjang ke ListView sekaligus ngitung ulang subtotal, diskon, dan total
    private void tampilkanKeranjang() {
        if (keranjang == null) return;
        keranjang.setMember(memberCheckBox.isSelected() ? memberComboBox.getValue() : null);
        ObservableList<String> items = FXCollections.observableArrayList();
        for (int i = 0; i < keranjang.getListBelanja().size(); i++) {
            Produk p = keranjang.getListBelanja().get(i);
            String ukuran = keranjang.getDetailUkuran().get(i);
            int jumlah = keranjang.getJumlahBeli().get(i);
            items.add(p.getNama() + (ukuran.equals("-") ? "" : " (" + ukuran + ")") +
                    " x" + jumlah + "  =  " + rupiah(p.getHarga() * jumlah));
        }
        keranjangListView.setItems(items);
        subtotalLabel.setText(rupiah(keranjang.hitungSubtotal()));
        diskonLabel.setText(rupiah(keranjang.hitungDiskon()));
        totalLabel.setText(rupiah(keranjang.hitungTotal()));
    }

    // Ngambil data dari form buat dilengkapin ke objek Transaksi sebelum disimpan
    private Transaksi readFormFields() {
        String idTransaksi = idTransaksiField.getText();
        Kasir kasir = kasirComboBox.getValue();
        Member member = memberCheckBox.isSelected() ? memberComboBox.getValue() : null;
        keranjang.setIdTransaksi(idTransaksi);
        keranjang.setTanggal(LocalDateTime.now());
        keranjang.setKasir(kasir);
        keranjang.setMember(member);
        return keranjang;
    }

    // Dipanggil pas tombol Submit / Bayar diklik
    @FXML
    private void handleSubmit(){
        // Cek dulu biar ID Transaksi nggak kosong
        if (idTransaksiField.getText() == null || idTransaksiField.getText().trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "ID Transaksi tidak boleh kosong!");
            alert.showAndWait();
            return;
        }
        // Cek keranjang nggak boleh kosong
        if (keranjang.getListBelanja().isEmpty()) {
            showAlert("Keranjang", "Keranjang masih kosong.");
            return;
        }
        // Kalau checkbox member dicentang, harus ada member yang dipilih
        if (memberCheckBox.isSelected() && memberComboBox.getValue() == null) {
            showAlert("Member", "Pilih member terlebih dahulu.");
            return;
        }
        Transaksi t = readFormFields();
        double uang = 0;
        // Kalau bayar tunai, ambil nominal uang yang diketik user
        if ("Tunai".equals(metodeComboBox.getValue())) {
            try {
                uang = Double.parseDouble(uangField.getText().trim());
            } catch (NumberFormatException e) {
                showAlert("Pembayaran", "Masukkan jumlah uang tunai.");
                return;
            }
        }
        // Cek apakah uangnya cukup buat bayar total belanja
        if (!t.prosesPembayaran(metodeComboBox.getValue(), uang)) {
            showAlert("Pembayaran", "Uang tunai kurang dari total " + rupiah(t.getTotalBayar()));
            return;
        }
         
        try {
            // Simpan transaksi ke database
            transaksiDAO.saveTransaksi(t);
            String idBaru = t.getIdTransaksi();
            refreshTable();
            // Bersihin form buat transaksi berikutnya
            clearForm();
            // Otomatis pilih baris transaksi yang baru aja disimpan, terus cetak struknya
            for (Transaksi row : transaksiTable.getItems()) {
                if (row.getIdTransaksi().equals(idBaru)) {
                    transaksiTable.getSelectionModel().select(row);
                    break;
                }
            }
            generateInvoice();
        }
        catch (Exception e) {
            showError("Submit Error", e.getMessage());
            refreshTable();
        }
    }

    // Dipanggil pas tombol Delete diklik buat ngapus transaksi
    @FXML
    private void handleDelete() {
        // 1. Ambil baris transaksi yang lagi dipilih di tabel
        Transaksi selectedTransaksi = transaksiTable.getSelectionModel().getSelectedItem();

        // 2. Pastiin ada baris yang dipilih
        if (selectedTransaksi == null) {
            showAlert("No Selection", "Please select a row in the table to delete.");
            return;
        }

        // 3. Tanya konfirmasi dulu biar nggak kepencet hapus
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this record?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();
        
        if (confirmation.getResult() == ButtonType.YES) {
            
            // 4. Hapus dari database (stok produk dan poin member otomatis dibalikin)
            try {
                transaksiDAO.deleteTransaksi(selectedTransaksi);
                refreshTable();
                // Bersihin form lagi setelah selesai hapus
                clearForm();
            }
            catch (Exception e) {
                showError("Delete Error", e.getMessage());
            }
        }
    }

    // Nampilin popup informasi biasa ke user
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // Ngereset form transaksi balik ke awal dan bikin ID transaksi baru
    private void clearForm() {
        keranjang = new Transaksi(-1, "", null, kasirComboBox.getValue(), null);
        try {
            idTransaksiField.setText(transaksiDAO.generateIdTransaksi());
        } catch (SQLException e) {
            idTransaksiField.clear();
        }
        memberCheckBox.setSelected(false);
        produkComboBox.setValue(null);
        jumlahField.setText("1");
        uangField.clear();
        metodeComboBox.setValue("Tunai");
        tampilkanKeranjang();
    }

    // Format angka jadi tulisan Rupiah (contoh: Rp 50,000)
    private String rupiah(double nilai) {
        return String.format("Rp %,.0f", nilai);
    }

    // Implementasi dari interface Invoice: cetak struk transaksi yang dipilih di tabel
    @Override
    public void generateInvoice() {
        Transaksi t = transaksiTable.getSelectionModel().getSelectedItem();
        if (t == null) {
            showAlert("No Selection", "Pilih transaksi di tabel untuk mencetak struk.");
            return;
        }
        WebView webView = new WebView();

        // 1. Bikin isi HTML struk secara dinamis sesuai data transaksi
        String dynamicHtml = generateInvoiceHtml(t);

        // 2. Masukin HTML tadi ke WebView buat ditampilin dan dicetak
        webView.getEngine().loadContent(dynamicHtml);
        Stage primaryStage = new Stage();
        Scene scene = new Scene(webView, 450, 680);
        primaryStage.setTitle("Invoice " + t.getIdTransaksi());
        primaryStage.setScene(scene);
        primaryStage.show();
        printWebView(webView, primaryStage);
    }

    // Munculin dialog print bawaan OS buat nge-print isi WebView
    public void printWebView(WebView webView, Window ownerWindow) {
        PrinterJob job = PrinterJob.createPrinterJob();
        
        // PrinterJob bakal null kalau di komputer belum ada printer yang terpasang
        if (job != null) {
            // Tampilin dialog pilihan printer ke user
            boolean proceed = job.showPrintDialog(ownerWindow);
            
            if (proceed) {
                WebEngine engine = webView.getEngine();
                engine.print(job);
                job.endJob();
            }
        }
    }

    // Ngisi template HTML invoice dengan data transaksi yang asli
    @SuppressWarnings("resource")
    private String generateInvoiceHtml(Transaksi t) {
        try {
            // Ambil file template invoice.html dari folder resources
            InputStream inputStream = getClass().getResourceAsStream("/main/resources/invoice.html");
            if (inputStream == null) {
                return "<html><body><h1>Error: Template not found</h1></body></html>";
            }

            String template = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))
                    .lines()
                    .collect(Collectors.joining("\n"));

            String invoiceNum = t.getIdTransaksi();
            // 1. Atur format tanggal dan jam buat di struk
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");
            // 2. Ubah LocalDateTime jadi String pake converter JavaFX
            LocalDateTimeStringConverter converter = new LocalDateTimeStringConverter(formatter, formatter);
            String date = converter.toString(t.getTanggal());
            String customerName = (t.getMember() == null) ? "-" : t.getMember().toString();
            String sellerName = (t.getKasir() == null) ? "-" : t.getKasir().getNama();

            // Susun baris-baris tabel HTML buat tiap barang yang dibeli
            StringBuilder rowsBuilder = new StringBuilder();
            for (int i = 0; i < t.getListBelanja().size(); i++) {
                Produk item = t.getListBelanja().get(i);
                String ukuran = t.getDetailUkuran().get(i).equals("-") ? "" : "." + t.getDetailUkuran().get(i);
                int jumlah = t.getJumlahBeli().get(i);
                String rows = "<tr><td>" + (i + 1) + "</td><td>" + item.getId() + "-" + item.getNama() + ukuran +
                            "<br>" + jumlah + " x " + angka(item.getHarga()) +
                            "</td><td class=\"kanan\">" + angka(item.getHarga() * jumlah) + "</td></tr>";
                rowsBuilder.append(rows);
            }

            double subtotal = t.hitungSubtotal();
            // Ganti semua placeholder {{...}} di template HTML pake data transaksi asli
            template = template.replace("{{invoiceNumber}}", invoiceNum);
            template = template.replace("{{date}}", date);
            template = template.replace("{{customerName}}", customerName);
            template = template.replace("{{sellerName}}", sellerName);
            template = template.replace("{{itemRows}}", rowsBuilder.toString());
            template = template.replace("{{qty}}", String.valueOf(t.hitungTotalQty()));
            template = template.replace("{{subtotal}}", angka(subtotal));
            template = template.replace("{{diskon}}", angka(subtotal - t.getTotalBayar()));
            template = template.replace("{{totalAmount}}", angka(t.getTotalBayar()));
            template = template.replace("{{metode}}", t.getMetodePembayaran());
            template = template.replace("{{bayar}}", angka(t.getUangDibayar()));
            template = template.replace("{{kembalian}}", angka(t.getKembalian()));

            return template;

        } catch (Exception e) {
            e.printStackTrace();
            return "<html><body><h1>Error generating invoice</h1></body></html>";
        }
    }

    // Format angka desimal 2 angka di belakang koma buat tampilan di struk
    private String angka(double nilai) {
        return String.format("%,.2f", nilai);
    }
}