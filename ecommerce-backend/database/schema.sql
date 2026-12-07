-- E-Commerce database (MySQL 8+). Run in MySQL Workbench, then start the backend with DDL_AUTO=validate (default).
CREATE DATABASE IF NOT EXISTS ecommerce_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ecommerce_db;

CREATE TABLE roles (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(30) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(255) NOT NULL UNIQUE,
  mobile VARCHAR(10) NOT NULL UNIQUE,
  password VARCHAR(255) NOT NULL,
  active BIT NOT NULL DEFAULT 1,
  created_at DATETIME(6), updated_at DATETIME(6)
) ENGINE=InnoDB;

CREATE TABLE user_roles (
  user_id BIGINT NOT NULL, role_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, role_id),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB;

CREATE TABLE sessions (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL, jti VARCHAR(64) NOT NULL UNIQUE,
  expires_at DATETIME(6) NOT NULL, revoked BIT NOT NULL DEFAULT 0,
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE password_reset_otps (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  email VARCHAR(255) NOT NULL, otp_hash VARCHAR(255) NOT NULL, expires_at DATETIME(6) NOT NULL,
  verified BIT NOT NULL DEFAULT 0, used BIT NOT NULL DEFAULT 0, attempts INT NOT NULL DEFAULT 0,
  created_at DATETIME(6), updated_at DATETIME(6),
  INDEX idx_otp_email (email)
) ENGINE=InnoDB;

CREATE TABLE categories (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(100) NOT NULL UNIQUE, description VARCHAR(500), image_url VARCHAR(255),
  created_at DATETIME(6), updated_at DATETIME(6)
) ENGINE=InnoDB;

CREATE TABLE products (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(255) NOT NULL, description TEXT,
  category_id BIGINT NOT NULL, brand VARCHAR(255),
  price DECIMAL(12,2) NOT NULL, discount_price DECIMAL(12,2), final_price DECIMAL(12,2) NOT NULL,
  stock_quantity INT NOT NULL, rating DECIMAL(3,2) NOT NULL DEFAULT 0, rating_count INT NOT NULL DEFAULT 0,
  sold_count INT NOT NULL DEFAULT 0, active BIT NOT NULL DEFAULT 1,
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (category_id) REFERENCES categories(id),
  CHECK (stock_quantity >= 0), CHECK (price > 0),
  INDEX idx_products_name (name), INDEX idx_products_category (category_id), INDEX idx_products_final_price (final_price)
) ENGINE=InnoDB;

CREATE TABLE product_images (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id BIGINT NOT NULL, url VARCHAR(255) NOT NULL,
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE carts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE, coupon_code VARCHAR(255),
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE cart_items (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  cart_id BIGINT NOT NULL, product_id BIGINT NOT NULL, quantity INT NOT NULL,
  created_at DATETIME(6), updated_at DATETIME(6),
  UNIQUE KEY uk_cart_product (cart_id, product_id),
  FOREIGN KEY (cart_id) REFERENCES carts(id) ON DELETE CASCADE,
  FOREIGN KEY (product_id) REFERENCES products(id),
  CHECK (quantity >= 1)
) ENGINE=InnoDB;

CREATE TABLE addresses (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL, full_name VARCHAR(255) NOT NULL, mobile VARCHAR(10) NOT NULL,
  house_number VARCHAR(255) NOT NULL, street VARCHAR(255) NOT NULL, city VARCHAR(255) NOT NULL,
  state VARCHAR(255) NOT NULL, pin_code VARCHAR(6) NOT NULL, country VARCHAR(255) NOT NULL DEFAULT 'India',
  default_address BIT NOT NULL DEFAULT 0,
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE wishlists (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE wishlist_items (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  wishlist_id BIGINT NOT NULL, product_id BIGINT NOT NULL,
  created_at DATETIME(6), updated_at DATETIME(6),
  UNIQUE KEY uk_wishlist_product (wishlist_id, product_id),
  FOREIGN KEY (wishlist_id) REFERENCES wishlists(id) ON DELETE CASCADE,
  FOREIGN KEY (product_id) REFERENCES products(id)
) ENGINE=InnoDB;

CREATE TABLE coupons (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(40) NOT NULL UNIQUE, discount_percent DECIMAL(5,2) NOT NULL,
  min_order_value DECIMAL(12,2) NOT NULL DEFAULT 0, expiry_date DATE NOT NULL,
  usage_limit INT, used_count INT NOT NULL DEFAULT 0, active BIT NOT NULL DEFAULT 1,
  created_at DATETIME(6), updated_at DATETIME(6)
) ENGINE=InnoDB;

CREATE TABLE orders (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_number VARCHAR(40) NOT NULL UNIQUE, user_id BIGINT NOT NULL,
  status VARCHAR(30) NOT NULL,
  subtotal DECIMAL(12,2) NOT NULL, discount_amount DECIMAL(12,2) NOT NULL,
  shipping_amount DECIMAL(12,2) NOT NULL, total_amount DECIMAL(12,2) NOT NULL, coupon_code VARCHAR(255), courier VARCHAR(80), tracking_number VARCHAR(80),
  ship_name VARCHAR(255) NOT NULL, ship_mobile VARCHAR(255) NOT NULL, ship_address VARCHAR(500) NOT NULL,
  ship_city VARCHAR(255) NOT NULL, ship_state VARCHAR(255) NOT NULL, ship_pin_code VARCHAR(255) NOT NULL, ship_country VARCHAR(255) NOT NULL,
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX idx_orders_user (user_id), INDEX idx_orders_status (status), INDEX idx_orders_created (created_at)
) ENGINE=InnoDB;

CREATE TABLE order_events (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL, status VARCHAR(30) NOT NULL, note VARCHAR(300),
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  INDEX idx_order_events_order (order_id)
) ENGINE=InnoDB;

CREATE TABLE order_items (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL, product_id BIGINT NOT NULL, product_name VARCHAR(255) NOT NULL, product_image VARCHAR(255),
  unit_price DECIMAL(12,2) NOT NULL, quantity INT NOT NULL, line_total DECIMAL(12,2) NOT NULL,
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
  FOREIGN KEY (product_id) REFERENCES products(id)
) ENGINE=InnoDB;

CREATE TABLE payments (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
  razorpay_order_id VARCHAR(255) NOT NULL UNIQUE, razorpay_payment_id VARCHAR(255) UNIQUE, razorpay_signature VARCHAR(512),
  status VARCHAR(20) NOT NULL, amount DECIMAL(12,2) NOT NULL, currency VARCHAR(3) NOT NULL DEFAULT 'INR',
  method VARCHAR(255), refund_id VARCHAR(255), failure_reason VARCHAR(500),
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (order_id) REFERENCES orders(id), FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX idx_payments_order (order_id), INDEX idx_payments_user (user_id)
) ENGINE=InnoDB;

CREATE TABLE reviews (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL, product_id BIGINT NOT NULL, rating INT NOT NULL, comment VARCHAR(1000),
  created_at DATETIME(6), updated_at DATETIME(6),
  UNIQUE KEY uk_review_user_product (user_id, product_id),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
  CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB;

CREATE TABLE returns (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  order_id BIGINT NOT NULL UNIQUE, user_id BIGINT NOT NULL, reason VARCHAR(500) NOT NULL, status VARCHAR(20) NOT NULL,
  created_at DATETIME(6), updated_at DATETIME(6),
  FOREIGN KEY (order_id) REFERENCES orders(id), FOREIGN KEY (user_id) REFERENCES users(id)
) ENGINE=InnoDB;

-- Roles are also seeded by the application on startup; inserting here is harmless.
INSERT IGNORE INTO roles (name) VALUES ('ROLE_USER'), ('ROLE_ADMIN');

-- ---- Upgrading an existing database (skip if you created it with this file; the backend with DDL_AUTO=update also does this automatically) ----
-- ALTER TABLE orders ADD COLUMN courier VARCHAR(80), ADD COLUMN tracking_number VARCHAR(80);
-- CREATE TABLE order_events ( ...see definition above... );
