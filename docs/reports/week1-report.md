# Báo cáo tiến độ Tuần 1 — Hotel Booking System (Microservices on ECS)

- **Sinh viên thực hiện:** Phan Ngọc Trung — MSSV: 24110366 (làm cá nhân)
- **Giảng viên hướng dẫn:** Thầy Huỳnh Xuân Phụng
- **Thời gian thực hiện trong tuần:** 12.5 giờ
- **Repository GitHub:** https://github.com/phanngoctrung2006-art/hotel_booking

---

## 1. Tìm hiểu yêu cầu đề tài và ràng buộc AWS Learner Lab

Trong tuần đầu tiên, em đọc kỹ mô tả đề tài và rà soát toàn bộ giới hạn của tài khoản AWS Academy Learner Lab để chốt hướng thiết kế ngay từ đầu, tránh việc đến tuần 2–3 mới phát hiện dịch vụ bị chặn hoặc phát sinh nhiều chi phí:

- Về sản phẩm dự kiến: hệ thống đặt phòng khách sạn tách thành nhiều microservice độc lập chạy trên ECS Fargate, đứng sau Application Load Balancer (routing theo path), kết hợp giao tiếp đồng bộ (REST) và bất đồng bộ (SNS/SQS), dữ liệu dùng cả RDS và DynamoDB, log tập trung trên CloudWatch và có đầy đủ sơ đồ kiến trúc.
- Về 4 yêu cầu nâng cao của đợt này:
  1. Chạy load test trên luồng đặt phòng để tìm ra microservice bị nghẽn cổ chai và đề xuất mức scale hợp lý.
  2. Triển khai service trên nhiều subnet/AZ khác nhau và kiểm chứng khả năng failover của ALB khi một AZ gặp sự cố.
  3. Cấu hình CloudWatch Alarms cho từng service (task health, tỷ lệ lỗi) và bắn cảnh báo qua SNS.
  4. Định nghĩa toàn bộ ECS cluster, services, ALB và databases trong một file CloudFormation duy nhất có hỗ trợ scale-to-zero khi không sử dụng.
- Về quy định và giới hạn Learner Lab: chỉ dùng region `us-east-1` hoặc `us-west-2`, dùng `LabRole` / `LabInstanceProfile` có sẵn (không tạo mới IAM user/role), mọi tài nguyên đều phải gắn tag `Project` và `Owner`, và phải dừng/xóa hoặc đưa số task về 0 sau mỗi lần thực hành để giữ credit.

---

## 2. Phân tích bài toán và thiết kế kiến trúc hệ thống

Từ yêu cầu đề tài, em phân tách hệ thống thành 5 ứng dụng chạy độc lập (1 frontend + 4 backend microservices), không dùng chung database:

- **Frontend (`frontend/`, port 3000):** xây dựng bằng Next.js + TypeScript, phục vụ giao diện cho 3 nhóm người dùng là Guest (chưa đăng nhập: xem/tìm phòng), Customer (đăng ký/đăng nhập, đặt phòng, hủy, đổi ngày, xem thông báo) và Admin (quản lý khách sạn, phòng, giá theo ngày, ảnh và check-in/check-out). Hệ thống không tích hợp cổng thanh toán trực tuyến.
- **User Service (`backend/user-service/`, Spring Boot, port 8081, DB `user_db`):** quản lý tài khoản, vai trò (`CUSTOMER`, `ADMIN`), đăng nhập mật khẩu (BCrypt/Argon2) cấp JWT, refresh token, đổi/quên mật khẩu, đăng nhập Google OIDC và gửi mã OTP xác thực email (lưu mã dạng HMAC/hash trong bảng `verification_codes`). Các service còn lại tự xác minh chữ ký JWT chứ không cần gọi ngược sang User Service ở mỗi request.
- **Room Service (`backend/room-service/`, Spring Boot, port 8082, DB `room_db`):** quản lý khách sạn, loại phòng, phòng, tiện nghi, giá theo ngày (`room_prices`), tồn phòng theo ngày (`room_inventory`) và giữ phòng tạm (`room_reservations`). Chống double booking bằng khóa chính kết hợp `(room_id, stay_date)` trong transaction; ảnh khách sạn/phòng lưu trên Amazon S3.
- **Booking Service (`backend/booking-service/`, Spring Boot, port 8083, DB `booking_db`):** xử lý tạo đơn, hủy đơn, đổi ngày đặt phòng, lưu danh sách khách lưu trú (`booking_guests`), lịch sử trạng thái và check-in/check-out (`stay_records`). Dùng bảng `outbox_events` theo mẫu Transactional Outbox để ghi nhận sự kiện cùng transaction với đơn đặt phòng, sau đó publisher mới đẩy sang SNS để tránh mất sự kiện.
- **Notification Service (`backend/notification-service/`, Spring Boot):** đóng vai trò SQS worker nhận message từ `notification-queue` và `auth-mail-queue` (mỗi queue đều gắn DLQ để hứng message lỗi). Dữ liệu thông báo web, chống xử lý trùng và trạng thái gửi mail được thiết kế trên 4 bảng DynamoDB (`Notifications` kèm GSI `UserNotificationsIndex`, `ProcessedEvents` có TTL, `NotificationPreferences`, `NotificationDeliveries`) và gửi email thực tế qua JavaMailSender (SMTP TLS cổng 587).

