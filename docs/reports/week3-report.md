
# Báo cáo tiến độ Tuần 3 — Hotel Booking System (Microservices on ECS)

- Sinh viên thực hiện Phan Ngọc Trung — MSSV 24110366, làm cá nhân
- Giảng viên hướng dẫn Thầy Huỳnh Xuân Phụng
- Thời gian thực hiện trong tuần 16 giờ
- Mức sử dụng AI trong tuần 3 https://github.com/phanngoctrung2006-art/hotel_booking/blob/e3e0afe62250f27b2ce55d099be82e25e8b61b9e/AI_Usage.md
- Môi trường triển khai AWS Academy Learner Lab, Region us-east-1, ECS cluster hotel-cluster, stack chính hotel-foundation
- Repository GitHub [phanngoctrung2006-art/hotel_booking](https://github.com/phanngoctrung2006-art/hotel_booking)

## 1. Bổ sung log nghiệp vụ, kiểm thử local và cập nhật ECS

### 1.1. Bổ sung log cho bốn backend service

Khi kiểm tra CloudWatch, em thấy log chủ yếu ghi quá trình Spring Boot khởi động, kết nối cơ sở dữ liệu và dừng ứng dụng. Em bổ sung log nghiệp vụ cho cả bốn backend để theo dõi một đơn đặt phòng từ lúc khách đăng nhập đến khi nhận thông báo.

| Service | Nội dung đã bổ sung | Commit |
| --- | --- | --- |
| User Service | Đăng ký, đăng nhập bằng mật khẩu hoặc Google, xác thực OTP, đặt lại mật khẩu và phân công nhân viên | [405736d](https://github.com/phanngoctrung2006-art/hotel_booking/commit/405736d) |
| Room Service | Tìm phòng, giữ phòng, xử lý thiếu phòng, xác nhận phân phòng và giải phóng phòng | [dba6713](https://github.com/phanngoctrung2006-art/hotel_booking/commit/dba6713) |
| Booking Service | Upload giấy tờ, tạo đơn, nhân viên duyệt, chuyển trạng thái, lưu và phát sự kiện Outbox | [ba38c56](https://github.com/phanngoctrung2006-art/hotel_booking/commit/ba38c56) |
| Notification Service | Phát sự kiện SNS, nhận và xác nhận xử lý message SQS, cập nhật DynamoDB, gửi email SMTP | [e793122](https://github.com/phanngoctrung2006-art/hotel_booking/commit/e793122) |

Em dùng userId, bookingId và eventId để đối chiếu các bước. Với các thao tác thay đổi dữ liệu có giao dịch, em ghi nhận kết quả sau khi giao dịch hoàn tất để tránh báo thành công khi dữ liệu bị rollback.

### 1.2. Kiểm thử tích hợp trên local

Em build backend bằng Maven và chạy hệ thống trong môi trường Docker Compose riêng với MySQL, LocalStack và máy chủ SMTP thử nghiệm. Các ca kiểm thử đã chạy thành công gồm:

- Đăng nhập khách hàng và nhân viên, đăng ký, xác thực OTP, kiểm tra phân quyền và chặn truy cập API nội bộ.
- Tìm phòng theo tồn thực tế, đặt nhiều loại phòng, upload và truy cập giấy tờ, nhân viên duyệt đơn và đổi ngày lưu trú.
- Gửi lại yêu cầu đặt phòng và kiểm tra hệ thống chỉ tạo một đơn. Khi thiếu một loại phòng, hệ thống từ chối toàn bộ đơn.
- Kiểm tra hai khách cùng đặt phòng còn trống. Một khách đặt thành công, khách còn lại nhận thông báo thiếu phòng.
- Gửi đồng thời hai yêu cầu hủy cùng một đơn, kiểm tra hoàn tồn và xử lý trường hợp mã khách sạn không tồn tại.
- Nhận thông báo trên web, gửi email xác nhận và hủy đơn, kiểm tra trạng thái đã đọc khi gửi lại yêu cầu.

Lần chạy đầu tiên hết thời gian chờ khi truy vấn thông báo. Em kiểm tra log và thấy Notification Service đã nhận sự kiện, gửi email và cập nhật DynamoDB. Lần chạy lại hoàn tất toàn bộ kiểm thử. Em cũng kiểm tra log của cả bốn service để xác nhận mật khẩu thử nghiệm và mã OTP không xuất hiện trong log nghiệp vụ.

### 1.3. Build image và cập nhật ECS Fargate

Em build lại bốn image backend với kiến trúc linux/amd64, push lên Amazon ECR bằng tag latest và đối chiếu digest từng image sau khi upload. Em tạo revision mới cho các backend và cập nhật ECS Service để chạy phiên bản có log nghiệp vụ.

| Ứng dụng | ECR repository | Tag image | Revision ECS khi kiểm kê |
| --- | --- | --- | --- |
| Frontend | hotel-frontend | stayviet-20261216t134055z-dd5b676b | 1 |
| User Service | hotel-user-service | latest | 3 |
| Room Service | hotel-room-service | latest | 3 |
| Booking Service | hotel-booking-service | latest | 3 |
| Notification Service | hotel-notification-service | latest | 5 |

Em đồng bộ tài khoản quản trị, nhân viên và thông tin phân công khách sạn từ local sang RDS. Để kiểm thử luồng duyệt đơn trên AWS, em sử dụng tài khoản nhân viên được phân công tại An Hải Beach House.

[Task Definition User Service revision 3](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-34-security-ecs-user-task-execution-role.png) · [Cấu hình Room Service revision 3](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-41-failover-room-ecs-networking-configuration.png)

## 2. Kiểm thử luồng đặt phòng có xác thực trên AWS

Ngày 23/12/2026, em thực hiện ca kiểm thử đơn #4 tại An Hải Beach House qua website StayViet trên AWS. Em đối chiếu giao diện khách hàng, giao diện nhân viên, log của bốn backend và bản ghi DynamoDB.

### 2.1. Đăng nhập, tìm phòng và tạo đơn

Em kiểm tra giao diện đăng nhập bằng mật khẩu và Google, đăng ký tài khoản mới, nhận OTP qua email và xác minh tài khoản. CloudWatch ghi nhận userId=74 được xác minh thành công. Log cũng ghi nhận đăng nhập của khách hàng, nhân viên và quản trị viên.

Em tìm phòng tại Đà Nẵng từ ngày 25 đến 27/12/2026 và chọn An Hải Beach House. Đơn gồm hai phòng với tổng giá trị 5.000.000 đồng.

| Loại phòng | Số lượng | Giá cho kỳ lưu trú |
| --- | --- | --- |
| Standard | 1 | 1.900.000 đồng |
| Deluxe | 1 | 3.100.000 đồng |

Em khai báo người lưu trú và upload giấy tờ cho từng phòng. Room Service giữ hai phòng. Booking Service tạo đơn #4 và chuyển sang AWAITING_APPROVAL. Giao diện khách hiển thị trạng thái Đang chờ nhân viên xác nhận cùng thời gian giữ phòng còn lại.

| Bước kiểm thử | Minh chứng |
| --- | --- |
| Đăng nhập và xác thực | [Giao diện đăng nhập](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-01-web-login-validation.png) · [Chọn tài khoản Google](https://github.com/phanngoctrung2006-art/hotel_booking/blob/ffcefef/docs/evidence/week3/week3-02-web-google-account-selection.png) · [Log xác thực User Service](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-18-cloudwatch-user-authentication-otp-logs.png) |
| Đăng ký và OTP | [Yêu cầu xác minh email](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-04-web-email-verification-otp-requested.png) · [Bản ghi gửi OTP trong DynamoDB](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-25-dynamodb-otp-delivery-sent.png) |
| Tìm phòng và chọn loại phòng | [Chi tiết khách sạn và hai loại phòng](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-07-web-hotel-detail-multiple-room-types.png) · [Log tìm và giữ phòng](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-19-cloudwatch-room-search-allocation-logs.png) |
| Upload và tạo đơn | [Giấy tờ của từng phòng](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-08-web-booking-guest-document-upload.png) · [Đơn #4 chờ duyệt](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-09-web-booking-4-awaiting-staff-approval.png) · [Danh sách đơn của khách](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-10-web-customer-booking-list.png) |

### 2.2. Nhân viên duyệt đơn

Trên giao diện nhân viên, em kiểm tra thông báo có đơn mới, mở chi tiết đơn #4 và thực hiện xác nhận. Hệ thống hiển thị hộp thoại yêu cầu nhân viên xác nhận đã kiểm tra giấy tờ của tất cả người lưu trú.

CloudWatch ghi nhận Booking Service chuyển đơn sang CONFIRMED, lưu sự kiện vào Outbox và phát BOOKING_CONFIRMED. Room Service ghi nhận hai phòng đã chuyển sang trạng thái BOOKED.

[Danh sách đơn chờ duyệt](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-11-web-staff-pending-booking-list.png) · [Chi tiết đơn phía nhân viên](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-12-web-staff-booking-detail.png) · [Hộp thoại xác nhận](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-13-web-staff-booking-confirmation-dialog.png) · [Log duyệt đơn và Outbox](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-20-cloudwatch-booking-approval-outbox-logs.png)

### 2.3. Đối chiếu Outbox, SNS/SQS, DynamoDB và SMTP

Em đối chiếu bookingId=4 và eventId=a8e09807-d4be-47ab-8443-bdf90748aa05 giữa Booking Service, Notification Service và DynamoDB.

| Thành phần | Kết quả kiểm tra | Minh chứng |
| --- | --- | --- |
| Booking Outbox | Lưu và phát sự kiện xác nhận đơn #4 | [CloudWatch Booking](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-20-cloudwatch-booking-approval-outbox-logs.png) |
| Amazon SNS | Notification Service phát sự kiện. Subscription đến SQS ở trạng thái Confirmed | [SNS subscription](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-22-sns-business-topic-sqs-subscription.png) |
| Amazon SQS | Worker nhận message và xác nhận xử lý. Biểu đồ ghi nhận hoạt động gửi, nhận và xóa message | [CloudWatch Notification](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-21-cloudwatch-notification-sns-sqs-dynamodb-smtp-logs.png) · [SQS Monitoring](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-23-sqs-message-monitoring.png) |
| DynamoDB | Bản ghi của user 74 có cùng eventId, nội dung xác nhận đơn #4 và sent=true | [Bản ghi thông báo](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-24-dynamodb-booking-4-notification-sent.png) |
| SMTP và website | Log ghi nhận gửi email thành công. Khách nhận thông báo trên web và email xác nhận đơn #4 | [Thông báo trên web](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-14-web-customer-booking-notification.png) · [Email xác nhận](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-17-email-booking-4-confirmation.png) |

Biểu đồ SQS thể hiện số lượng message theo thời gian. Để xác định sự kiện thuộc đơn #4, em dùng eventId trong log Booking, Notification và bản ghi DynamoDB.

## 3. Rà soát bảo mật và cấu hình giám sát

### 3.1. Bảo mật hạ tầng và phân quyền

| Thành phần | Kết quả kiểm tra | Minh chứng |
| --- | --- | --- |
| RDS MySQL | hotel-mysql đặt trong subnet riêng, Publicly accessible: No, sử dụng cổng 3306 | [Connectivity & security](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-26-security-rds-private-connectivity.png) |
| Security Group | hotel-rds-sg có ba rule inbound cho User, Room và Booking Service | [Inbound rules](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-27-security-rds-inbound-rules.png) |
| ALB | Một ALB nội bộ trên hai AZ | [Chi tiết ALB](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-28-security-internal-alb.png) |
| API Gateway | Website và API truy cập qua HTTPS, kết nối đến ALB nội bộ bằng VPC Link | [HTTPS stage](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-29-security-api-gateway-https-stage.png) · [VPC Link](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-30-security-api-gateway-vpc-link.png) |
| Amazon S3 | Bucket lưu giấy tờ bật Block all public access và mã hóa mặc định SSE-S3 | [Chặn truy cập công khai](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-31-security-s3-block-public-access.png) · [Mã hóa](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-32-security-s3-default-encryption.png) |
| Secrets Manager và ECS | User Service dùng LabRole làm task execution role và tham chiếu thông tin MySQL, JWT, khóa nội bộ qua Secrets Manager | [Danh sách secret](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-33-security-secrets-manager-list.png) · [Task execution role](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-34-security-ecs-user-task-execution-role.png) · [Tham chiếu secret](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-35-security-ecs-user-secret-references.png) |
| Quản trị | Kiểm tra giao diện tạo khách sạn và phân công nhân viên | [Quản trị khách sạn](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-15-web-admin-hotel-management.png) · [Quản lý nhân viên](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-16-web-admin-staff-management.png) |

Em đã kiểm thử từ chối truy cập trái quyền trên local. Khi kiểm kê ECS, em phát hiện Notification Service đang truyền mật khẩu SMTP trực tiếp qua biến môi trường. Em giữ ARN của revision đang chạy và không sao chép mật khẩu vào template.

### 3.2. CloudWatch Alarms và SNS cảnh báo qua email

Em tạo 10 CloudWatch Alarms cho năm ứng dụng. Mỗi ứng dụng có một cảnh báo tình trạng target và một cảnh báo tỷ lệ lỗi HTTP 5XX.

| Service | Alarm Health | Alarm Error Rate |
| --- | --- | --- |
| Frontend | hotel-frontend-health | hotel-frontend-error-rate |
| User | hotel-user-health | hotel-user-error-rate |
| Room | hotel-room-health | hotel-room-error-rate |
| Booking | hotel-booking-health | hotel-booking-error-rate |
| Notification | hotel-notification-health | hotel-notification-error-rate |

Tình trạng target. Em dùng HealthyHostCount theo từng target group, đặt ngưỡng dưới 1. Frontend, User, Room và Booking sử dụng hai kỳ liên tiếp, mỗi kỳ một phút. Notification sử dụng một kỳ một phút. CloudWatch xem dữ liệu health bị thiếu là vượt ngưỡng cảnh báo.

Tỷ lệ lỗi. Em dùng HTTPCode_Target_5XX_Count và RequestCount của cùng target group, thống kê Sum theo từng phút. Với các target group chưa hiển thị metric 5XX, em bổ sung metric qua tab Source.

IF(m2>0,100*m1/m2,0)

Trong đó m1 là số phản hồi HTTP 5XX từ ứng dụng và m2 là tổng số request. Alarm kích hoạt khi tỷ lệ lỗi lớn hơn 5% trong hai phút liên tiếp.

Kiểm thử cảnh báo. Em tạo SNS topic hotel-monitoring-alerts, đăng ký email và xác nhận subscription. Sau khi cả 10 alarm ở trạng thái OK, em đưa User Service về 0 task để kiểm tra cảnh báo.

Lúc 12:03:53 UTC ngày 23/12/2026, tương ứng 19:03:53 giờ Việt Nam, hotel-user-health chuyển từ OK sang ALARM do thiếu hai điểm dữ liệu. Em nhận được email từ AWS Notifications. Sau thử nghiệm, em tắt Alarm actions để tránh gửi cảnh báo khi chủ động dừng dịch vụ cuối buổi.

Phép thử xác nhận CloudWatch và SNS đã gửi cảnh báo health thành công. Em chưa kiểm chứng việc kích hoạt cảnh báo bằng tỷ lệ lỗi 5XX thực tế.

[Subscription đã xác nhận](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-36-monitoring-sns-email-subscription-confirmed.png) · [10 alarm ở trạng thái OK](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-37-monitoring-ten-cloudwatch-alarms-ok.png) · [User Service về 0 task](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-38-monitoring-user-service-scaled-to-zero.png) · [Alarm chuyển trạng thái](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-39-monitoring-user-health-in-alarm.png) · [Email cảnh báo](https://github.com/phanngoctrung2006-art/hotel_booking/blob/567e948/docs/evidence/week3/week3-40-monitoring-sns-alarm-email-received.png)

## 4. Kiểm thử Failover đa AZ và tự động hóa hạ tầng

### 4.1. Kiểm thử Failover đa AZ

Em đã kiểm thử failover trên Frontend, User, Room, Booking và Notification. Cả năm ứng dụng đều tiếp tục hoạt động sau khi em dừng một task trên từng service. Em chọn Room Service để minh họa quy trình kiểm thử và quá trình ECS khôi phục số lượng task.

Em kiểm tra cấu hình mạng của Room Service và ALB, sau đó đặt DesiredCount=2. ECS phân bố hai task tại us-east-1a và us-east-1b.

Em dừng một task tại us-east-1b, giữ nguyên DesiredCount=2 rồi tìm lại phòng tại Đà Nẵng. Website trả về hai khách sạn còn phòng. Sau đó, ECS khởi tạo task thay thế và cả hai task đều ở trạng thái Running và Healthy.

| Bước | Minh chứng Room Service |
| --- | --- |
| Kiểm tra cấu hình mạng | [Networking ECS](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-41-failover-room-ecs-networking-configuration.png) · [ALB trên hai AZ](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-42-failover-alb-two-availability-zones.png) |
| Dừng một task | [Hai task Running tại hai AZ](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-43-failover-room-two-running-tasks.png) · [Task tại us-east-1b đang dừng](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-44-failover-room-task-deactivating.png) |
| Kiểm tra ứng dụng và phục hồi | [Kết quả tìm phòng](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-45-failover-web-hotel-search-result.png) · [ECS khôi phục hai task Healthy](https://github.com/phanngoctrung2006-art/hotel_booking/blob/4c629b9/docs/evidence/week3/week3-46-failover-room-replacement-task-running.png) |

### 4.2. Hợp nhất cấu hình CloudFormation

Em kiểm kê tài nguyên thực tế trên Learner Lab trước khi cập nhật hotel-foundation.yaml.

| Stack | Số tài nguyên đang quản lý |
| --- | --- |
| hotel-foundation | 77 |
| stayviet-https-edge | 17 |
| Stack ECS Console của hotel-frontend | 1 |
| Tổng cộng | 95 |

Em đưa cấu hình HTTPS, VPC Link, Frontend, RDS, DynamoDB, Secrets Manager, SNS và 10 CloudWatch Alarms vào cùng file hotel-foundation.yaml. Em giữ các định danh đang sử dụng và tham chiếu đúng revision backend có image latest.

Các nhóm tài nguyên cần tiếp nhận quyền quản lý được đặt mặc định tắt để tránh tạo thêm tài nguyên khi Update thông thường. Em bổ sung DeletionPolicy: Retain và UpdateReplacePolicy: Retain cho các nhóm này.

Template đã qua cfn-lint. Khi đối chiếu cục bộ với tham số thực tế của stack chính, em xác nhận cấu hình mặc định vẫn kích hoạt đúng 77 logical ID đang được quản lý.

Kết quả tuần 3: Em đã hợp nhất cấu hình trong một file YAML. Trên AWS, ba stack vẫn quản lý tài nguyên riêng. Việc chuyển quyền quản lý và import tài nguyên tạo thủ công vào stack chính chưa được thực hiện.

[Commit cập nhật CloudFormation](https://github.com/phanngoctrung2006-art/hotel_booking/commit/c668c83) · [Template hợp nhất](https://github.com/phanngoctrung2006-art/hotel_booking/blob/567e948/hotel-foundation.yaml) · [Hướng dẫn chuyển quyền quản lý tài nguyên](https://github.com/phanngoctrung2006-art/hotel_booking/blob/567e948/docs/week3-cloudformation-migration.md)

### 4.3. Tự động hóa scale-to-zero và dừng RDS

Em đặt DesiredCount=0 cho năm ECS Service trong cấu hình hợp nhất và bổ sung script foundation-scale-to-zero.py để hỗ trợ quy tắc đưa dịch vụ về 0 sau mỗi buổi.

Khi chạy với --apply, script kiểm tra đúng tài khoản và cluster, đưa năm service về 0, xác nhận cả DesiredCount, RunningCount và PendingCount đều bằng 0 rồi mới yêu cầu dừng tạm RDS hotel-mysql. Script tiếp tục kiểm tra đến khi RDS đạt trạng thái stopped.

Em đã kiểm thử mô phỏng các trường hợp RDS đang dừng, đã dừng, ECS còn task và chạy ở chế độ chỉ kiểm tra. Script đã được kiểm tra cục bộ, chưa chạy trên AWS.

[Commit bổ sung dừng RDS](https://github.com/phanngoctrung2006-art/hotel_booking/commit/6f32674) · [Mã nguồn script](https://github.com/phanngoctrung2006-art/hotel_booking/blob/567e948/scripts/foundation-scale-to-zero.py)

## 5. Tổng hợp commit và minh chứng Tuần 3

Em lưu 46 ảnh minh chứng tại [docs/evidence/week3](https://github.com/phanngoctrung2006-art/hotel_booking/tree/567e948/docs/evidence/week3), đánh số theo trình tự thực hiện. Các mục 1–4 dẫn trực tiếp đến ảnh và commit tương ứng.

| Nhóm ảnh | Nội dung |
| --- | --- |
| 01–17 | Đăng nhập, đăng ký, OTP, đặt phòng, nhân viên duyệt, quản trị và email |
| 18–25 | CloudWatch Logs của bốn backend, SNS, SQS và DynamoDB |
| 26–35 | RDS, Security Group, ALB, API Gateway, VPC Link, S3, Secrets Manager và ECS |
| 36–40 | SNS subscription, 10 CloudWatch Alarms và email cảnh báo |
| 41–46 | Minh họa failover Room Service trên hai AZ, từ cấu hình mạng đến khi ECS khôi phục task |
| Commit minh chứng | Nội dung |
| [4c629b9](https://github.com/phanngoctrung2006-art/hotel_booking/commit/4c629b9) | 43 ảnh triển khai, tích hợp, bảo mật, giám sát và failover |
| [ffcefef](https://github.com/phanngoctrung2006-art/hotel_booking/commit/ffcefef) | Bổ sung ảnh 02 về lựa chọn tài khoản Google |
| [567e948](https://github.com/phanngoctrung2006-art/hotel_booking/commit/567e948) | Bổ sung ảnh 03 về đăng ký và ảnh 40 về email cảnh báo SNS |

## 6. Kế hoạch thực hiện Tuần 4

1. Kiểm thử tổng thể. Em sẽ kiểm tra lại luồng đăng ký, đăng nhập, tìm phòng, đặt nhiều phòng, nhân viên duyệt, đổi ngày, hủy đơn, check-in/check-out và thông báo. Em sẽ kiểm tra quyền truy cập đơn và giấy tờ giữa các tài khoản và khách sạn khác nhau trên AWS.

2. Kiểm thử tải luồng đặt phòng. Em sẽ tăng dần số người dùng đồng thời, đo số request xử lý mỗi giây, thời gian phản hồi p95, tỷ lệ lỗi, CPU và RAM của từng service. Từ kết quả đo, em sẽ xác định service gây nghẽn và đề xuất số task phù hợp với giới hạn Learner Lab.

3. Hoàn thiện CloudFormation, bảo mật và giám sát. Em sẽ kiểm tra Change Set, thực hiện chuyển quyền quản lý hoặc Resource Import nếu Learner Lab cho phép, đối chiếu lại ID tài nguyên và dữ liệu. Em sẽ chuyển mật khẩu SMTP sang Secrets Manager, bật lại Alarm actions và kiểm tra cảnh báo tỷ lệ lỗi HTTP 5XX.

4. Tối ưu chi phí và dọn dẹp tài nguyên. Em sẽ tiếp tục đưa năm ECS Service về 0 sau mỗi buổi, dừng tạm RDS khi không sử dụng và tổng hợp chi phí thực tế. Cuối kỳ, em sẽ rà soát tài nguyên còn phát sinh phí và thực hiện dọn dẹp theo yêu cầu môn học.

5. Hoàn thiện báo cáo và demo. Em sẽ cập nhật sơ đồ kiến trúc theo hệ thống thực tế, tổng hợp nhật ký công việc, commit, minh chứng, kết quả kiểm thử và chi phí. Em sẽ chuẩn bị video demo tối đa 10 phút và nội dung giải thích các quyết định kỹ thuật khi bảo vệ.
