# Minh chứng AWS Console · Tuần 2

Hồ sơ triển khai: [Báo cáo Tuần 2](../../reports/week2-report.md).

| Tệp cần có | Nội dung cần nhìn thấy | Tình trạng ban đầu |
| --- | --- | --- |
| [week2-stack.png](./week2-stack.png) | CloudFormation → `hotel-foundation` → **Stack info**: tên stack, trạng thái (ghi đúng trạng thái quan sát), region `us-east-1`, Account ID và thời gian cập nhật. | **Có ảnh đã xác minh**. `UPDATE_COMPLETE`, cập nhật 15:49:17 ICT ngày 17/12/2026. |
| [week2-outputs.png](./week2-outputs.png), [week2-outputs-02.png](./week2-outputs-02.png) | CloudFormation → **Outputs**: `LabRoleArn`, ID các subnet, tên bucket S3 và các URI ECR theo yêu cầu. Nếu một khung không đủ, dùng các ảnh bổ sung cùng lượt mang hậu tố `-02`, `-03` và giữ tiêu đề Outputs trong từng ảnh. | **Đủ hai phần của tab Outputs (45 mục)**. Có `LabRoleArn`, subnet public/app/DB, `AssetsBucket`, 5 URI ECR, DNS ALB nội bộ, 4 ECS backend và SNS/SQS/DLQ. |
| [week2-resources.png](./week2-resources.png), [week2-resources-owner.png](./week2-resources-owner.png) | Màn hình **Resources** của stack và tài nguyên có tag `Owner=PhanNgocTrung-24110366`. Khi một màn hình không hiện đồng thời cả danh sách và tag tài nguyên, lưu thêm ảnh Tags cùng mốc, ví dụ `week2-resources-owner-02.png`. | **Có ảnh Resources** được lọc theo `Week2` (31 kết quả; ảnh hiển thị các hàng đầu, gồm Booking và SQS). **Đã xác minh tag trên một tài nguyên**: ECS Booking có `Owner=PhanNgocTrung-24110366`, `Week=2` và `ManagedBy=CloudFormation`. Learner Lab từ chối quyền tìm trong Resource Explorer (`resource-explorer-2:Search`), nên ảnh này **không phải** danh sách đầy đủ các tài nguyên có tag. |

Chỉ dùng ảnh chụp thật của cùng tài khoản, vùng và stack. Chụp đúng phần Console cần làm bằng chứng; kiểm tra ảnh trước khi nộp để không lộ mật khẩu, token, AWS Access Key, giá trị secret hoặc dữ liệu khách. **Account ID** là thông tin nhận diện được đề bài yêu cầu cho hồ sơ nộp riêng; không đăng ảnh chứa ID đó lên repo công khai.

Nếu đã lấy được log smoke nội bộ, lưu thêm kết quả HTTP đã lọc thông tin nhạy cảm và bằng chứng bốn backend về `DesiredCount=0`. Không dùng ảnh hoặc log Tuần 1 thay cho bằng chứng Tuần 2.

Các ảnh được lưu trong `docs/evidence/week2/` để tách khỏi minh chứng Tuần 1. Bản JPEG gốc không thay đổi; chỉ che email ở đầu ảnh trong những bản PNG này.

## Lượt kiểm tra HTTPS, 17/12/2026

| Quan sát đã ghi nhận | Kết quả | Giới hạn |
| --- | --- | --- |
| Change Set stack quản lý frontend | Thêm target group thứ hai cho `frontend:3000`; giữ target group của ALB công khai và task definition. Luồng HTTPS đi qua API Gateway mới và ALB nội bộ. | ALB HTTP cũ là mốc demo trước, không dùng để gửi mật khẩu hay token. |
| HTTP qua địa chỉ HTTPS do AWS cấp | Trang chủ, CSS tĩnh và API Room trả **200**. | Đây là các yêu cầu đọc ẩn danh, chưa xác minh giao dịch. |
| Bốn backend qua cùng địa chỉ HTTPS | **17:37:00 ICT**, kiểm tra trực tiếp từ Windows: Room **200**; User `GET /api/auth/staff`, Booking `GET /api/bookings`, Notification `GET /api/notifications` đều **401** với JSON `SIGN_IN_REQUIRED`; API không xác định trả **404** theo rule chặn. | Đã xác minh định tuyến tới cả bốn backend. 401 là phản hồi đúng khi chưa đăng nhập, không phải đăng nhập thành công. |
| Trình duyệt Edge InPrivate | Mở trực tiếp liên kết khách sạn **Hội An**, **19–21/12/2026**; hiển thị **Tiêu chuẩn còn 2 phòng, Gia đình còn 1 phòng**. | Quan sát thực tế trên trình duyệt; mục này không đính kèm ảnh chụp mới. |
| Stack `hotel-foundation` | **17:35:27 ICT**: đã gửi cập nhật chỉ tăng `DesiredCount` của User, Booking và Notification từ **0 → 1**. Notification hoàn tất **17:37:06 ICT**, User và Booking **17:39:56 ICT**. | Stack xác nhận **`UPDATE_COMPLETE` lúc 17:40:01 ICT**. Stack quản lý frontend cũng xác nhận `UPDATE_COMPLETE`. |

