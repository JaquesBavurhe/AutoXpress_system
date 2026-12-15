INSERT INTO supplier (name, country, phone) VALUES
    ('Milano Auto Ricambi',        'Italy',   '+39 02 555 0101'),
    ('Continental Reifen GmbH',    'Germany', '+49 511 555 0102'),
    ('Bridgestone Japan Exports',  'Japan',   '+81 3 5555 0103'),
    ('Nairobi Auto Spares Ltd',    'Kenya',   '+254 20 555 0104'),
    ('Guangzhou Tyre and Parts Co','China',   '+86 20 5555 0105');



INSERT INTO product (name, brand, category, item_condition) VALUES
    ('205/55R16 Tire',         'Pirelli',     'Tire',       'New'),
    ('225/45R17 Tire',         'Continental', 'Tire',       'New'),
    ('195/65R15 Tire',         'Bridgestone', 'Tire',       'Used'),
    ('265/65R17 SUV Tire',     'Bridgestone', 'Tire',       'Used'),
    ('185/70R14 Tire',         'Linglong',    'Tire',       'New'),
    ('Brake Pads (Front)',     'Brembo',      'Spare Part', 'New'),
    ('Oil Filter',             'Bosch',       'Spare Part', 'New'),
    ('Shock Absorber (Pair)',  'KYB',         'Spare Part', 'Used'),
    ('Car Battery 12V 60Ah',   'Exide',       'Spare Part', 'New'),
    ('Spark Plugs (Set of 4)', 'NGK',         'Spare Part', 'New'),
    ('Alloy Wheel 16 inch',    'Generic',     'Spare Part', 'New');

INSERT INTO stock_batch
(product_id, supplier_id, quantity, quantity_remaining, unit_cost, resale_price, date_imported) VALUES
    (1, 1, 20, 18, 185000, 250000, CURDATE()),
    (2, 2, 16, 12, 260000, 340000, CURDATE()),
    (3, 3, 40, 26,  90000, 130000, CURDATE()),
    (4, 5, 40, 30,  70000, 105000, CURDATE()),
    (5, 1, 30, 28,  55000,  85000, CURDATE()),
    (6, 3, 10, 10, 120000, 180000, CURDATE()),
    (7, 4, 12,  4, 160000, 220000, CURDATE()),
    (8, 2, 50, 44,  12000,  22000, CURDATE());


INSERT INTO customer (name, customer_type, phone, address) VALUES
    ('Walk-in Customer',                  'Individual',   NULL,            NULL),
    ('Mukasa Motors',                     'Organization', '0772 555 101',  'Kisenyi, Kampala'),
    ('Nakato Transporters Ltd',           'Organization', '0701 555 102',  'Industrial Area, Kampala'),
    ('Okello David',                      'Individual',   '0752 555 103',  'Ntinda, Kampala'),
    ('Kampala Taxi Operators Association','Organization', '0782 555 104',  'Old Taxi Park, Kampala'),
    ('Namukasa Grace',                    'Individual',   '0773 555 105',  'Najjera, Kampala'),
    ('Ssebugwawo Hassan',                 'Individual',   '0700 555 106',  'Kisenyi, Kampala');

SET @uid = (SELECT user_id FROM users WHERE role = 'Admin' ORDER BY user_id LIMIT 1);
INSERT INTO sale (customer_id, user_id, payment_type, total_amount, due_date) VALUES
    (1, @uid, 'Cash',     500000,  NULL),
    (4, @uid, 'Cash',     564000,  NULL),
    (5, @uid, 'Cash',     170000,  NULL),
    (1, @uid, 'Cash',      88000,  NULL),
    (2, @uid, 'Deferred', 1050000, DATE_ADD(CURDATE(), INTERVAL 30 DAY)),
    (3, @uid, 'Deferred', 1360000, DATE_ADD(CURDATE(), INTERVAL 30 DAY)),
    (6, @uid, 'Deferred', 1300000, DATE_ADD(CURDATE(), INTERVAL 30 DAY)),
    (3, @uid, 'Cash',     1760000, NULL);


INSERT INTO sale_item (sale_id, batch_id, quantity, unit_price) VALUES
    (1, 1, 2,  250000),
    (2, 3, 4,  130000), (2, 8, 2, 22000),
    (3, 5, 2,  85000),
    (4, 8, 4,  22000),
    (5, 4, 10, 105000),
    (6, 2, 4,  340000),
    (7, 3, 10, 130000),
    (8, 7, 8,  220000);

INSERT INTO payment (sale_id, user_id, amount) VALUES
    (5, @uid, 500000),
    (7, @uid, 800000),
    (7, @uid, 500000);

INSERT INTO service (name, standard_price) VALUES
    ('Puncture repair',   10000),
    ('Wheel balancing',   20000),
    ('Tire fitting',      15000),
    ('Tire patching',      8000),
    ('Wheel alignment',   50000),
    ('Valve replacement',  5000);



INSERT INTO clinic_job (customer_id, service_id, user_id, price, status, notes) VALUES
    (NULL, 1, @uid, 10000, 'Done',    'Boda boda front tire'),
    (4,    2, @uid, 20000, 'Done',    'UBA 123K Toyota Premio'),
    (3,    5, @uid, 50000, 'Done',    'Fleet truck UAX 456M'),
    (NULL, 1, @uid, 10000, 'Pending', 'Rear right puncture, UAZ 321P'),
    (2,    3, @uid, 15000, 'Pending', 'Customer collects tomorrow');
