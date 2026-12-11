-- Seed service schedules and known issues so new car models can be added in SQL without changing code.

-- Audi A4/A5 2.0 TDI (engine code CSUA) + 6-speed manual (gearbox code PNE)
INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CSUA', 'OIL_CHANGE', 'Engine oil and filter', 15000, 12, 'RELIABILITY', 'Audi fixed service schedule', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CSUA', 'BRAKE_FLUID', 'Brake fluid flush', NULL, 24, 'SAFETY', 'Audi service schedule', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CSUA', 'FUEL_FILTER', 'Diesel fuel filter', 60000, 48, 'RELIABILITY', 'Audi service schedule', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CSUA', 'AIR_FILTER', 'Engine air filter', 90000, 72, 'COMFORT', 'Audi service schedule', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CSUA', 'POLLEN_FILTER', 'Cabin pollen filter', 30000, 24, 'COMFORT', 'Audi service schedule', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CSUA', 'TIMING_BELT', 'Timing belt and water pump', 210000, 84, 'SAFETY', 'Audi schedule / VAG specialist guidance', 'MEDIUM');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('PNE', 'GEARBOX_OIL', 'Manual gearbox oil', 120000, NULL, 'RELIABILITY', 'VAG independent specialist guidance', 'MEDIUM');

INSERT INTO known_issue (profile_key, component_code, title, description, typical_from_km, typical_to_km, severity, source, confidence)
VALUES ('CSUA', 'WATER_PUMP', 'Switchable water pump sleeve sticking',
        'Can cause overheating under load; check coolant temperature stability and whether it was replaced with the timing belt.',
        100000, 180000, 'RELIABILITY', 'VAG independent specialist reports', 'HIGH');

INSERT INTO known_issue (profile_key, component_code, title, description, typical_from_km, typical_to_km, severity, source, confidence)
VALUES ('CSUA', 'EGR_VALVE', 'EGR valve and cooler carbon build-up',
        'Common on short-trip diesels; check for rough idle, stored fault codes, or slow warm-up.',
        120000, 220000, 'RELIABILITY', 'Owner forums and garage reports', 'MEDIUM');

INSERT INTO known_issue (profile_key, component_code, title, description, typical_from_km, typical_to_km, severity, source, confidence)
VALUES ('CSUA', 'DPF', 'DPF soot loading and pressure sensor wear',
        'Inspect ash load via OBD scan, especially if the car has mostly done urban driving.',
        140000, NULL, 'RELIABILITY', 'Independent diesel specialist guidance', 'MEDIUM');

INSERT INTO known_issue (profile_key, component_code, title, description, typical_from_km, typical_to_km, severity, source, confidence)
VALUES ('PNE', 'DMF_CLUTCH', 'Dual-mass flywheel rattle and clutch wear',
        'Listen for metallic rattle at cold idle or shudder when pulling away in first gear.',
        140000, 220000, 'RELIABILITY', 'VAG independent specialist reports', 'HIGH');

-- VW Golf R / Audi S3 2.0 TFSI (engine code CJXC)
INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CJXC', 'OIL_CHANGE', 'Engine oil and filter', 10000, 12, 'RELIABILITY', 'VW/Audi performance specialist guidance', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CJXC', 'SPARK_PLUGS', 'Spark plugs', 60000, 48, 'RELIABILITY', 'VW service schedule', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CJXC', 'BRAKE_FLUID', 'Brake fluid flush', NULL, 24, 'SAFETY', 'VW service schedule', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('CJXC', 'HALDEX_OIL', 'Haldex AWD fluid and pump screen clean', 50000, 36, 'RELIABILITY', 'VW schedule / specialist guidance', 'HIGH');

INSERT INTO known_issue (profile_key, component_code, title, description, typical_from_km, typical_to_km, severity, source, confidence)
VALUES ('CJXC', 'WATER_PUMP', 'Thermostat housing and water pump coolant leak',
        'Inspect under the intake manifold for dried pink coolant residue and verify coolant level history.',
        60000, 130000, 'RELIABILITY', 'VW/Audi independent specialist reports', 'HIGH');

INSERT INTO known_issue (profile_key, component_code, title, description, typical_from_km, typical_to_km, severity, source, confidence)
VALUES ('CJXC', 'CARBON_BUILDUP', 'Intake valve carbon build-up',
        'Direct-injection engines accumulate intake deposits; check for cold-start misfires or hesitant throttle response.',
        90000, 160000, 'COMFORT', 'Owner clubs and specialist reports', 'MEDIUM');

-- BMW 320d / 120d 2.0 diesel (engine code N47)
INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('N47', 'OIL_CHANGE', 'Engine oil and filter', 15000, 12, 'RELIABILITY', 'BMW specialist shortened interval', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('N47', 'BRAKE_FLUID', 'Brake fluid flush', NULL, 24, 'SAFETY', 'BMW service schedule', 'HIGH');

INSERT INTO service_interval (profile_key, component_code, component_name, every_km, every_months, severity, source, confidence)
VALUES ('N47', 'FUEL_FILTER', 'Diesel fuel filter', 60000, NULL, 'RELIABILITY', 'BMW service schedule', 'HIGH');

INSERT INTO known_issue (profile_key, component_code, title, description, typical_from_km, typical_to_km, severity, source, confidence)
VALUES ('N47', 'TIMING_CHAIN', 'Rear timing chain stretch and guide wear',
        'Listen for metallic rattle from the rear of the engine at cold idle and ask for receipts proving chain replacement.',
        120000, 200000, 'SAFETY', 'BMW specialist and service bulletins', 'HIGH');

INSERT INTO known_issue (profile_key, component_code, title, description, typical_from_km, typical_to_km, severity, source, confidence)
VALUES ('N47', 'SWIRL_FLAPS', 'Intake manifold swirl flap and EGR carbon build-up',
        'Check intake actuator movement and look for soot leaks around the manifold.',
        130000, 220000, 'RELIABILITY', 'BMW independent specialist reports', 'MEDIUM');
