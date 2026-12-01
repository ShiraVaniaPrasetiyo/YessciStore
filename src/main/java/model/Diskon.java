package main.java.model;

// Interface buat kontrak perhitungan diskon
public interface Diskon {
    // Method yang wajib ada di class yang nerapin interface ini buat ngitung potongan harga
    double hitungDiskon(double totalHarga);
}