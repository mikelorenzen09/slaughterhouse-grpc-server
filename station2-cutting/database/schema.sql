-- run this on the station2 database before starting the app
-- psql -U postgres -d station2 -f database/schema.sql
BEGIN;

CREATE TABLE IF NOT EXISTS tray (
    tray_id SERIAL PRIMARY KEY,
    part_type VARCHAR(255) NOT NULL,
    max_capacity_kg NUMERIC NOT NULL CHECK (max_capacity_kg > 0),
    current_weight_kg NUMERIC NOT NULL DEFAULT 0 CHECK (current_weight_kg >= 0 AND current_weight_kg <= max_capacity_kg),
    closed BOOLEAN NOT NULL DEFAULT FALSE,
    -- true when the "tray closed" message has been sent to rabbitmq
    published BOOLEAN NOT NULL DEFAULT FALSE
);

-- no foreign key to animal, the animals are in the station 1 database
CREATE TABLE IF NOT EXISTS part (
    part_id SERIAL PRIMARY KEY,
    animal_registration_number VARCHAR(255) NOT NULL,
    part_type VARCHAR(255) NOT NULL,
    weight_kg NUMERIC NOT NULL CHECK (weight_kg > 0),
    tray_id INTEGER NOT NULL REFERENCES tray(tray_id)
);

CREATE INDEX IF NOT EXISTS part_animal_idx ON part(animal_registration_number);

COMMIT;
