# Sử dụng AI trong Tuần 3 — Hotel Booking System

**Phan Ngọc Trung · MSSV 24110366**

## 1. Vai trò hướng dẫn

Em dùng ChatGPT và Codex như trợ lý kỹ thuật, chủ yếu để học cách đọc log, tìm nguyên nhân lỗi và kiểm tra cấu hình AWS. Em xác định yêu cầu, chọn phương án và trực tiếp kiểm thử trên Learner Lab.

- **Log nghiệp vụ.** Khi CloudWatch chỉ hiện log khởi động và dừng Spring Boot, em nhờ ChatGPT hướng dẫn chọn log stream của task đang chạy và xác định các bước cần ghi log. Em dùng mã đơn và mã sự kiện để đối chiếu kết quả giữa các service.
- **Thông báo đặt phòng.** Khi khách nhận được OTP nhưng chưa thấy thông báo đặt phòng, em nhờ AI hướng dẫn kiểm tra từng bước sau khi nhân viên duyệt. Với đơn #4, em đối chiếu cùng mã sự kiện trong [log Booking](docs/evidence/week3/week3-20-cloudwatch-booking-approval-outbox-logs.png), [log Notification](docs/evidence/week3/week3-21-cloudwatch-notification-sns-sqs-dynamodb-smtp-logs.png) và [DynamoDB](docs/evidence/week3/week3-24-dynamodb-booking-4-notification-sent.png). Em kiểm tra cả thông báo trên web và email.
- **Cảnh báo CloudWatch.** Khi thiếu metric 5XX, em tham khảo cách thêm metric qua tab Source và tính tỷ lệ lỗi theo từng target group. Em tự tạo 10 alarm, dừng User Service để thử cảnh báo và đối chiếu [trạng thái ALARM](docs/evidence/week3/week3-39-monitoring-user-health-in-alarm.png) với [email SNS](docs/evidence/week3/week3-40-monitoring-sns-alarm-email-received.png).

## 2. Từ hướng dẫn đến kiểm chứng

### 2.1. Theo dõi một đơn qua bốn service

Em yêu cầu tách log theo nhiệm vụ của từng service để có thể tìm lại một giao dịch trên CloudWatch. ChatGPT gợi ý dùng mã định danh để nối các bước. Em chọn đơn #4 tại An Hải Beach House để kiểm tra cách này.

| Thông tin em tìm trong log | Cách em đối chiếu |
|---|---|
| userId=74 | Em kiểm tra kết quả xác minh tài khoản và đăng nhập trong [log User](docs/evidence/week3/week3-18-cloudwatch-user-authentication-otp-logs.png). |
| bookingId=4 | Em đối chiếu hai phòng đã chọn trên [giao diện đặt phòng](docs/evidence/week3/week3-08-web-booking-guest-document-upload.png) với số phòng được giữ trong [log Room](docs/evidence/week3/week3-19-cloudwatch-room-search-allocation-logs.png). |
| eventId | Em tìm mã sự kiện BOOKING_CONFIRMED sau khi nhân viên duyệt, rồi dùng mã đó để kiểm tra việc nhận message SQS, gửi SMTP và cập nhật trạng thái sent trong DynamoDB. |

Em nhận ra biểu đồ SQS chỉ cho biết số lượng message theo thời gian. Để xác định thông báo thuộc đơn nào, em cần đối chiếu mã sự kiện trong log. [Biểu đồ SQS](docs/evidence/week3/week3-23-sqs-message-monitoring.png)

### 2.2. Phân tích lỗi khi kiểm thử local

Trong lần chạy thử đầu tiên, yêu cầu đọc thông báo hết thời gian chờ. Em nhờ Codex kiểm tra log của Notification Service. Log cho thấy worker đã nhận message, gửi email và cập nhật DynamoDB. Lần chạy lại thành công. Em ghi nhận kết quả này và để nguyên nhân cụ thể của lần hết thời gian chờ ở trạng thái chưa xác định.

Em yêu cầu kiểm tra thêm các trường hợp gửi lại yêu cầu đặt phòng, hai khách tranh cùng phòng và hủy đơn đồng thời. Codex chạy kiểm thử trên môi trường Docker Compose riêng với MySQL, LocalStack và SMTP thử nghiệm. Kết quả cho thấy hệ thống xử lý đúng các trường hợp trên. Codex cũng kiểm tra log để phát hiện mật khẩu thử nghiệm hoặc mã OTP bị ghi ra ngoài.

