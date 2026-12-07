-- Sample catalog: 6 categories, 30 products, 2 images each. Safe to re-run (skips existing names).
-- Images are hotlinked from loremflickr.com (keyword-matched stock photos). Replace the URLs with your own anytime:
--   UPDATE product_images SET url='/uploads/products/yourfile.jpg' WHERE ...;   (files go in the backend 'uploads/products' folder)
USE ecommerce_db;

INSERT IGNORE INTO categories (name, description, created_at, updated_at) VALUES
  ('Electronics', 'Gadgets and accessories', NOW(6), NOW(6)),
  ('Fashion', 'Clothing, footwear and accessories', NOW(6), NOW(6)),
  ('Home & Kitchen', 'Cookware, appliances and home essentials', NOW(6), NOW(6)),
  ('Beauty & Care', 'Skincare, grooming and fragrance', NOW(6), NOW(6)),
  ('Sports & Fitness', 'Gear for training and outdoor activity', NOW(6), NOW(6)),
  ('Books & Stationery', 'Notebooks, pens and office supplies', NOW(6), NOW(6));

CREATE TEMPORARY TABLE seed_products (
  n INT, name VARCHAR(255), category VARCHAR(100), brand VARCHAR(100), price DECIMAL(12,2), discount_price DECIMAL(12,2),
  stock INT, description TEXT, img1 VARCHAR(255), img2 VARCHAR(255));
