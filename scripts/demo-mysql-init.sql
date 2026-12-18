CREATE DATABASE IF NOT EXISTS user_db CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS booking_db CHARACTER SET utf8mb4;
GRANT ALL PRIVILEGES ON user_db.* TO 'stayviet_demo'@'%';
GRANT ALL PRIVILEGES ON booking_db.* TO 'stayviet_demo'@'%';
