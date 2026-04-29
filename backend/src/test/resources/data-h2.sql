-- H2-compatible test data
-- Default admin user (password: admin123 - BCrypt encoded)
MERGE INTO users (username, password, email, full_name, role) KEY (username) VALUES
('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'admin@reactivestore.com', 'System Admin', 'ADMIN');

-- Default customer (password: customer123 - BCrypt encoded)
MERGE INTO users (username, password, email, full_name, role) KEY (username) VALUES
('john_doe', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'john@example.com', 'John Doe', 'CUSTOMER');

-- Sample Products
MERGE INTO products (name, description, price, stock, category, variants, image_url) KEY (name) VALUES
('MacBook Pro 16"', 'Apple MacBook Pro 16-inch with M3 Max chip, 36GB RAM, 1TB SSD', 3499.99, 25, 'ELECTRONICS', 'Space Gray,Silver', 'https://images.unsplash.com/photo-1517336712010-f4ae9c647d8a?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, variants, image_url) KEY (name) VALUES
('Sony WH-1000XM5', 'Premium noise-cancelling wireless headphones with 30hr battery', 349.99, 100, 'ELECTRONICS', 'Black,Silver,Midnight Blue', 'https://images.unsplash.com/photo-1618366712010-f4ae9c647d8a?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, variants, image_url) KEY (name) VALUES
('Ergonomic Standing Desk', 'Height-adjustable standing desk with memory presets, 60x30 inches', 599.99, 40, 'FURNITURE', 'White,Black,Bamboo', 'https://images.unsplash.com/photo-1595515106969-1ce29566ff1c?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, variants, image_url) KEY (name) VALUES
('Herman Miller Aeron Chair', 'Ergonomic office chair with PostureFit SL, Size B', 1395.00, 15, 'FURNITURE', 'Graphite,Carbon,Mineral', 'https://images.unsplash.com/photo-1505843490538-5133c6c7d0e1?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, image_url) KEY (name) VALUES
('Kindle Paperwhite', 'Waterproof e-reader with 6.8" display and adjustable warm light', 139.99, 200, 'ELECTRONICS', 'https://images.unsplash.com/photo-1592496001020-d31bd830651f?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, image_url) KEY (name) VALUES
('Mechanical Keyboard', 'Custom 75% mechanical keyboard with hot-swap Cherry MX switches', 189.99, 75, 'ELECTRONICS', 'https://images.unsplash.com/photo-1595225476474-87563907a212?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, image_url) KEY (name) VALUES
('Ultrawide Monitor 34"', 'WQHD 3440x1440 IPS panel, 144Hz, USB-C dock', 799.99, 30, 'ELECTRONICS', 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, image_url) KEY (name) VALUES
('Leather Messenger Bag', 'Full-grain leather messenger bag, fits 15" laptop, water-resistant', 249.99, 50, 'ACCESSORIES', 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, image_url) KEY (name) VALUES
('Smart Water Bottle', 'Temperature-tracking water bottle with hydration reminders, 20oz', 49.99, 150, 'ACCESSORIES', 'https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=500&q=80');

MERGE INTO products (name, description, price, stock, category, image_url) KEY (name) VALUES
('Desk LED Light Bar', 'Monitor screen bar light with auto-dimming and color temperature control', 89.99, 120, 'ELECTRONICS', 'https://images.unsplash.com/photo-1517999144091-3d9dca6d1e43?auto=format&fit=crop&w=500&q=80');