INSERT INTO seed_products VALUES
  (1, 'Wireless Noise-Cancelling Headphones', 'Electronics', 'Sonic', 4999, 3999, 25, 'Over-ear Bluetooth headphones with active noise cancellation and 30-hour battery life.', 'https://loremflickr.com/600/600/headphones?lock=1', 'https://loremflickr.com/600/600/headphones?lock=101'),
  (2, 'Portable Bluetooth Speaker', 'Electronics', 'BoomBox', 2999, 2499, 40, 'Waterproof portable speaker with deep bass and 12-hour playtime.', 'https://loremflickr.com/600/600/speaker?lock=2', 'https://loremflickr.com/600/600/speaker?lock=102'),
  (3, 'Fitness Smartwatch', 'Electronics', 'PulseFit', 6999, 5499, 18, 'AMOLED smartwatch with heart-rate, SpO2 and sleep tracking.', 'https://loremflickr.com/600/600/smartwatch?lock=3', 'https://loremflickr.com/600/600/smartwatch?lock=103'),
  (4, 'Power Bank 20000mAh', 'Electronics', 'ChargeX', 1999, 1599, 60, 'Fast-charging 20000mAh power bank with dual USB ports.', 'https://loremflickr.com/600/600/powerbank?lock=4', 'https://loremflickr.com/600/600/powerbank?lock=104'),
  (5, 'Wireless Optical Mouse', 'Electronics', 'ClickPro', 799, 599, 80, 'Ergonomic 2.4GHz wireless mouse with silent clicks.', 'https://loremflickr.com/600/600/computermouse?lock=5', 'https://loremflickr.com/600/600/computermouse?lock=105'),
  (6, 'Mechanical Gaming Keyboard', 'Electronics', 'KeyForge', 3499, 2799, 7, 'RGB backlit mechanical keyboard with blue switches.', 'https://loremflickr.com/600/600/keyboard?lock=6', 'https://loremflickr.com/600/600/keyboard?lock=106'),
  (7, 'Mens Cotton Crew T-Shirt', 'Fashion', 'UrbanWear', 799, 599, 120, 'Soft breathable 100% cotton t-shirt in a regular fit.', 'https://loremflickr.com/600/600/tshirt?lock=7', 'https://loremflickr.com/600/600/tshirt?lock=107'),
  (8, 'Womens Denim Jacket', 'Fashion', 'BlueRiver', 2499, 1999, 35, 'Classic mid-wash denim jacket with button closure.', 'https://loremflickr.com/600/600/denimjacket?lock=8', 'https://loremflickr.com/600/600/denimjacket?lock=108'),
  (9, 'Lightweight Running Shoes', 'Fashion', 'StrideMax', 3999, 2999, 45, 'Cushioned mesh running shoes for daily training.', 'https://loremflickr.com/600/600/runningshoes?lock=9', 'https://loremflickr.com/600/600/runningshoes?lock=109'),
  (10, 'Genuine Leather Wallet', 'Fashion', 'CraftHide', 1299, 999, 70, 'Slim bifold leather wallet with RFID protection.', 'https://loremflickr.com/600/600/wallet?lock=10', 'https://loremflickr.com/600/600/wallet?lock=110'),
  (11, 'UV400 Aviator Sunglasses', 'Fashion', 'SunEdge', 1499, 1099, 55, 'Polarized aviator sunglasses with UV400 protection.', 'https://loremflickr.com/600/600/sunglasses?lock=11', 'https://loremflickr.com/600/600/sunglasses?lock=111'),
  (12, 'Waterproof Laptop Backpack', 'Fashion', 'TrekPack', 1999, 1499, 50, '30L backpack with laptop sleeve and USB charging port.', 'https://loremflickr.com/600/600/backpack?lock=12', 'https://loremflickr.com/600/600/backpack?lock=112'),
  (13, 'Non-Stick Cookware Set (5 pcs)', 'Home & Kitchen', 'ChefMate', 2999, 2399, 30, 'Induction-friendly non-stick cookware set with glass lids.', 'https://loremflickr.com/600/600/cookware?lock=13', 'https://loremflickr.com/600/600/cookware?lock=113'),
  (14, 'Electric Kettle 1.8L', 'Home & Kitchen', 'HeatWave', 1299, 999, 65, 'Stainless steel electric kettle with auto shut-off.', 'https://loremflickr.com/600/600/kettle?lock=14', 'https://loremflickr.com/600/600/kettle?lock=114'),
  (15, 'Ceramic Dinner Set (18 pcs)', 'Home & Kitchen', 'HomeLuxe', 3499, NULL, 22, 'Microwave-safe ceramic dinner set for six.', 'https://loremflickr.com/600/600/dinnerware?lock=15', 'https://loremflickr.com/600/600/dinnerware?lock=115'),
  (16, 'Cotton Double Bedsheet Set', 'Home & Kitchen', 'SleepWell', 1499, 1199, 48, '300 thread-count cotton bedsheet with two pillow covers.', 'https://loremflickr.com/600/600/bedsheet?lock=16', 'https://loremflickr.com/600/600/bedsheet?lock=116'),
  (17, 'LED Desk Lamp', 'Home & Kitchen', 'BrightDesk', 999, 799, 5, 'Dimmable LED desk lamp with 3 colour modes and USB port.', 'https://loremflickr.com/600/600/desklamp?lock=17', 'https://loremflickr.com/600/600/desklamp?lock=117'),
  (18, 'Digital Air Fryer 4L', 'Home & Kitchen', 'CrispCook', 7999, 6499, 20, 'Oil-free air fryer with digital presets and 4L basket.', 'https://loremflickr.com/600/600/airfryer?lock=18', 'https://loremflickr.com/600/600/airfryer?lock=118'),
  (19, 'Gentle Face Wash 150ml', 'Beauty & Care', 'PureSkin', 349, 299, 150, 'Daily soap-free face wash for all skin types.', 'https://loremflickr.com/600/600/facewash?lock=19', 'https://loremflickr.com/600/600/facewash?lock=119'),
  (20, 'Vitamin C Face Serum 30ml', 'Beauty & Care', 'GlowLab', 699, 549, 90, 'Brightening serum with 10% Vitamin C and hyaluronic acid.', 'https://loremflickr.com/600/600/serum?lock=20', 'https://loremflickr.com/600/600/serum?lock=120'),
  (21, 'Ionic Hair Dryer 2000W', 'Beauty & Care', 'StyleAir', 1599, 1299, 33, 'Fast-drying ionic hair dryer with cool-shot button.', 'https://loremflickr.com/600/600/hairdryer?lock=21', 'https://loremflickr.com/600/600/hairdryer?lock=121'),
  (22, 'Rechargeable Beard Trimmer', 'Beauty & Care', 'GroomPro', 1799, 1399, 42, 'Cordless trimmer with 20 length settings and 60-minute runtime.', 'https://loremflickr.com/600/600/trimmer?lock=22', 'https://loremflickr.com/600/600/trimmer?lock=122'),
  (23, 'Eau de Parfum 100ml', 'Beauty & Care', 'Aurelle', 2499, 1999, 28, 'Long-lasting woody-floral fragrance for everyday wear.', 'https://loremflickr.com/600/600/perfume?lock=23', 'https://loremflickr.com/600/600/perfume?lock=123'),
  (24, 'Anti-Slip Yoga Mat 6mm', 'Sports & Fitness', 'FlexFit', 999, 799, 75, 'Eco-friendly TPE yoga mat with carry strap.', 'https://loremflickr.com/600/600/yogamat?lock=24', 'https://loremflickr.com/600/600/yogamat?lock=124'),
  (25, 'Adjustable Dumbbell Set 20kg', 'Sports & Fitness', 'IronCore', 2999, 2499, 15, 'Adjustable dumbbells with anti-roll plates and secure collars.', 'https://loremflickr.com/600/600/dumbbell?lock=25', 'https://loremflickr.com/600/600/dumbbell?lock=125'),
  (26, 'Size 5 Training Football', 'Sports & Fitness', 'GoalMaster', 899, NULL, 60, 'Durable machine-stitched football for training and matches.', 'https://loremflickr.com/600/600/football?lock=26', 'https://loremflickr.com/600/600/football?lock=126'),
  (27, 'Cycling Helmet', 'Sports & Fitness', 'RideSafe', 1699, 1399, 26, 'Lightweight ventilated helmet with adjustable fit.', 'https://loremflickr.com/600/600/bicyclehelmet?lock=27', 'https://loremflickr.com/600/600/bicyclehelmet?lock=127'),
  (28, 'Insulated Steel Water Bottle 1L', 'Sports & Fitness', 'HydroKeep', 599, 449, 100, 'Double-wall insulated bottle keeps drinks cold for 24 hours.', 'https://loremflickr.com/600/600/waterbottle?lock=28', 'https://loremflickr.com/600/600/waterbottle?lock=128'),
  (29, 'A5 Ruled Notebook (Pack of 5)', 'Books & Stationery', 'PaperPlus', 399, 299, 200, 'Hard-cover ruled notebooks with 160 pages each.', 'https://loremflickr.com/600/600/notebook?lock=29', 'https://loremflickr.com/600/600/notebook?lock=129'),
  (30, 'Classic Fountain Pen', 'Books & Stationery', 'InkWell', 899, 699, 4, 'Smooth-writing fountain pen with converter and 2 ink cartridges.', 'https://loremflickr.com/600/600/fountainpen?lock=30', 'https://loremflickr.com/600/600/fountainpen?lock=130');

INSERT INTO products (name, description, category_id, brand, price, discount_price, final_price, stock_quantity, rating, rating_count, sold_count, active, created_at, updated_at)
SELECT s.name, s.description, c.id, s.brand, s.price, s.discount_price, COALESCE(s.discount_price, s.price), s.stock, 0, 0, 0, 1,
       NOW(6) - INTERVAL s.n HOUR, NOW(6)
FROM seed_products s JOIN categories c ON c.name = s.category
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = s.name);

INSERT INTO product_images (product_id, url, created_at, updated_at)
SELECT p.id, s.img1, NOW(6), NOW(6) FROM seed_products s JOIN products p ON p.name = s.name
WHERE NOT EXISTS (SELECT 1 FROM product_images i WHERE i.product_id = p.id);

INSERT INTO product_images (product_id, url, created_at, updated_at)
SELECT p.id, s.img2, NOW(6), NOW(6) FROM seed_products s JOIN products p ON p.name = s.name
WHERE (SELECT COUNT(*) FROM product_images i WHERE i.product_id = p.id) = 1;

DROP TEMPORARY TABLE seed_products;

-- verify
SELECT COUNT(*) AS products FROM products;
SELECT COUNT(*) AS images FROM product_images;
