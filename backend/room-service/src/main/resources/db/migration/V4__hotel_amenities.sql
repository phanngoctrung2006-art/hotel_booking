CREATE TABLE hotel_amenities (
  hotel_id BIGINT NOT NULL,
  label VARCHAR(80) NOT NULL,
  PRIMARY KEY (hotel_id,label),
  INDEX amenities_label (label,hotel_id),
  FOREIGN KEY (hotel_id) REFERENCES hotels(id)
);