---

## 3. Thiết kế và hoàn thiện bộ 19 sơ đồ (`.drawio` và `.png`)

Em đã hoàn thiện toàn bộ 19 sơ đồ thiết kế hệ thống và xuất đầy đủ sang định dạng ảnh PNG để tiện theo dõi trực tiếp trên GitHub:

- Thư mục file gốc `.drawio`: https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/diagram/diagram
- Thư mục ảnh `.png`: https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/diagram/diagram_PNG

Chi tiết các sơ đồ đã thực hiện:
- **Use Case & Kiến trúc tổng thể:**
  - `01-use-case`: đầy đủ tác nhân Guest, Customer, Admin và phạm vi chức năng.
  - [02-microservices-architecture.drawio.png](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/diagram/diagram_PNG/02-microservices-architecture.drawio.png): mô tả cách ALB định tuyến path tới Frontend (`:3000`), User (`:8081`), Room (`:8082`), Booking (`:8083`), luồng REST nội bộ giữa Booking và Room, cơ chế Outbox đẩy qua SNS/SQS/DLQ tới Notification Service, kết nối S3, Google OIDC và SMTP 587.
- **Thiết kế dữ liệu (ERD MySQL & DynamoDB):**
  - `03-user-service-erd`: 7 bảng trong `user_db` (`users`, `roles`, `user_roles`, `refresh_tokens`, `password_reset_tokens`, `user_identities`, `verification_codes`).
  - `04-room-service-erd`: 10 bảng trong `room_db` (`hotels`, `hotel_images`, `room_types`, `rooms`, `room_images`, `amenities`, `room_amenities`, `room_inventory`, `room_prices`, `room_reservations`).
  - `05-booking-service-erd`: 7 bảng trong `booking_db` (`bookings`, `booking_details`, `booking_guests`, `booking_status_history`, `outbox_events`, `booking_changes`, `stay_records`).
  - `06-notification-data-model`: thiết kế 4 bảng DynamoDB theo access pattern và ghi nguyên tử bằng `TransactWriteItems`.
- **11 Sequence Diagrams cho các nghiệp vụ chính và mở rộng:**
  - Luồng cơ bản: `07-login-sequence`, `08-view-room-sequence`, `09-booking-sequence` (luồng chính dùng để load test), `10-cancel-booking-sequence`.
  - Luồng mở rộng: `13-google-login-sequence`, `14-otp-sequence`, `15-change-password-sequence`, `16-manage-images-sequence`, `17-change-booking-sequence`, `18-email-notification-sequence`, `19-check-in-out-sequence`.
- **Hạ tầng mạng và AWS:**
  - [11-network-architecture.drawio.png](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/diagram/diagram_PNG/11-network-architecture.drawio.png): chi tiết VPC, 6 subnets qua 2 AZ, 3 Route Tables, Gateway Endpoints và luồng Security Groups.
  - [12-aws-architecture.drawio.png](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/diagram/diagram_PNG/12-aws-architecture.drawio.png): toàn cảnh các dịch vụ AWS theo từng tầng và các dịch vụ dùng chung ở cấp Region.

