package main.java.controller;

import java.io.IOException;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import main.java.database.PersonDAO;
import main.java.model.Kasir;

public class LoginController {
    // Komponen input buat username, password, sama label buat nampilin pesan error
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    // Objek DAO buat ngecek data user ke database
    private final PersonDAO personDAO = new PersonDAO();
    
    // Dipanggil pas tombol Login diklik
    @FXML
    public void handleLogin(ActionEvent event) {
        // Ambil teks username (rapihin spasi di awal/akhir) sama password yang diketik
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        Kasir k;

        // Cek kecocokan username kasir dan password-nya ke database (pake BCrypt)
        k = personDAO.findPerson(username, password);
        if(k != null) {
            try {
                // 1. Load tampilan dashboard utama dari file FXML
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/main/resources/main_window.fxml"));
                Parent root = loader.load();

                // Ambil controller dashboard, terus kirim sapaan nama sama data kasir yang login
                DashboardController controller = loader.getController();
                controller.initialize("Hi, " + k.getNama());
                controller.setKasir(k);

                // 2. Bikin jendela (Stage) baru buat nampilin dashboard
                Stage dashboardStage = new Stage();
                dashboardStage.setTitle("Yessci Store");
                dashboardStage.setScene(new Scene(root, 1150, 700));
                dashboardStage.show();

                // 3. Ambil jendela login yang sekarang, terus tutup biar nggak numpuk
                Stage currentStage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                currentStage.close();

                // Atur konfirmasi pas user nyoba nutup jendela dashboard (klik tombol X)
                dashboardStage.setOnCloseRequest(e -> {
                    Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                    alert.setTitle("Exit Application");
                    alert.setHeaderText("Application will exit...");
                    alert.setContentText("Are you sure you want to exit and close all windows?");

                    // Tampilin kotak dialog konfirmasi dan tunggu jawaban user
                    var result = alert.showAndWait();
                    
                    if (result.isPresent() && result.get() == ButtonType.OK) {
                        // Kalau user klik OK, tutup seluruh aplikasi
                        Platform.exit();
                    } else {
                        // Kalau batal, tahan jendelanya biar nggak jadi ketutup
                        e.consume();
                    }
                });

            } catch (IOException e) {
                // Kalau gagal load file FXML, cetak error-nya di console
                e.printStackTrace();
            }
        } else {
            // Kalau username atau password nggak cocok, tampilin pesan salah di label
            errorLabel.setText("Username atau password salah.");
        }
    }
}