package main.java.controller;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import main.java.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import main.java.database.*;

public class ProdukTableController {
    // Daftar pilihan ukuran yang dipake buat produk kategori Pakaian
    private static final String[] UKURAN = {"S", "M", "L", "XL", "ALL SIZE"};

    // Nyambungin komponen UI dari FXML berdasarkan fx:id
    @FXML private TextField idField;
    @FXML private TextField namaField;
    @FXML private ComboBox<String> kategoriComboBox;
    @FXML private TextField hargaField;

    @FXML private TableView<Produk> produkTable;

    // Komponen form tambahan yang berubah-ubah antara Pakaian sama Aksesoris
    private TextField bahanField;
    private final Map<String, TextField> stokUkuranField = new LinkedHashMap<>();
    private TextField jenisField;
    private TextField stokField;
    @FXML private TableColumn<Produk, String> extraColumn = new TableColumn<>("Lainnya");
    // Objek DAO buat ngurus data produk ke database
    private final ProdukDAO produkDAO = new ProdukDAO();
    @FXML private VBox dynamicFormContainer;
    
    // Buat muat ulang isi tabel dari database
    private void refreshTable() {
        try {
            produkTable.setItems(FXCollections.observableArrayList(produkDAO.getAllProduk()));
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

    // Dijalankan otomatis pas halaman pertama kali dibuka
    @FXML
    public void initialize() {
        
        // Atur isi kolom "Lainnya" biar nyesuaiin tipe produknya (Pakaian atau Aksesoris)
        extraColumn.setCellValueFactory(cellData -> {
            Produk p = cellData.getValue();
            if (p instanceof Pakaian) {
                return new SimpleStringProperty("Bahan: " + ((Pakaian) p).getBahan() +
                        ", Stok: " + ((Pakaian) p).getStokPerUkuran());
            } else if (p instanceof Aksesoris) {
                return new SimpleStringProperty("Jenis: " + ((Aksesoris) p).getJenis());
            }
            return new SimpleStringProperty("");
        });
        produkTable.getColumns().add(extraColumn);
        refreshTable();
        createExtraField(kategoriComboBox.getValue(), null);
        
        // Pantau kalau ada baris di tabel yang diklik/dipilih user
        produkTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            dynamicFormContainer.getChildren().clear();
            if (newValue != null) {
                // Masukin data dari baris yang dipilih ke dalam form
                idField.setText(newValue.getId());
                namaField.setText(newValue.getNama());
                kategoriComboBox.setValue(newValue.getKategori());
                hargaField.setText(String.valueOf(newValue.getHarga()));
                // Tambahin field khusus buat Pakaian atau Aksesoris sesuai kategorinya
                createExtraField(newValue.getKategori(), newValue);
            } else {
                // Kosongin form kalau nggak ada baris yang dipilih
                clearForm();
            }
        });
    }

    // Bikin inputan tambahan secara dinamis tergantung kategori yang dipilih
    private void createExtraField(String selectedKategori, Produk p) {
        dynamicFormContainer.getChildren().clear();
        if ("Pakaian".equals(selectedKategori)) {
            Label label1 = new Label("Bahan: ");
            bahanField = new TextField();
            HBox box1 = new HBox(10, label1, bahanField);
            HBox box2 = new HBox(10, new Label("Stok per ukuran: "));
            stokUkuranField.clear();
            // Bikin kotak input stok buat masing-masing ukuran (S, M, L, XL, ALL SIZE)
            for (String ukuran : UKURAN) {
                TextField field = new TextField();
                field.setPrefWidth(55);
                stokUkuranField.put(ukuran, field);
                box2.getChildren().addAll(new Label(ukuran), field);
            }
            if(p != null) {
                Pakaian pakaian = (Pakaian) p;
                bahanField.setText(pakaian.getBahan());
                // Isi angka stok ke masing-masing kotak ukuran kalau lagi mode edit/pilih baris
                for (Map.Entry<String, Integer> e : pakaian.getStokPerUkuran().entrySet()) {
                    if (stokUkuranField.containsKey(e.getKey())) {
                        stokUkuranField.get(e.getKey()).setText(String.valueOf(e.getValue()));
                    }
                }
            }
            dynamicFormContainer.getChildren().addAll(box1, box2);
        } else if ("Aksesoris".equals(selectedKategori)) {
            Label label1 = new Label("Jenis: ");
            jenisField = new TextField();
            HBox box1 = new HBox(10, label1, jenisField);
            Label label2 = new Label("Stok: ");
            stokField = new TextField();
            HBox box2 = new HBox(10, label2, stokField);
            if(p != null) {
                jenisField.setText(((Aksesoris) p).getJenis());
                stokField.setText(String.valueOf(p.getStok()));
            }
            dynamicFormContainer.getChildren().addAll(box1, box2);
        }
    }

    // Dipanggil pas pilihan kategori di ComboBox diganti
    @FXML
    private void handleTypeSelection() {
        String selectedKategori = kategoriComboBox.getValue();
        createExtraField(selectedKategori, null);
    }