*(Trong tuần, sau khi hoàn thiện file CloudFormation thực tế, em đã quay lại đối chiếu và chỉnh sửa lại 3 sơ đồ `02`, `11`, `12` — cập nhật dải port `8081–8083`, chuyển từ mô hình 4 subnet sang 6 subnet 3 tầng, bổ sung S3/DynamoDB Gateway Endpoints và trạng thái Notification Service — rồi xuất lại toàn bộ ảnh PNG lên GitHub cho đồng bộ.)*

---

## 4. Cấu hình hạ tầng nền tảng trên AWS bằng CloudFormation

Em sử dụng AWS CloudFormation ([hotel-foundation.yaml](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/hotel-foundation.yaml)) để dựng toàn bộ phần hạ tầng nền tảng tại region `us-east-1`, đảm bảo có thể tái tạo nhanh và chưa bật các workload tốn phí (RDS instance, ALB, ECS tasks):

- **VPC và định tuyến mạng (`hotel-vpc`, CIDR `10.0.0.0/16`):**
  - Bật DNS support & DNS hostnames, tạo Internet Gateway (`hotel-igw`) và gắn vào VPC.
  - Tạo 6 subnets trải đều trên 2 Availability Zones (`us-east-1a`, `us-east-1b`):
    - Tầng Public: `hotel-public-a` (`10.0.0.0/24`) và `hotel-public-b` (`10.0.1.0/24`), gắn `hotel-public-rt` có default route `0.0.0.0/0 -> hotel-igw` để đặt ALB.
    - Tầng App Private: `hotel-app-private-a` (`10.0.2.0/24`) và `hotel-app-private-b` (`10.0.3.0/24`), gắn `hotel-app-rt`.
    - Tầng DB Private: `hotel-db-private-a` (`10.0.4.0/24`) và `hotel-db-private-b` (`10.0.5.0/24`), gắn `hotel-db-rt` không có route ra Internet.
  - Tạo 2 VPC Gateway Endpoints (`hotel-s3-endpoint` và `hotel-dynamodb-endpoint`, miễn phí trên AWS) gắn vào `hotel-app-rt`.
- **Security Groups (tách 7 nhóm riêng biệt):**
  - `hotel-alb-sg`: mở inbound HTTP (80) và HTTPS (443) từ `0.0.0.0/0`; egress chỉ được phép đi tới đúng port của `hotel-frontend-sg` (3000), `hotel-user-sg` (8081), `hotel-room-sg` (8082) và `hotel-booking-sg` (8083).
  - `hotel-frontend-sg`, `hotel-user-sg`, `hotel-room-sg`, `hotel-booking-sg`, `hotel-notification-sg`: chỉ nhận inbound từ `hotel-alb-sg` theo đúng port của từng service; bổ sung thêm rule cho phép `hotel-booking-sg` gọi nội bộ sang `hotel-room-sg` tại cổng 8082.
  - `hotel-rds-sg`: chỉ mở inbound TCP 3306 từ 3 security group của `user`, `room`, `booking`, đồng thời khóa egress bằng rule placeholder `127.0.0.1/32`.
- **ECR, S3, DB Subnet Group và ECS Cluster:**
  - Khởi tạo 5 ECR repositories (`hotel-frontend`, `hotel-user-service`, `hotel-room-service`, `hotel-booking-service`, `hotel-notification-service`), bật mã hóa AES256, `ImageTagMutability: IMMUTABLE` và gắn Lifecycle Policy (tự xóa ảnh untagged sau 7 ngày và chỉ giữ tối đa 10 ảnh gần nhất).
  - Tạo S3 bucket `hotel-booking-assets-<AccountId>-us-east-1` bật đủ 4 cờ `BlockPublicAccess`, `BucketOwnerEnforced` và mã hóa mặc định AES256.
  - Tạo `hotel-db-subnet-group` gồm 2 DB private subnets qua 2 AZ để sẵn sàng cho RDS ở tuần 2.
  - Khởi tạo sẵn ECS Cluster `hotel-cluster` (`CreateEcsCluster=true`, `CreateGatewayEndpoints=true`) và export `LabRoleArn` cùng toàn bộ ID/ARN tài nguyên ở phần `Outputs`. Hiện tại chưa có service hay task nào chạy trong cluster nên chi phí đang ở mức $0.
