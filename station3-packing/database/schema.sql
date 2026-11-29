-- psql -U postgres -d station3 -f database/schema.sql
BEGIN;

-- tray_id and part_id are Station 2's ids, so a tray received twice is recognised
CREATE TABLE IF NOT EXISTS tray (
    tray_id INTEGER PRIMARY KEY,
    part_type VARCHAR(255) NOT NULL,
    received_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS product (
    product_id SERIAL PRIMARY KEY,
    product_type VARCHAR(32) NOT NULL CHECK (product_type IN ('SAME_TYPE', 'HALF_ANIMAL')),
    name VARCHAR(255) NOT NULL,
    packaged_date DATE NOT NULL,
    total_weight_kg NUMERIC NOT NULL CHECK (total_weight_kg > 0),
    published BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS part (
    part_id INTEGER PRIMARY KEY,
    tray_id INTEGER NOT NULL REFERENCES tray(tray_id),
    animal_registration_number VARCHAR(255) NOT NULL,
    part_type VARCHAR(255) NOT NULL,
    weight_kg NUMERIC NOT NULL CHECK (weight_kg > 0),
    product_id INTEGER REFERENCES product(product_id)
);

CREATE INDEX IF NOT EXISTS part_animal_idx ON part(animal_registration_number);
CREATE INDEX IF NOT EXISTS part_product_idx ON part(product_id);

COMMIT;