### 2.3. Giải thích cảnh báo khi dừng dịch vụ

Khi ECS hiển thị 0/0 task, em thấy cả hai số Healthy và Unhealthy đều bằng 0. ChatGPT giải thích rằng ECS đã gỡ task khỏi target group, nên CloudWatch có thể thiếu dữ liệu. Em kiểm tra lại cấu hình của hotel-user-health và email nhận được. Cảnh báo chuyển sang ALARM lúc 19:03:53 giờ Việt Nam ngày 23/12/2026 vì CloudWatch tính hai kỳ thiếu dữ liệu là vượt ngưỡng.

Em cũng nhờ ChatGPT giải thích cách tính tỷ lệ lỗi HTTP 5XX. Em chọn số phản hồi 5XX và tổng request của cùng target group, rồi đặt ngưỡng trên 5% trong hai phút liên tiếp. Phép thử dừng User Service xác nhận việc gửi cảnh báo health qua SNS. Em chưa thử kích hoạt cảnh báo bằng lỗi HTTP 5XX thực tế.

### 2.4. Kiểm thử failover

Em tham khảo hướng dẫn kiểm tra subnet, Availability Zone và cách giữ DesiredCount bằng 2 khi dừng một task. Em trực tiếp thao tác trên ECS và kiểm tra website. Với Room Service, em dừng task tại us-east-1b, tìm lại phòng tại Đà Nẵng và kiểm tra task thay thế. [Task đang dừng](docs/evidence/week3/week3-44-failover-room-task-deactivating.png) · [Kết quả tìm phòng](docs/evidence/week3/week3-45-failover-web-hotel-search-result.png) · [Task thay thế](docs/evidence/week3/week3-46-failover-room-replacement-task-running.png)

## 3. Công việc thực hiện và phạm vi hỗ trợ

Em trực tiếp cập nhật ECS, kiểm thử website, kiểm tra cấu hình bảo mật, thử dừng task trên nhiều AZ và chụp ảnh minh chứng. Em chọn nội dung báo cáo và đối chiếu kết quả với ảnh và log.

Em xác định nội dung cần ghi log và yêu cầu giữ nguyên tài nguyên AWS. Theo hướng dẫn của em, Codex hỗ trợ viết mã log, kiểm thử local, rà soát CloudFormation và viết script dừng ECS/RDS. Em chọn tag latest và yêu cầu cập nhật bốn backend. Codex chạy lệnh build trên máy local và chuẩn bị script push. Em cung cấp thông tin xác thực tạm thời trong PowerShell để script đẩy image lên ECR và đối chiếu digest. Em trực tiếp chọn revision và cập nhật ECS. Em dùng Codex để hỗ trợ định dạng báo cáo và commit.

Với CloudFormation, em yêu cầu đối chiếu tài nguyên hiện có trước khi sửa template. Codex kiểm kê ba stack, bổ sung cấu hình có điều kiện và kiểm tra bằng cfn-lint. Em yêu cầu script chỉ dừng RDS sau khi cả năm ECS Service về 0. Codex kiểm thử logic này bằng mô phỏng. Việc import tài nguyên và thực thi script trên AWS chưa được xác nhận.

**Các thay đổi có sự hỗ trợ của Codex**

- Log nghiệp vụ giữa các service [User](https://github.com/phanngoctrung2006-art/hotel_booking/commit/405736d) · [Room](https://github.com/phanngoctrung2006-art/hotel_booking/commit/dba6713) · [Booking](https://github.com/phanngoctrung2006-art/hotel_booking/commit/ba38c56) · [Notification](https://github.com/phanngoctrung2006-art/hotel_booking/commit/e793122)
- Hạ tầng [CloudFormation](https://github.com/phanngoctrung2006-art/hotel_booking/commit/c668c83) · [Script dừng ECS và RDS](https://github.com/phanngoctrung2006-art/hotel_booking/commit/6f32674)

[Báo cáo tuần 3](docs/reports/week3-report.md) · [Minh chứng](docs/evidence/week3/)
