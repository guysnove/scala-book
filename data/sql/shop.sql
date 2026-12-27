CREATE TABLE stores (store_id TEXT PRIMARY KEY, store_name TEXT NOT NULL, city TEXT NOT NULL, region TEXT NOT NULL);
CREATE TABLE products (product_id TEXT PRIMARY KEY, product_name TEXT NOT NULL, category TEXT NOT NULL);
CREATE TABLE sales (transaction_id TEXT, sale_id INTEGER PRIMARY KEY, sold_at TEXT, store_id TEXT, product_id TEXT, quantity INTEGER, unit_price REAL, amount REAL);
INSERT INTO stores VALUES ('S01','Leeds Central','Leeds','North'),('S02','York Station','York','North'),('S03','Bristol Harbour','Bristol','South West'),('S04','Bath Abbey','Bath','South West'),('S05','Camden Lock','London','London'),('S06','Greenwich','London','London'),('S07','Cardiff Bay','Cardiff','Wales'),('S08','Glasgow Merchant','Glasgow','Scotland');
INSERT INTO products VALUES ('P01','Sourdough loaf','Bakery'),('P02','Croissant','Bakery'),('P03','Whole milk','Dairy'),('P04','Cheddar','Dairy'),('P05','Apple juice','Drinks'),('P06','Coffee beans','Drinks'),('P07','Bananas','Produce'),('P08','Dish soap','Household');
INSERT INTO sales (transaction_id, sold_at, store_id, product_id, quantity, unit_price) VALUES
('T1001','2026-11-09 08:02:11','S01','P01',2,3.20),('T1002','2026-11-09 08:15:40','S05','P06',1,8.50),('T1003','2026-11-09 08:47:03','S07','P03',4,1.25),('T1004','2026-11-09 09:05:27','S04','P02',6,1.10),
('T1005','2026-11-09 09:31:59','S05','P04',1,4.75),('T1006','2026-11-09 10:12:08','S02','P07',10,0.20),('T1007','2026-11-09 10:44:51','S03','P05',3,2.40),('T1008','2026-11-09 11:20:16','S08','P06',2,8.50),
('T1009','2026-11-09 11:58:33','S06','P01',1,3.20),('T1010','2026-11-09 12:07:45','S01','P08',1,2.90),('T1011','2026-11-09 12:30:00',NULL,'P06',1,8.10),('T1012','2026-11-09 13:18:22','S04','P04',-1,4.75),
('T1013','2026-11-10 08:09:19','S05','P02',4,1.10),('T1014','2026-11-10 08:33:06','S07','P05',2,2.40),('T1015','2026-11-10 09:41:57','S03','P03',5,1.25),('T1016','2026-11-10 10:26:14','S01','P06',1,8.50),
('T1017','2026-11-10 11:03:38','S06','P07',12,0.20),('T1018','2026-11-10 11:49:02','S08','P01',3,3.20),('T1008','2026-11-09 11:20:16','S08','P06',2,8.50),('T1019','2026-11-10 14:55:21','S02','P04',2,4.75);
UPDATE sales SET amount = ROUND(quantity * unit_price, 2);
