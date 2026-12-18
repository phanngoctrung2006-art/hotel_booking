CREATE TABLE hotels (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(160) NOT NULL, city VARCHAR(100) NOT NULL,
  address VARCHAR(255) NOT NULL, description TEXT NOT NULL, image_url VARCHAR(512) NOT NULL,
  time_zone VARCHAR(64) NOT NULL DEFAULT 'Asia/Ho_Chi_Minh'
);
CREATE INDEX hotels_city ON hotels(city);
CREATE TABLE room_types (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, hotel_id BIGINT NOT NULL, name VARCHAR(100) NOT NULL,
  capacity INT NOT NULL, base_price DECIMAL(14,0) NOT NULL,
  UNIQUE (hotel_id, name), FOREIGN KEY (hotel_id) REFERENCES hotels(id)
);
CREATE TABLE rooms (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, room_type_id BIGINT NOT NULL, number VARCHAR(40) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE, UNIQUE (room_type_id, number), FOREIGN KEY (room_type_id) REFERENCES room_types(id)
);
CREATE TABLE room_prices (
  room_id BIGINT NOT NULL, price_date DATE NOT NULL, price DECIMAL(14,0) NOT NULL,
  PRIMARY KEY (room_id, price_date), FOREIGN KEY (room_id) REFERENCES rooms(id)
);
CREATE TABLE allocations (
  booking_id BIGINT PRIMARY KEY, hotel_id BIGINT, state VARCHAR(20) NOT NULL, expires_at DATETIME(6),
  result JSON, payload_hash CHAR(64)
);
CREATE TABLE room_inventory (
  room_id BIGINT NOT NULL, stay_date DATE NOT NULL, booking_id BIGINT NOT NULL,
  PRIMARY KEY (room_id, stay_date), INDEX inventory_booking (booking_id),
  FOREIGN KEY (room_id) REFERENCES rooms(id), FOREIGN KEY (booking_id) REFERENCES allocations(booking_id)
);
