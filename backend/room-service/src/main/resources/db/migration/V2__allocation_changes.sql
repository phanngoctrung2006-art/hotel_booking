CREATE TABLE allocation_changes (
  booking_id BIGINT NOT NULL, change_id CHAR(36) NOT NULL, result JSON NOT NULL,
  PRIMARY KEY (booking_id,change_id), FOREIGN KEY (booking_id) REFERENCES allocations(booking_id)
);