- **Tagging và kiểm tra tài nguyên:**
  - Lần chạy stack đầu tiên bị thiếu tag `Owner`, sau khi rà soát em đã bổ sung `Owner=PhanNgocTrung-24110366` vào toàn bộ 28 tài nguyên hỗ trợ tag (đồng bộ cùng `Project=HotelBooking`, `Environment=Dev`, `Week=1`, `ManagedBy=CloudFormation`) và chạy Update Stack thành công (`UPDATE_COMPLETE`).
  - Đã kiểm tra lại đủ tài nguyên trong CloudFormation (tab Resources/Outputs), kiểm tra Tag trên AWS Console / Tag Editor và chụp ảnh minh chứng (có Account ID, Region `us-east-1` và thời gian).

---

## 5. Tổ chức khung thư mục mã nguồn trên GitHub

Để chuẩn bị sẵn cho giai đoạn lập trình và tự động hóa ở các tuần tiếp theo, em đã khởi tạo cấu trúc thư mục hoàn chỉnh và đẩy lên GitHub:

- `frontend/` (https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/frontend): chia sẵn `public/`, `src/app/{(auth),(public),bookings,admin}/`, `src/components/{ui,layout,room,booking}/` và `src/lib/{api,auth,types}/`.
- `backend/` (https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/backend): tách 4 thư mục `user-service`, `room-service`, `booking-service`, `notification-service` theo cấu trúc chuẩn Spring Boot (`config`, `controller`, `dto`, `entity`, `exception`, `repository`, `security`, `service`, cùng package riêng như `storage` cho S3, `client`/`outbox` cho Booking, `consumer`/`mail` cho Notification, và `resources/db/migration/`).
- `load-test/` (https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/load-test): gồm `scripts/` và `results/` để lưu kịch bản k6/JMeter và kết quả đo bottleneck ở giai đoạn sau.
- `scripts/` (https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/scripts): chứa các script build/push ECR, scale-to-zero và kiểm thử failover.
- `docs/` (https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/docs): gồm `reports/` và `evidence/` để lưu tài liệu báo cáo và ảnh chụp minh chứng theo từng tuần.

---

## 6. Kế hoạch thực hiện Tuần 2

Sang Tuần 2, em sẽ tập trung hoàn thiện các chức năng chính (core features) của từng service và đưa lên chạy thử trên AWS:

1. **Chốt phương án mạng outbound cho ECS Fargate và API của Notification Service:** Trong quá trình kiểm tra file `hotel-foundation.yaml`, em nhận thấy `hotel-app-rt` hiện mới có Gateway Endpoints cho S3 và DynamoDB chứ chưa có NAT Gateway (để tiết kiệm chi phí Learner Lab). Nếu đặt ECS Task trong `AppSubnet`, các task sẽ bị kẹt khi pull image từ ECR, ghi CloudWatch Logs và gọi SNS/SQS/Google OIDC/SMTP. Do đó đầu tuần 2 em sẽ chuyển hướng cấu hình để ECS Fargate Tasks chạy trên `PublicSubnet` (`AssignPublicIp=ENABLED`, vẫn giữ Security Group chặn truy cập trực tiếp từ Internet, chỉ nhận traffic từ ALB), đồng thời chốt xem `notification-service` có cần mở thêm REST API đọc thông báo qua ALB hay giữ thuần SQS worker.
2. **Xây dựng các chức năng chính và kiểm thử local:** Tạo khung project Next.js cho `frontend` và 4 Spring Boot services trong `backend/` (xử lý trước các luồng chính: đăng ký/đăng nhập JWT, tìm/giữ phòng, đặt/hủy phòng kèm Outbox, nhận SQS lưu DynamoDB/gửi mail và endpoint health check), viết file migration SQL cho `user_db`, `room_db`, `booking_db`, viết `Dockerfile` và chạy thử ở máy trước bằng Docker Compose.
3. **Khởi tạo dịch vụ dữ liệu, messaging và deploy lên AWS:** Tạo RDS MySQL (Single-AZ gắn `hotel-db-subnet-group` và `hotel-rds-sg`), tạo 4 bảng DynamoDB, tạo SNS topic + SQS queues/DLQ; build và push 5 Docker images lên ECR; dựng Application Load Balancer (Target Groups + path-based routing) và chạy ECS Task Definitions/Services dùng `LabRole`.
4. **Kiểm thử từng thành phần và quản lý chi phí:** Test health check qua ALB, kiểm tra kết nối từng service tới RDS/DynamoDB/S3/SNS/SQS, và luôn đưa `DesiredCount` của các ECS Services về `0` sau mỗi buổi thực hành.
