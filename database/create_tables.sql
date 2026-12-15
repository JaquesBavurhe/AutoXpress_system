CREATE DATABASE autoxpress_db;
CREATE TABLE supplier (
    supplier_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    country ENUM('Italy','Germany','Japan','Kenya','China') NOT NULL,
    phone VARCHAR(20)
);

CREATE TABLE product (
    product_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    brand VARCHAR(50),
    category ENUM('Tire','Spare Part') NOT NULL,
    item_condition ENUM('New','Used') NOT NULL DEFAULT 'New'
);

CREATE TABLE stock_batch (
    batch_id INT AUTO_INCREMENT PRIMARY KEY,
    product_id INT NOT NULL,
    supplier_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    quantity_remaining INT NOT NULL,
    unit_cost DECIMAL(12,2) NOT NULL,
    resale_price DECIMAL(12,2) NOT NULL,
    date_imported DATE NOT NULL,
    FOREIGN KEY (product_id) REFERENCES product(product_id),
    FOREIGN KEY (supplier_id) REFERENCES supplier(supplier_id)
);
CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(64) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role ENUM('Admin','Attendant') NOT NULL DEFAULT 'Attendant'
);

CREATE TABLE customer (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    customer_type ENUM('Individual','Organization') NOT NULL,
    phone VARCHAR(20),
    address VARCHAR(150)
);

CREATE TABLE sale (
    sale_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    user_id INT NOT NULL,
    sale_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payment_type ENUM('Cash','Deferred') NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    due_date DATE NULL,
    FOREIGN KEY (customer_id) REFERENCES customer(customer_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE sale_item (
    sale_item_id INT AUTO_INCREMENT PRIMARY KEY,
    sale_id INT NOT NULL,
    batch_id INT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(12,2) NOT NULL,
    FOREIGN KEY (sale_id) REFERENCES sale(sale_id),
    FOREIGN KEY (batch_id) REFERENCES stock_batch(batch_id)
);

CREATE TABLE payment (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    sale_id INT NOT NULL,
    user_id INT NOT NULL,
    amount DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    payment_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (sale_id) REFERENCES sale(sale_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE service (
    service_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    standard_price DECIMAL(12,2) NOT NULL
);

CREATE TABLE clinic_job (
    job_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NULL,
    service_id INT NOT NULL,
    user_id INT NOT NULL,
    price DECIMAL(12,2) NOT NULL,
    job_date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    status ENUM('Pending','Done') NOT NULL DEFAULT 'Pending',
    notes VARCHAR(255),
    FOREIGN KEY (customer_id) REFERENCES customer(customer_id),
    FOREIGN KEY (service_id) REFERENCES service(service_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id)
);
