CREATE TABLE bookings (
 id BIGINT PRIMARY KEY AUTO_INCREMENT, user_id BIGINT NOT NULL, email VARCHAR(254) NOT NULL,
 hotel_id BIGINT NOT NULL, idempotency_key VARCHAR(100) NOT NULL, request_hash CHAR(64) NOT NULL,
 status VARCHAR(24) NOT NULL, request JSON NOT NULL, allocation JSON, failure JSON, change_request JSON,
 check_in DATE NOT NULL, check_out DATE NOT NULL, check_in_at DATETIME(6), cancel_deadline DATETIME(6),
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6), deadline DATETIME(6) NOT NULL,
 cancelled_at DATETIME(6), completed_at DATETIME(6),
 UNIQUE (user_id,idempotency_key), INDEX bookings_work (status,deadline), INDEX bookings_hotel (hotel_id,id)
);
CREATE TABLE stay_records (
 booking_id BIGINT NOT NULL, room_id BIGINT NOT NULL, actual_check_in DATETIME(6),
 actual_check_out DATETIME(6), PRIMARY KEY(booking_id,room_id), FOREIGN KEY(booking_id) REFERENCES bookings(id)
);
CREATE TABLE documents (
 id CHAR(36) PRIMARY KEY, user_id BIGINT NOT NULL, booking_id BIGINT, doc_type VARCHAR(20) NOT NULL,
 mime VARCHAR(25) NOT NULL, content MEDIUMBLOB NOT NULL, created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 INDEX documents_booking (booking_id), FOREIGN KEY (booking_id) REFERENCES bookings(id)
);
CREATE TABLE outbox (
 event_id CHAR(36) PRIMARY KEY, booking_id BIGINT NOT NULL, type VARCHAR(32) NOT NULL, payload JSON NOT NULL,
 sent BOOLEAN NOT NULL DEFAULT FALSE, UNIQUE (booking_id,type), INDEX outbox_pending (sent,event_id)
);
