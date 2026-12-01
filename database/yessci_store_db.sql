
--  Akun login (password disimpan sebagai hash BCrypt, materi TM14):
--    username: nova.apriliana@yessci.com   password: Kasir@123
--    username: admin@yessci.com            password: Admin@123
-- =====================================================================

DROP TABLE IF EXISTS detail_transaksi CASCADE;
DROP TABLE IF EXISTS transaksi        CASCADE;
DROP TABLE IF EXISTS aksesoris        CASCADE;
DROP TABLE IF EXISTS pakaian          CASCADE;
DROP TABLE IF EXISTS produk           CASCADE;
DROP TABLE IF EXISTS member           CASCADE;
DROP TABLE IF EXISTS kasir            CASCADE;
DROP TABLE IF EXISTS person           CASCADE;
DROP TABLE IF EXISTS stok_ukuran      CASCADE;

-- ---------------------------------------------------------------- person
CREATE TABLE person (
    id     integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nama   character varying(50) NOT NULL,
    nohp   character varying(13),
    role   character varying(10) NOT NULL
);

CREATE TABLE kasir (
    kasir_id  integer PRIMARY KEY,
    username  character varying(50) NOT NULL UNIQUE,
    password  character varying(64) NOT NULL,
    CONSTRAINT fk_person_id FOREIGN KEY (kasir_id) REFERENCES person (id) ON DELETE CASCADE
);

CREATE TABLE member (
    member_id  integer PRIMARY KEY,
    idmember   character varying(10) NOT NULL UNIQUE,
    poin       numeric(12,2) NOT NULL DEFAULT 0,
    CONSTRAINT fk_person_id FOREIGN KEY (member_id) REFERENCES person (id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------- produk
CREATE TABLE produk (
    id        character varying(10) PRIMARY KEY,
    nama      character varying(50) NOT NULL,
    harga     numeric(12,2) NOT NULL,
    stok      integer NOT NULL DEFAULT 0,
    kategori  character varying(10) NOT NULL
);

-- stokPerUkuran (Map<String, Integer>) disimpan sebagai 2 array yang sejajar
CREATE TABLE pakaian (
    pakaian_id  character varying(10) PRIMARY KEY,
    bahan       character varying(30),
    ukuran      character varying(10)[] NOT NULL DEFAULT '{}',
    stokukuran  integer[] NOT NULL DEFAULT '{}',
    CONSTRAINT fk_produk_id FOREIGN KEY (pakaian_id) REFERENCES produk (id) ON DELETE CASCADE
);

CREATE TABLE aksesoris (
    aksesoris_id  character varying(10) PRIMARY KEY,
    jenis         character varying(30),
    CONSTRAINT fk_produk_id FOREIGN KEY (aksesoris_id) REFERENCES produk (id) ON DELETE CASCADE
);

-- ---------------------------------------------------------------- transaksi
CREATE TABLE transaksi (
    id                integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    idtransaksi       character varying(11) NOT NULL UNIQUE,  -- contoh 20261118001
    tanggal           timestamp without time zone NOT NULL,
    kasir             integer NOT NULL,
    member            integer,                                -- NULL = bukan member
    totalbayar        numeric(12,2) NOT NULL,
    metodepembayaran  character varying(20) NOT NULL,
    uangdibayar       numeric(12,2) NOT NULL,
    kembalian         numeric(12,2) NOT NULL,
    CONSTRAINT fk_kasir_id FOREIGN KEY (kasir) REFERENCES kasir (kasir_id),
    CONSTRAINT fk_member_id FOREIGN KEY (member) REFERENCES member (member_id) ON DELETE SET NULL
);

-- isi keranjang (listBelanja, detailUkuran, jumlahBeli di class Transaksi):
-- satu baris per produk yang dibeli, berelasi ke transaksi dan ke produk
CREATE TABLE detail_transaksi (
    id            integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaksi_id  integer NOT NULL,
    produk_id     character varying(10) NOT NULL,
    ukuran        character varying(10) NOT NULL,                 -- '-' untuk aksesoris
    jumlahbeli    integer NOT NULL,
    CONSTRAINT fk_transaksi_id FOREIGN KEY (transaksi_id) REFERENCES transaksi (id) ON DELETE CASCADE,
    CONSTRAINT fk_produk_id FOREIGN KEY (produk_id) REFERENCES produk (id)
);

--  DATA AWAL (data proyek CLI + produk dari struk Yessci)
INSERT INTO person (nama, nohp, role) VALUES
('Nova Apriliana', '081234567890', 'Kasir'),    -- id 1
('Admin Yessci',   '081200000000', 'Kasir'),    -- id 2
('Budi Santoso',   '081311112222', 'Member'),   -- id 3
('Siti Aminah',    '081322223333', 'Member');   -- id 4

INSERT INTO kasir (kasir_id, username, password) VALUES
(1, 'nova.apriliana@yessci.com', '$2a$12$.dy8HBQ1xnk8lFpZgnIUG.XXjl4mdgoRK5UhrfTDJuEMSNRZM5ZjO'),
(2, 'admin@yessci.com',          '$2a$12$aK2lAz/rRfnoaGylp6H1qO3TNqUb9ZfbFGaIqUJXYNL31yANgLX0O');

INSERT INTO member (member_id, idmember, poin) VALUES
(3, 'M001', 0),
(4, 'M002', 15);

INSERT INTO produk (id, nama, harga, stok, kategori) VALUES
('P001', 'Kaos Polos',                       50000, 23, 'Pakaian'),
('P002', 'Kemeja Flanel',                   150000, 10, 'Pakaian'),
('P003', 'Tank Top Royal Blue',             259000, 10, 'Pakaian'),
('P004', 'Atasan Lengan Panjang Off White', 419000,  8, 'Pakaian'),
('P005', 'Hoodie Light Floral Grey',        669000,  6, 'Pakaian'),
('A001', 'Topi Baseball',                    35000, 10, 'Aksesoris'),
('A002', 'Paper Bag Yessci Pink Large',          0, 100, 'Aksesoris'),
('A003', 'Yessci Alphabet Keychain',             0, 50, 'Aksesoris');

INSERT INTO pakaian (pakaian_id, bahan, ukuran, stokukuran) VALUES
('P001', 'Katun',  '{S,M,L}',      '{5,10,8}'),
('P002', 'Flanel', '{M,L,XL}',     '{5,3,2}'),
('P003', 'Rayon',  '{"ALL SIZE"}', '{10}'),
('P004', 'Katun',  '{"ALL SIZE"}', '{8}'),
('P005', 'Fleece', '{"ALL SIZE"}', '{6}');

INSERT INTO aksesoris (aksesoris_id, jenis) VALUES
('A001', 'Topi'),
('A002', 'Tas Belanja'),
('A003', 'Gantungan Kunci');

-- contoh transaksi = isi struk Yessci (bayar QRIS, bukan member)
INSERT INTO transaksi (idtransaksi, tanggal, kasir, member,
                       totalbayar, metodepembayaran, uangdibayar, kembalian) VALUES
('20260913001', '2026-09-13 08:15:00', 1, NULL, 1347000, 'QRIS', 1347000, 0);   -- id 1

INSERT INTO detail_transaksi (transaksi_id, produk_id, ukuran, jumlahbeli) VALUES
(1, 'A002', '-',        2),
(1, 'A003', '-',        1),
(1, 'P003', 'ALL SIZE', 1),
(1, 'P004', 'ALL SIZE', 1),
(1, 'P005', 'ALL SIZE', 1);