Không dùng lượt kiểm tra này làm bằng chứng đăng nhập, đặt/hủy phòng, thông báo web hay SMTP.

## Ảnh bổ sung ngày 18/12/2026

Các ảnh dưới đây chụp trực tiếp AWS Console, CloudShell (kết quả truy vấn AWS API) và website HTTPS đang chạy. Ảnh mới có độ phân giải gốc 1920 × 1080; Account ID và thời gian phục vụ đối chiếu bài nộp riêng.

| Ảnh | Nội dung đã xác minh |
| --- | --- |
| [week2-owner-tag-all-resources.png](./week2-owner-tag-all-resources.png) | AWS Resource Tagging API trả về 72 mục mang `Owner=PhanNgocTrung-24110366`; cả 72 mục có `Project=HotelBooking`. Danh sách tính cả các revision và các mục còn được API trả về, không phải số tài nguyên CloudFormation đang chạy. Đây là minh chứng bổ sung cho ảnh Tags của ECS Booking ở trên. |
| [week2-ecs-five-services-running.png](./week2-ecs-five-services-running.png) | `hotel-cluster` có 5 Fargate service, mỗi service có 1/1 task chạy, triển khai Completed. |
| [week2-alb-internal-listeners.png](./week2-alb-internal-listeners.png) | ALB nội bộ có 5 listener: 8080 và 8081–8084. |
| [week2-alb-api-routing.png](./week2-alb-api-routing.png) | Listener 8080 có 7 rule theo path, gồm các route User, Room, Booking, Notification và rule chặn endpoint nội bộ. |
| [week2-ecr-rds-dynamodb.png](./week2-ecr-rds-dynamodb.png) | 5 repository có image cùng tag, RDS MySQL `available` và private, DynamoDB `hotel-notifications` `ACTIVE` (ItemCount xấp xỉ 0 tại lần đọc). |
| [week2-sns-sqs-api-gateway.png](./week2-sns-sqs-api-gateway.png) | SNS topic, subscription SQS, queue chính và DLQ; API Gateway endpoint HTTPS `cl72c30e22.execute-api.us-east-1.amazonaws.com`, route `$default` và integration HTTP_PROXY qua VPC Link. |
| [week2-backend-health-cloudwatch-https.png](./week2-backend-health-cloudwatch-https.png) | Bốn backend `healthy`; 4 log Spring Boot `Started Application`; trang chủ và Room trả HTTP 200, các API được bảo vệ trả HTTP 401 khi gọi ẩn danh. |
| [week2-website-home.png](./week2-website-home.png) | Trang StayViet trên địa chỉ HTTPS của AWS, có phiên khách đã đăng nhập. |
| [week2-website-search.png](./week2-website-search.png) | Tìm phòng Phú Quốc ngày 20–22/12/2026, kết quả 1 khách sạn còn phòng. |
| [week2-website-room-availability.png](./week2-website-room-availability.png) | Tồn phòng theo loại: Tiêu chuẩn còn 2 phòng và Gia đình còn 1 phòng, có giá của kỳ lưu trú. |
| [week2-website-existing-booking.png](./week2-website-existing-booking.png) | Đơn #1 đã tồn tại, trạng thái đang chờ nhân viên xác nhận; quan sát bằng phiên khách có sẵn. |
| [week2-ecs-scale-to-zero.png](./week2-ecs-scale-to-zero.png) | 12:46:47 ICT: cả 5 service có `Desired=0`, `Running=0`, `Pending=0` sau khi người dùng yêu cầu dừng. |

### Phạm vi còn thiếu bằng chứng ảnh

- Docker local: đã xác minh được 7 container StayViet (5 ứng dụng, MySQL và LocalStack) còn tồn tại, cùng 5 image ứng dụng đã build và gắn tag ECR. Các container đang dừng tại lượt kiểm tra nên chưa có ảnh local chạy đầy đủ.
- Đã đọc đơn có sẵn và danh sách thông báo của khách. Danh sách chưa có thông báo tại thời điểm chụp; chưa có ảnh nhân viên xác nhận/hủy đơn hoặc email SMTP đến hộp thư. Không dùng kết quả health, HTTP 401 hoặc tài nguyên SNS/SQS để khẳng định đã kiểm thử các nghiệp vụ đó.
- Ảnh sau scale-to-zero chứng minh ECS đã dừng đúng yêu cầu; RDS và ALB không thuộc thao tác thay đổi số task này.

**Ghi chú ảnh minh chứng:** 10 ảnh được chỉnh cục bộ để bỏ con trỏ và quầng sáng xanh của công cụ chụp màn hình. Các vùng chữ hoặc ảnh nền bị con trỏ che được phục hồi từ ảnh chụp tương ứng hoặc ảnh nguồn của ứng dụng. Kích thước ảnh trước khi chỉnh được giữ nguyên. Bản trước chỉnh sửa được lưu cục bộ trong `scratch/week2-evidence-originals/`.
