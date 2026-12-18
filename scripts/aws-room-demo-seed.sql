-- StayViet Week 2 | demo-only room inventory | MySQL 8 / InnoDB.
-- Data from scripts/local-room-demo.sql, SHA-256:
-- f6289b67e93b45cf09bed5e8b9f572b754a0c44038bc4741a24c59b1f1485a73
-- Run in one dedicated mysql CLI session, batch mode, WITHOUT --force.
-- Intentional hard assertions: scalar subqueries return >1 row and abort on mismatch.
-- The four room catalog tables must be empty; do not run on a populated database.
USE room_db;
SET NAMES utf8mb4 COLLATE utf8mb4_0900_ai_ci;
SET SESSION TRANSACTION ISOLATION LEVEL SERIALIZABLE;
SELECT GET_LOCK('stayviet.room_db.aws-week2-fixture', 8) INTO @demo_lock;
SELECT (SELECT 1 UNION ALL SELECT 1 FROM DUAL WHERE COALESCE(@demo_lock,0) <> 1)
INTO @assert_lock;
START TRANSACTION;
SELECT (SELECT 1 UNION ALL SELECT 1 FROM DUAL
        WHERE (SELECT COUNT(*) FROM information_schema.TABLES
               WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME IN ('hotels','room_types','rooms','hotel_amenities')
                 AND ENGINE='InnoDB') <> 4)
INTO @assert_transactional_tables;
SELECT (SELECT 1 UNION ALL SELECT 1 FROM DUAL
        WHERE EXISTS(SELECT 1 FROM hotels)
           OR EXISTS(SELECT 1 FROM room_types)
           OR EXISTS(SELECT 1 FROM rooms)
           OR EXISTS(SELECT 1 FROM hotel_amenities))
INTO @assert_empty_fixture;

INSERT INTO hotels (id,name,city,address,description,image_url) VALUES
(9101,'An Hải Beach House','Đà Nẵng','Sơn Trà','Khách sạn demo gần bờ biển, phù hợp cho kỳ nghỉ cùng gia đình.','/photos/coast.jpg'),
(9102,'Vườn Thông Retreat','Đà Lạt','Phường Xuân Hương','Chỗ nghỉ demo ở cao nguyên với không gian hướng ra vườn.','/photos/garden.jpg'),
(9103,'Hồ Gươm Residence','Hà Nội','Hoàn Kiếm','Chỗ nghỉ demo để khám phá khu phố cổ.','/photos/room.jpg'),
(9104,'Sơn Trà Riverside','Đà Nẵng','An Hải','Khách sạn demo gần sông Hàn với nhiều loại phòng.','/photos/garden.jpg');
INSERT INTO room_types (id,hotel_id,name,capacity,base_price) VALUES
(9111,9101,'Standard',2,950000),(9112,9101,'Deluxe',3,1550000),
(9121,9102,'Standard',2,1100000),(9122,9102,'Family',4,1900000),
(9131,9103,'Superior',2,1250000),(9132,9103,'Deluxe',3,1650000),
(9141,9104,'Standard',2,760000),(9142,9104,'Deluxe',3,1150000);
INSERT INTO rooms (id,room_type_id,number) VALUES
(9211,9111,'101'),(9212,9111,'102'),(9213,9111,'103'),(9214,9112,'201'),(9215,9112,'202'),
(9221,9121,'11'),(9222,9121,'12'),(9223,9122,'21'),
(9231,9131,'201'),(9232,9131,'202'),(9233,9132,'301'),
(9241,9141,'11'),(9242,9141,'12'),(9243,9142,'21');
INSERT INTO hotel_amenities (hotel_id,label) VALUES
(9101,'Hồ bơi'),(9101,'Wi-Fi'),(9101,'Bãi đỗ xe'),
(9102,'Wi-Fi'),(9102,'Bãi đỗ xe'),(9102,'Sân vườn'),
(9103,'Wi-Fi'),(9103,'Bữa sáng'),(9104,'Wi-Fi'),(9104,'Bữa sáng');

-- Mở rộng danh mục demo, không sửa bất kỳ hàng hiện hữu nào khi nạp lại.
-- Dải ID 951001-951009 / 9520xx / 9530xx chỉ dùng cho các điểm đến giả lập này.

