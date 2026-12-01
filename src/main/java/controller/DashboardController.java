package main.java.controller;

import java.io.IOException;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;
import main.java.model.Kasir;

public class DashboardController {
    // Label buat nampilin nama atau info user yang lagi login
    @FXML
    private Label loggedUser = new Label();

    // Wadah utama buat nampung tab-tab yang dibuka
    @FXML
    private TabPane mainTabPane;

    // Nyimpen data kasir yang lagi login (nanti dipake di Manage Transaksi)
    private Kasir kasir;

    // Setter buat ngisi data kasir dari halaman login
    public void setKasir(Kasir kasir) {
        this.kasir = kasir;
    }

    // Dipanggil pas tombol/menu Manage Person diklik
    @FXML
    private void showPersonView(ActionEvent event) {
        openOrSelectTab("Manage Person", personTab());
    }

    // Dipanggil pas tombol/menu Manage Produk diklik
    @FXML
    private void showProdukView(ActionEvent event) {
        openOrSelectTab("Manage Produk", produkTab());
    }

    // Dipanggil pas tombol/menu Manage Transaksi diklik
    @FXML
    private void showTransaksiView(ActionEvent event) {
        openOrSelectTab("Manage Transaksi", transaksiTab());
    }

    // Buka tab baru, atau langsung pindah ke tab-nya kalau udah kebuka sebelumnya
    private void openOrSelectTab(String title, Parent content) {
        // Cek dulu satu-satu tab yang udah ada
        for (Tab tab : mainTabPane.getTabs()) {
            if (tab.getText().equals(title)) {
                // Kalau ketemu yang judulnya sama, langsung pilih tab itu aja
                mainTabPane.getSelectionModel().select(tab);
                return;
            }
        }

        // Kalau belum ada, baru bikin tab baru terus tampilin
        Tab newTab = new Tab(title);
        newTab.setContent(content);
        mainTabPane.getTabs().add(newTab);
        mainTabPane.getSelectionModel().select(newTab);
    }

    // Buat nampilin detail user yang login ke label di dashboard
    @FXML
    public void initialize(String userDetail) {
        loggedUser.setText(userDetail);
    }

    // Dipanggil pas tombol Logout diklik
    @FXML
    public void LogoutTab(ActionEvent event) throws Exception{
        
        // Siapin tampilan form login lagi
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/main/resources/login_form.fxml"));
        Parent root = loader.load();
        
        // Bikin jendela (stage) baru buat halaman login
        Stage loginStage = new Stage();
        loginStage.setTitle("Kasir Login");
        loginStage.setScene(new Scene(root, 420, 380));
        loginStage.show();

        // Ambil jendela dashboard yang sekarang lagi kebuka, terus tutup
        Stage currentStage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        currentStage.close();
    }

    // Load tampilan tabel person dari file FXML-nya
    @FXML 
    private Parent personTab() {
        try {
            // Ambil file FXML person_table
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/main/resources/person_table.fxml"));
            Parent tabRoot = loader.load();

            return tabRoot;
        } catch (IOException e) {
            // Kalau gagal load file, cetak error-nya di console
            e.printStackTrace();
            return null;
        }
    }

    // Load tampilan tabel produk dari file FXML-nya
    @FXML 
    private Parent produkTab() {
        try {
            // Ambil file FXML produk_table
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/main/resources/produk_table.fxml"));
            Parent tabRoot = loader.load();

            return tabRoot;
        } catch (IOException e) {
            // Kalau gagal load file, cetak error-nya di console
            e.printStackTrace();
            return null;
        }
    }

    // Load tampilan tabel transaksi sekaligus ngirim data kasir yang lagi login
    @FXML 
    private Parent transaksiTab() {
        try {
            // Ambil file FXML transaksi_table
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/main/resources/transaksi_table.fxml"));
            Parent tabRoot = loader.load();
            // Ambil controller-nya terus oper data kasir yang lagi login ke sana
            TransaksiTableController controller = loader.getController();
            controller.setKasir(kasir);

            return tabRoot;
        } catch (IOException e) {
            // Kalau gagal load file, cetak error-nya di console
            e.printStackTrace();
            return null;
        }
    }
}