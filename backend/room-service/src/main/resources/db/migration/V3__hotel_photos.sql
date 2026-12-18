CREATE TABLE hotel_photos (
 id CHAR(36) PRIMARY KEY, hotel_id BIGINT NOT NULL, room_id BIGINT,
 mime VARCHAR(25) NOT NULL, content MEDIUMBLOB NOT NULL, uploaded_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 INDEX photo_hotel (hotel_id,room_id,uploaded_at),
 FOREIGN KEY(hotel_id) REFERENCES hotels(id), FOREIGN KEY(room_id) REFERENCES rooms(id)
);