    // Ngambil semua nilai dari form terus dijadiin objek Pakaian atau Aksesoris
    private Produk readFormFields() throws NumberFormatException {
        String id = idField.getText().trim();
        String nama = namaField.getText();
        String kategori = kategoriComboBox.getValue();
        double harga = Double.parseDouble(hargaField.getText().trim());
        if("Pakaian".equals(kategori)) {
            Pakaian pakaian = new Pakaian(id, nama, harga, bahanField.getText());
            // Ambil stok dari tiap kotak ukuran yang diisi
            for (Map.Entry<String, TextField> e : stokUkuranField.entrySet()) {
                String isi = e.getValue().getText().trim();
                if (!isi.isEmpty()) {
                    pakaian.tambahStok(e.getKey(), Integer.parseInt(isi));
                }
            }
            return pakaian;
        }
        else if("Aksesoris".equals(kategori)) {
            int stok = Integer.parseInt(stokField.getText().trim());
            return(new Aksesoris(id, nama, harga, stok, jenisField.getText()));
        }
        else return null;
    }

    // Baca inputan form sekaligus ngecek validasinya (harga/stok harus angka & nggak boleh minus)
    private Produk readValidProduk() {
        Produk p;
        try {
            p = readFormFields();
        } catch (NumberFormatException e) {
            showAlert("Input", "Harga dan stok harus berupa angka.");
            return null;
        }
        if (!p.validate()) {
            showAlert("Validasi Produk", "ID, nama wajib diisi; harga dan stok tidak boleh negatif.");
            return null;
        }
        return p;
    }

    // Dipanggil pas tombol Submit diklik buat nambah produk baru
    @FXML
    private void handleSubmit(){
        // Cek dulu biar nama nggak kosong
        if (namaField.getText() == null || namaField.getText().trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Nama tidak boleh kosong!");
            alert.showAndWait();
            return;
        }
        Produk p = readValidProduk();
        if (p == null) return;
        try {
            produkDAO.saveProduk(p);
            refreshTable();
            // Bersihin form lagi setelah data berhasil disimpan
            clearForm();
        }
        catch (Exception e) {
            showError("Submit Error", e.getMessage());
        }
    }

    // Dipanggil pas tombol Update diklik buat ngubah data produk yang udah ada
    @FXML
    private void handleUpdate() {
        // Cek dulu biar nama nggak kosong
        if (namaField.getText() == null || namaField.getText().trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Nama tidak boleh kosong!");
            alert.showAndWait();
            return;
        }
        // 1. Ambil data baris yang lagi dipilih di tabel
        Produk selectedProduk = produkTable.getSelectionModel().getSelectedItem();

        // 2. Pastiin ada baris yang dipilih sebelum lanjut
        if (selectedProduk == null) {
            showAlert("No Selection", "Please select a row in the table to update.");
            return;
        }
        // Cegah biar ID sama kategori produk nggak diubah pas update
        if (!selectedProduk.getKategori().equals(kategoriComboBox.getValue()) ||
            !selectedProduk.getId().equals(idField.getText().trim())) {
            showAlert("Produk", "ID dan kategori produk tidak bisa diubah.");
            return;
        }
        Produk p = readValidProduk();
        if (p == null) return;

        // 3. Tanya konfirmasi dulu ke user sebelum beneran di-update
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to update this record?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();

        if (confirmation.getResult() == ButtonType.YES) {
            try {
                produkDAO.updateProduk(p, selectedProduk.getId());
                refreshTable();
                // Bersihin form lagi setelah selesai update
                clearForm();
            }
            catch (Exception e) {
                showError("Update Error", e.getMessage());
            }
        }
    }

    // Dipanggil pas tombol Delete diklik buat ngapus produk
    @FXML
    private void handleDelete() {
        // 1. Ambil data baris yang lagi dipilih di tabel
        Produk selectedProduk = produkTable.getSelectionModel().getSelectedItem();

        // 2. Pastiin ada baris yang dipilih
        if (selectedProduk == null) {
            showAlert("No Selection", "Please select a row in the table to delete.");
            return;
        }

        // 3. Tanya konfirmasi dulu biar nggak kepencet hapus
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this record?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();
        
        if (confirmation.getResult() == ButtonType.YES) {
            
            // 4. Cek dulu produknya udah pernah terjual atau belum, baru hapus dari database
            try {
                if (produkDAO.isProdukTerjual(selectedProduk.getId())) {
                    showAlert("Delete", "Produk sudah pernah terjual, tidak bisa dihapus.");
                    return;
                }
                produkDAO.deleteProduk(selectedProduk.getId());
                refreshTable();
                // Bersihin form lagi setelah data kehapus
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

    // Ngereset semua isi form balik ke kondisi awal (default Pakaian)
    private void clearForm() {
        idField.clear();
        namaField.clear();
        hargaField.clear();
        kategoriComboBox.setValue("Pakaian");
        createExtraField("Pakaian", null);
    }
}