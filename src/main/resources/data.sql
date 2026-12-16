INSERT INTO winery (name, country) VALUES
    ('Каменный склон', 'Россия'),
    ('Лунная терраса', 'Грузия'),
    ('Дубовый холм', 'Армения')
ON CONFLICT (name, country) DO NOTHING;@@

INSERT INTO collector (full_name, email) VALUES
    ('Анна Морозова', 'anna@example.com'),
    ('Илья Орлов', 'ilya@example.com'),
    ('Мария Белова', 'maria@example.com')
ON CONFLICT (email) DO NOTHING;@@

WITH samples (winery_name, country, wine_name, vintage, volume_ml, cert_no, issued_on) AS (
    VALUES
        ('Каменный склон', 'Россия', 'Каберне Фран', 2019, 750, 'DEMO-001', DATE '2024-01-10'),
        ('Каменный склон', 'Россия', 'Рислинг', 2021, 750, 'DEMO-002', DATE '2024-01-10'),
        ('Каменный склон', 'Россия', 'Каберне Фран', 2019, 750, 'DEMO-003', DATE '2024-01-11'),
        ('Лунная терраса', 'Грузия', 'Саперави', 2020, 750, 'DEMO-004', DATE '2024-01-12'),
        ('Дубовый холм', 'Армения', 'Арени', 2021, 1500, 'DEMO-005', DATE '2024-01-12')
), pending AS MATERIALIZED (
    SELECT nextval(pg_get_serial_sequence('bottle', 'id')) AS id,
           w.id AS winery_id, s.*
    FROM samples s
    JOIN winery w ON w.name = s.winery_name AND w.country = s.country
    WHERE NOT EXISTS (
        SELECT 1 FROM authenticity_certificate c WHERE c.certificate_number = s.cert_no
    )
    ORDER BY s.cert_no
), inserted AS (
    INSERT INTO bottle (id, winery_id, wine_name, vintage, volume_ml)
    SELECT id, winery_id, wine_name, vintage, volume_ml FROM pending
    RETURNING id
)
INSERT INTO authenticity_certificate (bottle_id, certificate_number, issued_on)
SELECT inserted.id, pending.cert_no, pending.issued_on
FROM inserted JOIN pending USING (id);@@

INSERT INTO purchase (collector_id, winery_id, bottle_id, purchased_on, price)
SELECT c.id, b.winery_id, b.id, s.purchased_on, s.price
FROM (VALUES
    ('anna@example.com', 'DEMO-001', DATE '2024-03-10', 6500.00),
    ('anna@example.com', 'DEMO-004', DATE '2024-03-11', 5100.00),
    ('ilya@example.com', 'DEMO-002', DATE '2024-04-02', 3900.00)
) AS s(email, cert_no, purchased_on, price)
JOIN collector c ON c.email = s.email
JOIN authenticity_certificate cert ON cert.certificate_number = s.cert_no
JOIN bottle b ON b.id = cert.bottle_id
ON CONFLICT (bottle_id) DO NOTHING;@@
