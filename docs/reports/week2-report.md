# Báo cáo tiến độ Tuần 2 — Hotel Booking System (Microservices on ECS)

- **Sinh viên thực hiện:** Phan Ngọc Trung — MSSV: 24110366 (làm cá nhân)
- **Giảng viên hướng dẫn:** Thầy Huỳnh Xuân Phụng
- **Thời gian thực hiện trong tuần:** [Điền số giờ thực tế, VD: 16 giờ]
- **Môi trường triển khai:** AWS Academy Learner Lab (`us-east-1`), Stack chính `hotel-foundation`
- **Repository GitHub:** https://github.com/phanngoctrung2006-art/hotel_booking

---

## 1. Mục tiêu Tuần 2 theo đề bài

Bám sát kế hoạch tuần 2 (*"implement the core features on AWS and test each component"*) và danh sách dịch vụ bắt buộc (**ECS Fargate, ECR, ELB, RDS, DynamoDB, SNS, SQS, CloudWatch, Scale services to 0 when not in use**), trong tuần 2 em đã hoàn thành:
1. Xây dựng mã nguồn lõi cho Frontend (Next.js) và 4 Backend Microservices (Spring Boot) cùng module dùng chung.
2. Kiểm thử chạy toàn bộ cụm ứng dụng ở môi trường local bằng Docker Compose.
3. Đóng gói 5 Docker images và đẩy lên Amazon ECR.
4. Triển khai RDS MySQL, DynamoDB, SNS/SQS/DLQ, Secrets Manager, ALB (công khai & nội bộ), API Gateway HTTPS (cùng origin) và 5 ECS Fargate Services lên AWS.
5. Nạp dữ liệu mẫu, kiểm thử từng thành phần, chạy thông các luồng trên website, kiểm tra đủ 72 tài nguyên gắn tag `Project`/`Owner` và thực hiện scale-to-zero (`0/0`) sau khi thử nghiệm.

---

## 2. Chi tiết mã nguồn Frontend & 4 Backend Microservices

### 2.1. Shared Module (`backend/common/`)
- Tập trung các DTO, enum (`NotificationEventType`), model (`ImageUpload`, `StoredImage`) và `NotificationClient` dùng chung giữa các microservice để tránh lặp code.

### 2.2. User Service (`backend/user-service/`, Spring Boot, port `8081`, DB `user_db`)
- **Chức năng:** đăng ký tài khoản, đăng nhập mật khẩu (BCrypt) cấp JWT, xác thực email bằng OTP, quên/đặt lại mật khẩu, đăng nhập Google OIDC (`GoogleAccountService`, `GoogleIdentity`) và phân quyền nhân viên/quản trị viên (`StaffAssignmentService`, `POST/GET /api/auth/staff`).
- **Database & Docker:** Flyway migration `V1__user.sql` và `backend/user-service/Dockerfile`.

### 2.3. Room Service (`backend/room-service/`, Spring Boot, port `8082`, DB `room_db`)
- **Chức năng:** quản lý khách sạn, loại phòng, phòng, tiện nghi, tìm kiếm/lọc phòng theo thành phố/ngày lưu trú/sức chứa, các API công khai (`/api/rooms/destinations`, `/api/rooms/amenities`), API giữ/xác nhận/giải phóng phòng phục vụ Booking Service và quản lý ảnh.
- **Database & Docker:** 4 file Flyway migration (`V1__room.sql`, `V2__allocation_changes.sql`, `V3__hotel_photos.sql`, `V4__hotel_amenities.sql`) và `backend/room-service/Dockerfile`.

### 2.4. Booking Service (`backend/booking-service/`, Spring Boot, port `8083`, DB `booking_db`)
- **Chức năng:** tạo đơn đặt phòng (`CreateBookingService`), hủy đơn (`CancelBookingService`), đổi ngày đặt phòng (`ChangeBookingDatesService`), nhân viên duyệt đơn (`ApproveBookingService`), quản lý giấy tờ khách lưu trú (`GuestDocumentController`, `GuestDocumentService`), check-in/check-out (`StayController`, `StayService`), gọi đồng bộ sang Room Service qua `RoomClient` và phát sự kiện bất đồng bộ qua **Transactional Outbox** (`BookingOutboxPublisher`).
- **Database & Docker:** 3 file Flyway migration (`V1__booking.sql`, `V2__booking_history.sql`, `V3__booking_customer_name.sql`) và `backend/booking-service/Dockerfile`.

### 2.5. Notification Service (`backend/notification-service/`, Spring Boot, port `8084`)
- **Chức năng:** lắng nghe message từ SQS (`notification-queue`, `auth-mail-queue`), lưu thông báo web vào **DynamoDB (`hotel-notifications`)**, cung cấp API đọc/đánh dấu đã đọc thông báo (`/api/notifications`) và gửi email qua SMTP TLS (`JavaMailSender`); đóng gói bằng `backend/notification-service/Dockerfile`.

