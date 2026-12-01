package main.java.controller;

import java.sql.SQLException;
import main.java.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import main.java.database.*;

public class PersonTableController {
    // Nyambungin komponen UI dari FXML berdasarkan fx:id
    @FXML private TextField namaField;
    @FXML private ComboBox<String> roleComboBox;
    @FXML private TextField noHPField;

    @FXML private TableView<Person> personTable;

    // Komponen form tambahan yang berubah-ubah antara Kasir sama Member
    private TextField usernameField;
    private PasswordField passwordField;
    private TextField idMemberField;
    private Label poinLabel;
    @FXML private TableColumn<Person, String> extraColumn = new TableColumn<>("Lainnya");
    // Objek DAO buat ngurus data person ke database
    private final PersonDAO personDAO = new PersonDAO();
    @FXML private VBox dynamicFormContainer;
    
    // Buat muat ulang isi tabel dari database
    private void refreshTable() {
        try {
            personTable.setItems(FXCollections.observableArrayList(personDAO.getAllPerson()));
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
        
        // Atur isi kolom "Lainnya" biar nyesuaiin tipe objeknya (Kasir atau Member)
        extraColumn.setCellValueFactory(cellData -> {
            Person p = cellData.getValue();
            if (p instanceof Kasir) {
                return new SimpleStringProperty("Username: " + ((Kasir) p).getUsername());
            } else if (p instanceof Member) {
                return new SimpleStringProperty("ID Member: " + ((Member) p).getIdMember() +
                        ", Poin: " + ((Member) p).getPoin());
            }
            return new SimpleStringProperty("");
        });
        personTable.getColumns().add(extraColumn);
        refreshTable();
        createExtraField(roleComboBox.getValue(),null);
        
        // Pantau kalau ada baris di tabel yang diklik/dipilih user
        personTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            dynamicFormContainer.getChildren().clear();
            if (newValue != null) {
                // Masukin data dari baris yang dipilih ke dalam form
                namaField.setText(newValue.getNama());
                roleComboBox.setValue(newValue.getRole());
                noHPField.setText(newValue.getNoHP());
                // Tambahin field khusus buat Kasir atau Member sesuai role-nya
                createExtraField(newValue.getRole(), newValue);
            } else {
                // Kosongin form kalau nggak ada baris yang dipilih
                clearForm();
            }
        });
    }

    // Bikin inputan tambahan secara dinamis tergantung role yang dipilih
    private void createExtraField(String selectedRole, Person p) {
        dynamicFormContainer.getChildren().clear();
        if ("Kasir".equals(selectedRole)) {
            Label label1 = new Label("Username: ");
            usernameField = new TextField();
            usernameField.setPromptText("contoh: nama@yessci.com");
            HBox box1 = new HBox(10, label1, usernameField);
            Label label2 = new Label("Password: ");
            passwordField = new PasswordField();
            // Password di database bentuknya hash BCrypt, jadi nggak ditampilin lagi di sini
            passwordField.setPromptText("wajib diisi saat Submit / Update");
            HBox box2 = new HBox(10, label2, passwordField);
            if(p != null) {
                usernameField.setText(((Kasir) p).getUsername());
            }
            dynamicFormContainer.getChildren().addAll(box1,box2);
        } else if ("Member".equals(selectedRole)) {
            Label label1 = new Label("ID Member: ");
            idMemberField = new TextField();
            idMemberField.setPromptText("contoh: M003");
            HBox box1 = new HBox(10, label1, idMemberField);
            Label label2 = new Label("Poin: ");
            poinLabel = new Label("0.0");
            HBox box2 = new HBox(10, label2, poinLabel);
            if(p != null) {
                idMemberField.setText(((Member) p).getIdMember());
                poinLabel.setText(String.valueOf(((Member) p).getPoin()));
            }
            dynamicFormContainer.getChildren().addAll(box1, box2);
        }
    }

    // Dipanggil pas pilihan role di ComboBox diganti
    @FXML
    private void handleTypeSelection() {
        String selectedRole = roleComboBox.getValue();
        createExtraField(selectedRole, null);
    }

    // Ngambil semua nilai dari form terus dijadiin objek Kasir atau Member
    private Person readFormFields() {
        String nama = namaField.getText();
        String role = roleComboBox.getValue();
        String noHP = noHPField.getText();
        if("Kasir".equals(role)) {
            String newUsername = usernameField.getText();
            String newPassword = passwordField.getText();
            return(new Kasir(-1, nama, role, noHP, newUsername, newPassword));            
        }
        else if("Member".equals(role)) {
            String newIdMember = idMemberField.getText();
            double poin = Double.parseDouble(poinLabel.getText());
            return(new Member(-1, nama, role, noHP, newIdMember, poin));
        }
        else return null;
    }

    // Ngecek validasi input sesuai aturan masing-masing (Kasir atau Member)
    private boolean isValid(Person p) {
        if (!p.validate()) {
            if (p instanceof Kasir) {
                showAlert("Validasi Kasir", "Username harus berupa email.\n" +
                        "Password 8-20 karakter: minimal 1 angka, 1 huruf kecil, " +
                        "1 huruf besar, 1 karakter spesial, tanpa spasi.");
            } else {
                showAlert("Validasi Member", "No HP harus berupa angka, maksimal 13 digit.");
            }
            return false;
        }
        return true;
    }

    // Dipanggil pas tombol Submit diklik buat nambah data baru
    @FXML
    private void handleSubmit(){
        // Cek dulu biar nama nggak kosong
        if (namaField.getText() == null || namaField.getText().trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Nama tidak boleh kosong!");
            alert.showAndWait();
            return;
        }
        Person p = readFormFields();
        if (!isValid(p)) return;
        try {
            personDAO.savePerson(p);
            refreshTable();
            // Bersihin form lagi setelah data berhasil disimpan
            clearForm();
        }
        catch (Exception e) {
            showError("Submit Error", e.getMessage());
        }
    }

    // Dipanggil pas tombol Update diklik buat ngubah data yang udah ada
    @FXML
    private void handleUpdate() {
        // Cek dulu biar nama nggak kosong
        if (namaField.getText() == null || namaField.getText().trim().isEmpty()) {
            Alert alert = new Alert(Alert.AlertType.WARNING, "Nama tidak boleh kosong!");
            alert.showAndWait();
            return;
        }
        // 1. Ambil data baris yang lagi dipilih di tabel
        Person selectedPerson = personTable.getSelectionModel().getSelectedItem();

        // 2. Pastiin ada baris yang dipilih sebelum lanjut
        if (selectedPerson == null) {
            showAlert("No Selection", "Please select a row in the table to update.");
            return;
        }
        // Cegah biar role Kasir/Member nggak diubah pas update
        if (!selectedPerson.getRole().equals(roleComboBox.getValue())) {
            showAlert("Role", "Role Kasir/Member tidak bisa diubah.");
            return;
        }
        Person p = readFormFields();
        if (!isValid(p)) return;

        // 3. Tanya konfirmasi dulu ke user sebelum beneran di-update
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to update this record?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();

        if (confirmation.getResult() == ButtonType.YES) {
            try {
                personDAO.updatePerson(p, selectedPerson.getId());
                refreshTable();
                // Bersihin form lagi setelah selesai update
                clearForm();
            }
            catch (Exception e) {
                showError("Update Error", e.getMessage());
            }
        }
    }

    // Dipanggil pas tombol Delete diklik buat ngapus data
    @FXML
    private void handleDelete() {
        // 1. Ambil data baris yang lagi dipilih di tabel
        Person selectedPerson = personTable.getSelectionModel().getSelectedItem();

        // 2. Pastiin ada baris yang dipilih
        if (selectedPerson == null) {
            showAlert("No Selection", "Please select a row in the table to delete.");
            return;
        }

        // 3. Tanya konfirmasi dulu biar nggak kepencet hapus
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this record?", ButtonType.YES, ButtonType.NO);
        confirmation.showAndWait();
        
        if (confirmation.getResult() == ButtonType.YES) {
            
            // 4. Hapus datanya dari database
            try {
                personDAO.deletePerson(selectedPerson.getId());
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

    // Ngereset semua isi form balik ke kondisi awal (default Kasir)
    private void clearForm() {
        namaField.clear();
        noHPField.clear();
        roleComboBox.setValue("Kasir");
        createExtraField("Kasir", null);
    }
}