INSERT INTO hotels (id, name, city, address, description, image_url) VALUES
(951001, 'Sân Gạch Heritage Stay', 'Hội An', 'Khu phố cổ (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Gợi ý lưu trú gần phố đèn lồng và các con hẻm yên tĩnh.', '/photos/garden.jpg'),
(951002, 'Cát Xanh Bay House', 'Nha Trang', 'Khu ven biển (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Chỗ nghỉ gia đình với không gian sáng và phong cách bên vịnh.', '/photos/coast.jpg'),
(951003, 'Vườn Dừa Island Lodge', 'Phú Quốc', 'Khu đảo phía tây (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Không gian lấy cảm hứng từ vườn nhiệt đới và những chuyến nghỉ đảo.', '/photos/coast.jpg'),
(951004, 'Mây Qua Núi Lodge', 'Sa Pa', 'Khu sườn đồi (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Gợi ý cho kỳ nghỉ miền núi, phù hợp nhóm nhỏ và gia đình.', '/photos/garden.jpg'),
(951005, 'Trầm Hương Riverside Stay', 'Huế', 'Khu ven sông Hương (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Nơi lưu trú theo phong cách mộc mạc để khám phá cố đô.', '/photos/garden.jpg'),
(951006, 'Gió Vịnh Harbor Stay', 'Hạ Long', 'Khu gần bến vịnh (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Chỗ nghỉ theo chủ đề biển, thuận tiện cho hành trình ngắm vịnh.', '/photos/coast.jpg'),
(951007, 'Sông Xanh Valley Lodge', 'Ninh Bình', 'Khu đồng bằng ven núi (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Không gian yên tĩnh lấy cảm hứng từ sông và núi đá vôi.', '/photos/garden.jpg'),
(951008, 'Bến Sớm Mekong Stay', 'Cần Thơ', 'Khu ven sông (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Gợi ý lưu trú cho chuyến khám phá chợ nổi và miền sông nước.', '/photos/room.jpg'),
(951009, 'Nắng Nhẹ Seaside House', 'Quy Nhơn', 'Khu ven biển (địa chỉ demo)',
 'Chỗ nghỉ giả lập của StayViet. Chỗ nghỉ gần biển theo phong cách đơn giản, phù hợp kỳ nghỉ ngắn.', '/photos/coast.jpg');

INSERT INTO room_types (id, hotel_id, name, capacity, base_price)
SELECT 952000 + (h.id - 951000) * 10 + t.slot_no, h.id, t.name, t.capacity,
       CASE WHEN t.slot_no = 1 THEN rates.standard_rate ELSE rates.family_rate END
FROM hotels h
JOIN (
    SELECT 951001 AS hotel_id, 820000 AS standard_rate, 1380000 AS family_rate
    UNION ALL SELECT 951002, 1020000, 1680000
    UNION ALL SELECT 951003, 1250000, 1980000
    UNION ALL SELECT 951004, 890000, 1450000
    UNION ALL SELECT 951005, 680000, 1150000
    UNION ALL SELECT 951006, 990000, 1640000
    UNION ALL SELECT 951007, 730000, 1270000
    UNION ALL SELECT 951008, 720000, 1210000
    UNION ALL SELECT 951009, 810000, 1420000
) rates ON rates.hotel_id = h.id
CROSS JOIN (
    SELECT 1 AS slot_no, 'Tiêu chuẩn' AS name, 2 AS capacity
    UNION ALL SELECT 2, 'Gia đình', 4
) t
WHERE (h.id, h.name, h.city) IN (
    (951001, 'Sân Gạch Heritage Stay', 'Hội An'),
    (951002, 'Cát Xanh Bay House', 'Nha Trang'),
    (951003, 'Vườn Dừa Island Lodge', 'Phú Quốc'),
    (951004, 'Mây Qua Núi Lodge', 'Sa Pa'),
    (951005, 'Trầm Hương Riverside Stay', 'Huế'),
    (951006, 'Gió Vịnh Harbor Stay', 'Hạ Long'),
    (951007, 'Sông Xanh Valley Lodge', 'Ninh Bình'),
    (951008, 'Bến Sớm Mekong Stay', 'Cần Thơ'),
    (951009, 'Nắng Nhẹ Seaside House', 'Quy Nhơn')
)
  AND h.description LIKE 'Chỗ nghỉ giả lập của StayViet.%'
  AND h.address LIKE '% (địa chỉ demo)';