### 2.6. Frontend (`frontend/`, Next.js + TypeScript, port `3000`)
- **Giao diện & Luồng:** xây dựng đầy đủ các trang tại `frontend/src/app/`:
  - Công khai: trang chủ (`(public)/page.tsx`), tìm kiếm (`(public)/search`), chi tiết khách sạn & tồn phòng (`(public)/hotels/[id]`).
  - Xác thực: đăng nhập, đăng ký, xác thực email OTP, quên/đặt lại mật khẩu (`(auth)/*`).
  - Đặt phòng & Thông báo: tạo đơn + upload giấy tờ (`bookings/new`), danh sách & chi tiết đơn (`bookings`, `bookings/[id]`), thông báo web (`notifications`).
  - Quản trị: quản lý phòng/khách sạn/đơn và phân công nhân viên (`admin`, `admin/staff`).
- **Đóng gói:** `frontend/Dockerfile` và `frontend/.dockerignore`.

---

## 3. Kiểm thử Local bằng Docker Compose & Đẩy Image lên Amazon ECR

- **Môi trường Local:** cấu hình `compose.local.yaml`, `compose.stayviet.yaml`, `compose.stayviet.legacy.yaml`, `compose.stayviet.legacy-db.yaml` cùng các script (`scripts/run-local.ps1`, `scripts/start-stayviet-docker.ps1`, `scripts/smoke-local.py`) để chạy toàn bộ Frontend + 4 Backend + MySQL + LocalStack trên máy cá nhân trước khi triển khai AWS.
- **Đẩy Image lên Amazon ECR:** sử dụng script `scripts/publish-stayviet-ecr.ps1` và `scripts/publish_stayviet_ecr.py` để build và push đủ **5 Docker images** (`frontend`, `user-service`, `room-service`, `booking-service`, `notification-service`) lên 5 repositories ECR trong `us-east-1` với tag chung `stayviet-20261216t134055z-dd5b676b`.

---

## 4. Quá trình triển khai lên AWS (`us-east-1`) & Xử lý sự cố thực tế

Em triển khai và mở rộng hạ tầng bằng CloudFormation ([hotel-foundation.yaml](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/hotel-foundation.yaml), [infra/stayviet-private-frontend.yaml](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/infra/stayviet-private-frontend.yaml), [infra/stayviet-https-edge.yaml](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/infra/stayviet-https-edge.yaml)):

1. **Hạ tầng dữ liệu, Messaging & Secrets:**
   - Khởi tạo **RDS MySQL private (`hotel-mysql`)** nằm trong `hotel-db-subnet-group`, chạy Flyway migration thành công cho 3 schema `user_db`, `room_db`, `booking_db`.
   - Chạy one-off ECS task (`89cb248d6e5f41ed88fedda4f6023c24`) thực thi [scripts/aws-room-demo-seed.sql](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/scripts/aws-room-demo-seed.sql) nạp vào `room_db`: **13 khách sạn, 12 thành phố, 26 loại phòng, 41 phòng, 37 liên kết tiện ích và 5 nhãn tiện ích**.
   - Cấu hình **SNS topic**, **SQS queue chính + DLQ**, bảng **DynamoDB (`hotel-notifications`)** và **AWS Secrets Manager** để quản lý thông tin nhạy cảm (không hardcode secret trong code/báo cáo).
2. **Xử lý giao tiếp nội bộ & sự cố Health Check:**
   - Do Learner Lab từ chối quyền tạo HTTP namespace của Cloud Map, em chuyển giao tiếp nội bộ giữa các backend sang **ALB nội bộ** (4 target groups cổng `8081–8084`).
   - Trong lượt cập nhật mở API công khai cho Room, stack gặp `UPDATE_ROLLBACK_COMPLETE` lúc 16:48:18 ICT (17/12/2026) do circuit breaker kích hoạt khi Room không qua health check nội bộ. Em đã điều chỉnh health check của target group Room về `/actuator/health` (matcher `200`, interval `20s`, timeout `5s`, healthy `2`, unhealthy `3`), cập nhật lại thành công (`UPDATE_COMPLETE` lúc 16:57:02 ICT).
3. **Cấu hình HTTPS cùng-origin qua API Gateway + VPC Link:**
   - Triển khai **ALB công khai (`hotel-alb`)** cho frontend, và bổ sung **API Gateway HTTP API (HTTPS)** kết nối qua VPC Link tới ALB nội bộ để phục vụ đồng bộ cả Frontend (`:3000`) lẫn 4 nhóm API backend (`/api/auth/*`, `/api/rooms/*`, `/api/bookings/*`, `/api/notifications/*`) trên **cùng một origin HTTPS** do AWS cấp.
