CREATE TABLE booking_history (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  booking_id BIGINT NOT NULL,
  previous_status VARCHAR(24),
  status VARCHAR(24) NOT NULL,
  occurred_at DATETIME(6) NOT NULL,
  INDEX history_booking (booking_id,id),
  FOREIGN KEY (booking_id) REFERENCES bookings(id)
);
INSERT INTO booking_history(booking_id,status,occurred_at)
SELECT id,status,created_at FROM bookings;
