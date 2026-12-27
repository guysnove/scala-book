CREATE TABLE members (member_id TEXT PRIMARY KEY, name TEXT NOT NULL, state TEXT NOT NULL, plan TEXT NOT NULL);
CREATE TABLE providers (provider_id TEXT PRIMARY KEY, name TEXT NOT NULL, specialty TEXT NOT NULL);
CREATE TABLE claims (claim_id TEXT, version INTEGER, member_id TEXT, provider_id TEXT, service_date TEXT, amount REAL, status TEXT, PRIMARY KEY (claim_id, version));
INSERT INTO members VALUES ('M01','Amara Osei','OH','Gold'),('M02','Ben Carter','OH','Silver'),('M03','Chloe Diaz','TX','Gold'),('M04','Dev Patel','TX','Bronze'),('M05','Elena Rossi','NY','Silver'),('M06','Femi Adeyemi','NY','Bronze');
INSERT INTO providers VALUES ('P10','Lakeside Clinic','Family medicine'),('P11','City Heart Center','Cardiology'),('P12','North Imaging','Radiology'),('P13','Green Pharmacy','Pharmacy');
INSERT INTO claims VALUES
('C100',1,'M01','P10','2026-08-03',120.00,'PAID'),('C101',1,'M01','P11','2026-08-10',480.00,'PENDING'),('C101',2,'M01','P11','2026-08-10',450.00,'PAID'),
('C102',1,'M02','P13','2026-08-11',35.50,'PAID'),('C103',1,'M02','P12','2026-08-15',610.00,'DENIED'),('C104',1,'M03','P10','2026-08-20',95.00,'PAID'),
('C105',1,'M03','P12','2026-09-02',720.00,'PENDING'),('C105',2,'M03','P12','2026-09-02',720.00,'DENIED'),('C105',3,'M03','P12','2026-09-02',680.00,'PAID'),
('C106',1,'M04','P13','2026-09-05',22.75,'PAID'),('C107',1,'M05','P11','2026-09-12',390.00,'PAID'),('C108',1,'M05','P99','2026-09-14',60.00,'PAID'),
('C109',1,'M01','P13','2026-09-18',18.20,'PAID'),('C110',1,'M03','P11','2026-09-21',510.00,'PENDING');
