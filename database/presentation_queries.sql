USE autoxpress_db;

-- 1. Show all customers
SELECT * FROM customer;

-- 2. Show all products
SELECT * FROM product;

-- 3. Show all suppliers
SELECT * FROM supplier;

-- 4. Show all users
SELECT user_id, username, full_name, role, active FROM users;

-- 5. Show stock batches and the quantity remaining
SELECT batch_id, product_id, quantity, quantity_remaining
FROM stock_batch;

-- 6. Find products in a chosen category (change the category name as needed)
SELECT name, brand, category
FROM product
WHERE category = 'Engine';

-- 7. Find sales made today
SELECT sale_id, customer_id, total_amount, payment_type, sale_date
FROM sale
WHERE DATE(sale_date) = CURDATE();

-- 8. Show deferred sales
SELECT sale_id, customer_id, total_amount, due_date
FROM sale
WHERE payment_type = 'Deferred';

-- 9. Show clinic jobs that are still pending
SELECT job_id, service_id, customer_id, price, status
FROM clinic_job
WHERE status = 'Pending';

-- 10. Show products from newest to oldest by name
SELECT name, brand, category
FROM product
ORDER BY name;