4. **Chạy đủ 5 ECS Fargate Services & Kiểm thử:**
   - Tăng `DesiredCount` của cả 5 ECS Services lên `1/1`, toàn bộ 4 target group backend đạt **Healthy** và ghi log tập trung về **CloudWatch**.
   - **Smoke test nội bộ (`AWS_PRIVATE_SMOKE_OK`):** 4 endpoint `/actuator/health` và API danh mục trả `200`, các API cần xác thực trả `401 SIGN_IN_REQUIRED` khi không có token.
   - **Kiểm thử trên trình duyệt Edge qua HTTPS:** mở trang chủ (`200`), tìm phòng Đà Nẵng (`19–21/12/2026`, hiển thị *An Hải Beach House*, *Sơn Trà Riverside*), mở chi tiết khách sạn Hội An (hiển thị *Tiêu chuẩn còn 2 phòng, Gia đình còn 1 phòng*), và chạy thông các luồng nghiệp vụ trên website.
5. **Kiểm tra Tag & Scale-to-zero:**
   - Kiểm tra qua AWS Resource Tagging API xác nhận **72 tài nguyên** mang đủ `Owner=PhanNgocTrung-24110366` và `Project=HotelBooking`.
   - Lúc 12:46:47 ICT ngày 18/12/2026, thực hiện **scale-to-zero** (`Desired=0, Pending=0, Running=0`) cho toàn bộ 5 ECS Services để tối ưu chi phí Learner Lab.

---

## 5. Danh sách Commit trên GitHub & Minh chứng Tuần 2

- **Các commit chính trong Tuần 2 (bấm trực tiếp để xem chi tiết):**
  - Triển khai `frontend`: https://github.com/phanngoctrung2006-art/hotel_booking/commit/4053cfc
  - Triển khai `user-service`: https://github.com/phanngoctrung2006-art/hotel_booking/commit/5205442
  - Triển khai `room-service`: https://github.com/phanngoctrung2006-art/hotel_booking/commit/e54e169
  - Triển khai `booking-service`: https://github.com/phanngoctrung2006-art/hotel_booking/commit/7025503
  - Triển khai `notification-service`: https://github.com/phanngoctrung2006-art/hotel_booking/commit/02dc9ac
  - Đồng bộ toàn bộ code, Dockerfile, migration, CloudFormation, scripts và minh chứng lên `main`: https://github.com/phanngoctrung2006-art/hotel_booking/commit/b07d699
  - Merge sạch 5 nhánh `feat/*` vào `main`: https://github.com/phanngoctrung2006-art/hotel_booking/commit/cd32744
- **Tài liệu & bộ ảnh minh chứng:**
  - Báo cáo kỹ thuật Tuần 2: https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/reports/week2-report.md
  - Thư mục ảnh minh chứng AWS Console & Website: https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/docs/evidence/week2

---

## 6. Kế hoạch thực hiện Tuần 3

Theo lộ trình tuần 3 (*"integration, security, monitoring (CloudWatch), and automation/IaC where applicable"*), em dự kiến thực hiện các công việc sau:

1. **Integration (Tích hợp đầu cuối):** kiểm thử và lưu minh chứng đầy đủ luồng có xác thực trên AWS (đăng nhập → đặt phòng → nhân viên xác nhận/hủy → Outbox → SNS/SQS → DynamoDB & gửi email SMTP thật).
2. **Security:** rà soát lại phân quyền JWT/RBAC, Secrets Manager, Security Groups và quyền truy cập ảnh giấy tờ riêng tư trên S3.
3. **Monitoring & Multi-AZ Failover (Yêu cầu nâng cao #2, #3):** triển khai mỗi ECS Service trên nhiều subnet/AZ và kiểm chứng khả năng failover của ALB khi tắt task ở 1 AZ; cấu hình CloudWatch Alarms theo từng service (task health, error rate) kết hợp SNS alert qua email.
4. **Automation / IaC (Yêu cầu nâng cao #4):** gộp ECS Cluster, Services, ALB và Databases vào **1 template CloudFormation duy nhất** có hỗ trợ scale-to-zero. *(Ngoài ra, do có định hướng mở rộng sang CI/CD nên em đã chia sẵn từng service thành các branch riêng `feat/frontend`, `feat/user-service`, `feat/room-service`, `feat/booking-service`, `feat/notification-service`; nếu sắp xếp được thời gian và điều kiện token Learner Lab cho phép, em đề xuất tìm hiểu thêm phần CI/CD với GitHub Actions để tự động build/test khi push code trên các branch này).*
