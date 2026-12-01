-- =====================================================================
--  Perbaikan relasi: tabel transaksi -> produk
--  Jalankan SEKALI di Query Tool pgAdmin pada database yessci_store_db.
--  Data transaksi yang sudah ada TIDAK hilang: isi array listbelanja,
--  detailukuran, jumlahbeli dipindah ke tabel detail_transaksi,
--  lalu kolom array dihapus.
-- =====================================================================
BEGIN;

CREATE TABLE detail_transaksi (
    id            integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaksi_id  integer NOT NULL,
    produk_id     character varying(10) NOT NULL,
    ukuran        character varying(10) NOT NULL,                 -- '-' untuk aksesoris
    jumlahbeli    integer NOT NULL,
    CONSTRAINT fk_transaksi_id FOREIGN KEY (transaksi_id) REFERENCES transaksi (id) ON DELETE CASCADE,
    CONSTRAINT fk_produk_id FOREIGN KEY (produk_id) REFERENCES produk (id)
);

INSERT INTO detail_transaksi (transaksi_id, produk_id, ukuran, jumlahbeli)
SELECT t.id, d.produk, d.ukuran, d.jumlah
FROM transaksi t,
     unnest(t.listbelanja, t.detailukuran, t.jumlahbeli) WITH ORDINALITY AS d(produk, ukuran, jumlah, urutan)
ORDER BY t.id, d.urutan;

ALTER TABLE transaksi
    DROP COLUMN listbelanja,
    DROP COLUMN detailukuran,
    DROP COLUMN jumlahbeli;

COMMIT;

-- cek hasil
SELECT t.idtransaksi, d.produk_id, d.ukuran, d.jumlahbeli
FROM detail_transaksi d JOIN transaksi t ON t.id = d.transaksi_id
ORDER BY d.id;