INSERT INTO rooms (id, room_type_id, number)
SELECT 953000 + (h.id - 951000) * 10 + fixture.slot_no, t.id, fixture.room_no
FROM hotels h
CROSS JOIN (
    SELECT 1 AS slot_no, 1 AS type_slot, 'Tiêu chuẩn' AS type_name, 2 AS capacity, '101' AS room_no
    UNION ALL SELECT 2, 1, 'Tiêu chuẩn', 2, '102'
    UNION ALL SELECT 3, 2, 'Gia đình', 4, '201'
) fixture
JOIN room_types t ON t.id = 952000 + (h.id - 951000) * 10 + fixture.type_slot
    AND t.hotel_id = h.id AND t.name = fixture.type_name AND t.capacity = fixture.capacity
WHERE (h.id, h.name, h.city) IN (
    (951001, 'Sân Gạch Heritage Stay', 'Hội An'),
    (951002, 'Cát Xanh Bay House', 'Nha Trang'),
    (951003, 'Vườn Dừa Island Lodge', 'Phú Quốc'),
    (951004, 'Mây Qua Núi Lodge', 'Sa Pa'),
    (951005, 'Trầm Hương Riverside Stay', 'Huế'),
    (951006, 'Gió Vịnh Harbor Stay', 'Hạ Long'),
    (951007, 'Sông Xanh Valley Lodge', 'Ninh Bình'),
    (951008, 'Bến Sớm Mekong Stay', 'Cần Thơ'),
    (951009, 'Nắng Nhẹ Seaside House', 'Quy Nhơn')
)
  AND h.description LIKE 'Chỗ nghỉ giả lập của StayViet.%'
  AND h.address LIKE '% (địa chỉ demo)';

INSERT INTO hotel_amenities (hotel_id, label)
SELECT h.id, amenity.label
FROM hotels h
CROSS JOIN (
    SELECT 'Wi-Fi' AS label
    UNION ALL SELECT 'Bữa sáng'
    UNION ALL SELECT 'Bãi đỗ xe'
) amenity
WHERE (h.id, h.name, h.city) IN (
    (951001, 'Sân Gạch Heritage Stay', 'Hội An'),
    (951002, 'Cát Xanh Bay House', 'Nha Trang'),
    (951003, 'Vườn Dừa Island Lodge', 'Phú Quốc'),
    (951004, 'Mây Qua Núi Lodge', 'Sa Pa'),
    (951005, 'Trầm Hương Riverside Stay', 'Huế'),
    (951006, 'Gió Vịnh Harbor Stay', 'Hạ Long'),
    (951007, 'Sông Xanh Valley Lodge', 'Ninh Bình'),
    (951008, 'Bến Sớm Mekong Stay', 'Cần Thơ'),
    (951009, 'Nắng Nhẹ Seaside House', 'Quy Nhơn')
)
  AND h.description LIKE 'Chỗ nghỉ giả lập của StayViet.%'
  AND h.address LIKE '% (địa chỉ demo)';

SELECT COUNT(*),COUNT(DISTINCT city) INTO @hotels,@cities FROM hotels;
SELECT COUNT(*) INTO @room_types FROM room_types;
SELECT COUNT(*) INTO @rooms FROM rooms;
SELECT COUNT(*),COUNT(DISTINCT label) INTO @amenity_links,@amenity_labels FROM hotel_amenities;
SELECT (SELECT 1 UNION ALL SELECT 1 FROM DUAL
        WHERE NOT (@hotels=13 AND @cities=12 AND @room_types=26 AND @rooms=41
                   AND @amenity_links=37 AND @amenity_labels=5))
INTO @assert_exact_counts;
COMMIT;
DO RELEASE_LOCK('stayviet.room_db.aws-week2-fixture');
SELECT JSON_OBJECT('hotels',@hotels,'cities',@cities,'roomTypes',@room_types,
                   'rooms',@rooms,'amenityLinks',@amenity_links,'amenityLabels',@amenity_labels);
