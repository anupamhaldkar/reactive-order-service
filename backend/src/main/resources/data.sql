-- Default admin user (password: admin123 - BCrypt encoded, updated at runtime by DataInitializer)
INSERT INTO users (username, password, email, full_name, role) VALUES
('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'admin@reactivestore.com', 'System Admin', 'ADMIN')
ON CONFLICT (username) DO NOTHING;

-- Default customer (password: customer123 - BCrypt encoded, updated at runtime by DataInitializer)
INSERT INTO users (username, password, email, full_name, role) VALUES
('john_doe', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'john@example.com', 'John Doe', 'CUSTOMER')
ON CONFLICT (username) DO NOTHING;

-- Sample Products (idempotent using name uniqueness check)
INSERT INTO products (name, description, price, stock, category, variants, image_url) 
SELECT 'MacBook Pro 16"', 'Apple MacBook Pro 16-inch with M3 Max chip, 36GB RAM, 1TB SSD', 3499.99, 25, 'ELECTRONICS', 'Space Gray,Silver', 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?auto=format&fit=crop&w=500&q=80' 
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'MacBook Pro 16"');

INSERT INTO products (name, description, price, stock, category, variants, image_url) 
SELECT 'Sony WH-1000XM5', 'Premium noise-cancelling wireless headphones with 30hr battery', 349.99, 100, 'ELECTRONICS', 'Black,Silver,Midnight Blue', 'https://images.unsplash.com/photo-1618366712010-f4ae9c647dcb?auto=format&fit=crop&w=500&q=80' 
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Sony WH-1000XM5');

INSERT INTO products (name, description, price, stock, category, variants, image_url) 
SELECT 'Ergonomic Standing Desk', 'Height-adjustable standing desk with memory presets, 60x30 inches', 599.99, 40, 'FURNITURE', 'White,Black,Bamboo', 'https://images.unsplash.com/photo-1595515106969-1ce29566ff1c?auto=format&fit=crop&w=500&q=80' 
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Ergonomic Standing Desk');

INSERT INTO products (name, description, price, stock, category, variants, image_url) 
SELECT 'Herman Miller Aeron Chair', 'Ergonomic office chair with PostureFit SL, Size B', 1395.00, 15, 'FURNITURE', 'Graphite,Carbon,Mineral', 'https://images.unsplash.com/photo-1505843490538-5133c6c7d0e1?auto=format&fit=crop&w=500&q=80' 
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Herman Miller Aeron Chair');

INSERT INTO products (name, description, price, stock, category, image_url)
SELECT 'Kindle Paperwhite', 'Waterproof e-reader with 6.8" display and adjustable warm light', 139.99, 200, 'ELECTRONICS', 'https://images.unsplash.com/photo-1592496001020-d31bd830651f?auto=format&fit=crop&w=500&q=80'
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Kindle Paperwhite');

INSERT INTO products (name, description, price, stock, category, image_url)
SELECT 'Mechanical Keyboard', 'Custom 75% mechanical keyboard with hot-swap Cherry MX switches', 189.99, 75, 'ELECTRONICS', 'https://images.unsplash.com/photo-1595225476474-87563907a212?auto=format&fit=crop&w=500&q=80'
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Mechanical Keyboard');

INSERT INTO products (name, description, price, stock, category, image_url)
SELECT 'Ultrawide Monitor 34"', 'WQHD 3440x1440 IPS panel, 144Hz, USB-C dock', 799.99, 30, 'ELECTRONICS', 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=500&q=80'
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Ultrawide Monitor 34"');

INSERT INTO products (name, description, price, stock, category, image_url)
SELECT 'Leather Messenger Bag', 'Full-grain leather messenger bag, fits 15" laptop, water-resistant', 249.99, 50, 'ACCESSORIES', 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=500&q=80'
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Leather Messenger Bag');

INSERT INTO products (name, description, price, stock, category, image_url)
SELECT 'Smart Water Bottle', 'Temperature-tracking water bottle with hydration reminders, 20oz', 49.99, 150, 'ACCESSORIES', 'https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=500&q=80'
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Smart Water Bottle');

INSERT INTO products (name, description, price, stock, category, image_url)
SELECT 'Desk LED Light Bar', 'Monitor screen bar light with auto-dimming and color temperature control', 89.99, 120, 'ELECTRONICS', 'https://images.unsplash.com/photo-1517999144091-3d9dca6d1e43?auto=format&fit=crop&w=500&q=80'
WHERE NOT EXISTS (SELECT 1 FROM products WHERE name = 'Desk LED Light Bar');
