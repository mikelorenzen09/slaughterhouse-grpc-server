-- psql -U postgres -h localhost -d traceability -f database/schema.sql
BEGIN;
CREATE TABLE IF NOT EXISTS animal (registration_number VARCHAR(255) PRIMARY KEY, species VARCHAR(255), weight_kg NUMERIC, arrival_date DATE, origin VARCHAR(255));
CREATE TABLE IF NOT EXISTS tray (tray_id INTEGER PRIMARY KEY, part_type VARCHAR(255) NOT NULL, max_capacity_kg NUMERIC);
CREATE TABLE IF NOT EXISTS product (product_id INTEGER PRIMARY KEY, product_type VARCHAR(32) NOT NULL, name VARCHAR(255) NOT NULL, packaged_date DATE NOT NULL);
CREATE TABLE IF NOT EXISTS part (part_id INTEGER PRIMARY KEY, tray_id INTEGER REFERENCES tray(tray_id), animal_registration_number VARCHAR(255) NOT NULL, part_type VARCHAR(255) NOT NULL, weight_kg NUMERIC NOT NULL, product_id INTEGER REFERENCES product(product_id));
CREATE INDEX IF NOT EXISTS part_animal_idx ON part(animal_registration_number);
CREATE INDEX IF NOT EXISTS part_product_idx ON part(product_id);
COMMIT;
