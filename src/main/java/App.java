package main.java;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    // Method utama JavaFX yang jalan otomatis pas aplikasi pertama kali dibuka
    @Override
    public void start(Stage stage) throws Exception {
        // Ambil tampilan form login dari file FXML
        Parent root = FXMLLoader.load(getClass().getResource("/login_form.fxml"));
        // Atur judul jendela, isi scene-nya, terus tampilin ke layar
        stage.setTitle("Yessci Store - Login Kasir");
        stage.setScene(new Scene(root));
        stage.show();
    }

    // Titik awal program buat ngejalanin aplikasi JavaFX
    public static void main(String[] args) {
        launch(args);
    }
}