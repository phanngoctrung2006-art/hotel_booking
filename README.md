# StayViet · Hotel Booking System

Ứng dụng local gồm Next.js và bốn Spring Boot service. MySQL chạy sẵn trên máy. Docker Compose cung cấp DynamoDB, SNS và SQS giả lập trên localhost.

## Cấu trúc backend

- `controller` nhận HTTP và ánh xạ request/response thông qua `dto`.
- `service` xử lý nghiệp vụ, quyền trên từng bản ghi và ranh giới giao dịch. `entity` mô hình hóa dữ liệu đã đọc từ MySQL hoặc DynamoDB.
- `repository` và `storage` chứa truy vấn và lưu trữ ảnh. `client`, `outbox` và `consumer` phụ trách giao tiếp giữa service và xử lý bất đồng bộ.
- Spring Security trong module `common` xác thực JWT, phân quyền theo route và bảo vệ API nội bộ. Google Login có bộ xác minh riêng trong User Service.

## Trạng thái trong API đặt phòng

Các phản hồi đơn đặt phòng và lịch sử trả nhãn tiếng Việt ngay trong `status`, ví dụ `{"status":"Đã xác nhận"}` hoặc `{"status":"Đã hủy"}`. Không có trường `statusLabel` riêng. Bộ lọc `GET /api/bookings` chấp nhận cả mã cũ (`status=CONFIRMED`) và nhãn tiếng Việt (`status=Đã xác nhận`, mã hóa URL khi gửi). Mã enum trong cơ sở dữ liệu, trạng thái phân phòng và API nội bộ không đổi.

## Chạy thử trọn hệ thống trên Windows

Bật Docker Desktop, rồi chạy ở gốc repo:

```powershell
pwsh -File scripts/run-local.ps1 -Build -Demo
```

- Web dùng `FRONTEND_PORT` trong `.env`, mặc định là `http://127.0.0.1:3000`.
- Đăng nhập bằng `guest@stayviet.test` hoặc `admin@stayviet.test`. Mật khẩu được sinh lần đầu và lưu lần lượt ở `HOTEL_DEMO_CUSTOMER_PASSWORD` và `HOTEL_DEMO_ADMIN_PASSWORD` trong chính file `.env`.
- Demo đọc SMTP trong `.env` để gửi email thật. Với Gmail, đặt `SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`, `SMTP_TLS=true`, `SMTP_AUTH=true`, đặt `SMTP_USER` và `SMTP_FROM` bằng địa chỉ Gmail của bạn, rồi lưu mật khẩu ứng dụng ở `SMTP_PASSWORD`.
- Dữ liệu demo có 12 điểm đến: Đà Nẵng, Đà Lạt, Hà Nội, Hội An, Nha Trang, Phú Quốc, Sa Pa, Huế, Hạ Long, Ninh Bình, Cần Thơ và Quy Nhơn. Chỗ nghỉ và địa chỉ là giả lập; ảnh chỉ để minh họa.
- Demo dùng MySQL riêng trên cổng `33306` và nạp danh mục khách sạn giả lập. Kết nối MySQL đang có trên cổng `3306` không bị dùng cho demo.
- Dừng ứng dụng bằng Ctrl+C. Dừng cả hạ tầng demo bằng `docker compose -f compose.local.yaml --profile demo stop`. Lần sau có thể bỏ `-Build` nếu code và cổng backend giữ nguyên.

Khi bản demo đang chạy, dùng `python scripts/smoke-local.py --demo` để kiểm tra lọc phòng, đặt nhiều loại, đổi ngày, hủy, lịch sử, thông báo và OTP. Kịch bản tạo tài khoản, đơn và ảnh giấy tờ giả lập trong môi trường demo.

## Chạy bằng MySQL và SMTP của bạn

1. Mở MySQL Workbench, chạy `scripts/local-databases.sql` trên MySQL local. Cấp quyền cho tài khoản ứng dụng giới hạn trong ba database mới để Flyway tạo bảng và ứng dụng đọc/ghi. Không dùng mật khẩu tài khoản MySQL cá nhân trong Git.
2. Điền cấu hình trong file `.env` ở gốc repo. File này được Git bỏ qua. Điền tài khoản MySQL, chọn hai chuỗi ngẫu nhiên riêng biệt dài ít nhất 32 byte cho JWT và API nội bộ. Để tạo tài khoản chạy thử, điền các biến `HOTEL_LOCAL_*`.
3. Bật Docker Desktop và chạy `docker compose -f compose.local.yaml up -d`. Notification Service sẽ tạo topic, hàng đợi, DLQ và bảng DynamoDB trong môi trường giả lập.
4. Tại gốc repo, chạy `pwsh -File scripts/run-local.ps1 -Build`. Mở frontend tại `http://127.0.0.1:<FRONTEND_PORT>` (mặc định là `3000`). Xem log ở `scratch/runtime/`.
5. Khi service đã chạy, dùng Workbench chạy `scripts/local-room-demo.sql` để thêm khách sạn và phòng **giả lập**. Tải lại trang để thấy dữ liệu. Bấm Ctrl+C trong cửa sổ chạy để dừng các service.

## Tài khoản và email

Cấu hình cổng dùng các tên riêng `FRONTEND_PORT`, `USER_SERVICE_PORT`, `ROOM_SERVICE_PORT`, `BOOKING_SERVICE_PORT` và `NOTIFICATION_SERVICE_PORT`. Nếu sửa cổng backend, chạy lại script với `-Build` để Next.js tạo lại các route chuyển tiếp.

- Điền cùng OAuth Client ID vào `GOOGLE_CLIENT_ID` và `NEXT_PUBLIC_GOOGLE_CLIENT_ID`. Cho phép JavaScript origin đúng địa chỉ mở website trong Google Cloud Console. Build lại frontend sau khi đổi ID.
- Điền cấu hình SMTP của nhà cung cấp, gồm `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD` và `SMTP_FROM`. Dùng hộp thư thử nghiệm thuộc quyền bạn. Mặc định kết nối phải hỗ trợ STARTTLS.
- Dùng ảnh PNG/JPEG **giả lập** khi thử quy trình tải và xem giấy tờ.
- Ảnh minh họa khách sạn từ Unsplash. [Ảnh bờ biển](https://images.unsplash.com/photo-1566073771259-6a8506099945) · [Ảnh sân vườn](https://images.unsplash.com/photo-1455587734955-081b22074882) · [Ảnh phòng](https://images.unsplash.com/photo-1611892440504-42a792e24d32)
