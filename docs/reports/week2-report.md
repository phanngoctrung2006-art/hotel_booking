# Báo cáo Tuần 2: triển khai StayViet trên AWS

**Sinh viên:** Phan Ngọc Trung · **MSSV:** 24110366  
**Môi trường:** AWS Academy Learner Lab, `us-east-1` · **Stack:** `hotel-foundation`  
**Mốc đối chiếu:** 17/12/2026 (giờ Việt Nam, UTC+7)

## 1. Kết quả triển khai

| Hạng mục | Kết quả có bằng chứng | Phạm vi xác minh |
| --- | --- | --- |
| Chạy local | Docker Compose đã chạy frontend và 4 backend cùng MySQL và LocalStack. | Mốc chạy đã ghi nhận. Xem [hướng dẫn Docker local](../docker-local.md) và [cấu hình dùng dữ liệu MySQL cũ](../docker-legacy-group.md). |
| Image ECR | Đã xác nhận đủ 5 image: frontend, User, Room, Booking và Notification, thẻ chung `stayviet-20261216t134055z-dd5b676b`. | Có image trên ECR không có nghĩa tất cả luồng ứng dụng đã được kiểm thử. Xem [quy trình xuất bản lên ECR](../ecr-publish.md). |
| Frontend AWS | Frontend đã chạy trên ECS Fargate; target kiểm tra trước đó đạt **Healthy** trên ALB công khai `hotel-alb`. | ALB công khai chỉ có HTTP cổng 80 ở mốc đối chiếu. Chỉ dùng để xem trang hoặc thử thao tác không cần thông tin đăng nhập. |
| CloudFormation (mốc trước) | Console xác nhận `UPDATE_COMPLETE`; cập nhật lần cuối lúc **15:49:17 ngày 17/12/2026** (ICT). Giao tiếp giữa các backend qua ALB nội bộ. | Learner Lab từng từ chối quyền tạo HTTP namespace của Cloud Map; kiến trúc hiện tại không phụ thuộc Cloud Map. Tab Outputs có 45 mục, gồm `LabRoleArn`, các subnet public/app/DB, S3, ECR, DNS ALB nội bộ, 4 ECS backend và SNS/SQS/DLQ. Xem [template](../../hotel-foundation.yaml). |
| Backend AWS | User, Room, Booking và Notification đã cùng đạt **Healthy** qua ALB nội bộ trong lượt kiểm tra khởi động trước. | Flyway đã chạy thành công trên `user_db`, `room_db`, `booking_db` của RDS private `hotel-mysql`. Đây chưa phải bằng chứng cho giao dịch đặt phòng đầu cuối. |
| Thông báo AWS | Đã cấu hình SNS topic, SQS queue chính, DLQ và bảng DynamoDB `hotel-notifications`. Revision Notification dùng endpoint SQS đúng vùng; lỗi polling cũ không xuất hiện trong log lượt xác minh revision. | Chưa có bằng chứng một sự kiện đặt phòng đi hết từ SNS/SQS đến DynamoDB, giao diện và hộp thư thử nghiệm. |

**Kiến trúc đã kiểm tra:** ALB công khai phục vụ frontend; ALB nội bộ điều phối User (8081), Room (8082), Booking (8083) và Notification (8084) trong VPC. User, Room và Booking lưu dữ liệu trên các schema riêng của RDS MySQL. Notification xử lý hàng đợi và dùng DynamoDB. Thông tin nhạy cảm được tham chiếu qua Secrets Manager; báo cáo không chứa giá trị secret.

**Cập nhật 16:28 ICT, 17/12/2026:** Hai GET công khai `/api/rooms/destinations` và `/api/rooms/amenities` qua `hotel-alb` đều trả **HTTP 200, giá trị `[]`**. Đã xác minh listener/định tuyến đến Room; chưa xác minh danh mục có dữ liệu hay giao dịch. Thay đổi cho đợt mở GET gồm 3 tài nguyên thêm mới và cập nhật ECS Room tại chỗ; chưa ghi nhận trạng thái hoàn tất của lượt stack này.

**Dữ liệu danh mục Room đã nạp:** CloudWatch của ECS task một lần `89cb248d6e5f41ed88fedda4f6023c24` xác nhận [fixture SQL](../../scripts/aws-room-demo-seed.sql) đã commit vào `room_db`: **13 khách sạn demo, 12 thành phố, 26 loại phòng, 41 phòng, 37 liên kết tiện ích và 5 nhãn tiện ích**. Không tạo hoặc sửa tài khoản hay đơn đặt phòng. Không chạy lại seed trên danh mục đã có dữ liệu.

**Định tuyến công khai chưa ổn định:** Sau mốc HTTP 200 với danh sách rỗng, lượt kiểm tra lại trả `503`. Lúc **16:47:32 ICT, 17/12/2026**, CloudFormation báo `UPDATE_ROLLBACK_IN_PROGRESS` do ECS Room không đỗ health check nội bộ và circuit breaker đã kích hoạt rollback. Seed thành công **không** chứng minh Room đang phục vụ API công khai. Lượt cập nhật thứ nhất đã kết thúc ở `UPDATE_ROLLBACK_COMPLETE` lúc **16:48:18 ICT**; dữ liệu demo trên RDS vẫn được giữ. Kết quả GET sau seed của lượt sửa tiếp theo được ghi bên dưới; xem [quy trình thử sau seed](../aws-private-smoke.md).

**Lượt sửa hẹp tiếp theo:** Đã chỉnh kiểm tra sức khỏe của target group Room **nội bộ**: `/actuator/health`, matcher `200`, ngưỡng khỏe 2 lần, ngưỡng lỗi 3 lần, mỗi 20 giây và timeout 5 giây. Chỉ sửa target group này trên AWS. Thay đổi tương ứng trong template local là bản cục bộ, chưa được upload. Đã thực thi lại Change Set hẹp mở GET công khai (3 tài nguyên mới và cập nhật ECS Room tại chỗ). Lần đọc đầu tiên còn đang cập nhật; trạng thái kết thúc và số task được ghi bên dưới.

**Tìm phòng công khai sau seed: đạt trong lượt kiểm tra.** Trang chủ trả HTTP 200; API trả đúng **12 điểm đến và 5 nhãn tiện ích**. Ba truy vấn phòng theo ngày tương lai đều HTTP 200 với tổng kết quả lần lượt **1, 1 và 2**. Trên Edge, đã bấm **Tìm phòng** cho Đà Nẵng, **19–21/12/2026**; giao diện thực tế hiển thị **An Hải Beach House** và **Sơn Trà Riverside**. Đây là kiểm thử đọc ẩn danh từ giao diện đến Room, không phải kiểm thử đăng nhập, đặt phòng hay thông báo.

**Mốc sau kiểm thử công khai:** CloudFormation đã xác nhận `UPDATE_COMPLETE` lúc **16:57:02 ICT**, ECS Room cập nhật xong lúc **16:56:57 ICT**. Lúc **17:01 ICT**, ECS có frontend và Room **1/1**; User, Booking, Notification **0/0**. Đây là trạng thái demo tìm phòng ẩn danh, chưa phải các luồng đăng nhập/đặt phòng/thông báo.

### Cập nhật HTTPS cùng origin, 17/12/2026

- API Gateway HTTP API dùng **địa chỉ HTTPS do AWS cấp**, VPC Link và listener riêng trên ALB nội bộ để định tuyến frontend cùng bốn nhóm API. Cấu hình này dùng lại bốn target group backend hiện có, không thay listener của ALB công khai `hotel-alb`. ALB HTTP là mốc demo tìm phòng cũ; không dùng làm địa chỉ truy cập ứng dụng hoặc gửi thông tin đăng nhập.
- Change Set của stack quản lý frontend chỉ thêm **target group thứ hai** cho `frontend:3000`, giữ nguyên target group công khai và task definition. Qua địa chỉ HTTPS mới, trang chủ, tài nguyên CSS tĩnh và API Room đã trả **200**.
- Trên Edge InPrivate, mở trực tiếp liên kết khách sạn qua HTTPS: **Hội An, 19–21/12/2026**; giao diện hiển thị **Tiêu chuẩn còn 2 phòng, Gia đình còn 1 phòng**. Đây là bằng chứng điều hướng trực tiếp và dữ liệu phòng từ trình duyệt, không phải tạo đơn.
- Lúc **17:35:27 ICT**, đã gửi cập nhật `hotel-foundation` chỉ tăng `DesiredCount` của **User, Booking và Notification từ 0 lên 1**. Notification hoàn tất lúc **17:37:06 ICT**, User và Booking lúc **17:39:56 ICT**; stack `hotel-foundation` xác nhận **`UPDATE_COMPLETE` lúc 17:40:01 ICT**. Stack quản lý frontend cũng xác nhận `UPDATE_COMPLETE`.
- Lúc **17:37:00 ICT**, từ Windows kiểm tra cùng địa chỉ HTTPS: Room trả **200**; User `GET /api/auth/staff`, Booking `GET /api/bookings` và Notification `GET /api/notifications` đều trả **401**, JSON có mã `SIGN_IN_REQUIRED` của StayViet. API không xác định trả **404** từ rule chặn. Đã xác minh frontend và đường đi đến đủ bốn backend; phản hồi 401 chỉ chứng minh lớp xác thực nhận và chặn yêu cầu ẩn danh, không chứng minh đăng nhập thành công.

## 2. Kiểm thử và giới hạn

| Ca cần đối chiếu | Kết quả hoặc điều kiện đạt | Trạng thái |
| --- | --- | --- |
| Khởi động 4 backend và health check nội bộ | Cả 4 target đạt `Healthy`; Flyway thành công trên 3 schema. | **Đạt trong lượt kiểm tra khởi động trước**. |
| Smoke API nội bộ | Bốn `/actuator/health` và danh sách điểm đến trả 200; đăng nhập tài khoản giả và truy cập Booking/Notification không có token trả 401. | **Đạt**. Đã đối chiếu 9 dòng trong ECS Console Logs của task `4035fe8414a44ca6a172bdf30997df01`: 4 health check và điểm đến đều `200`; 3 ca không xác thực đều `401`; marker `AWS_PRIVATE_SMOKE_OK`. |
| GET danh mục công khai và tìm phòng qua giao diện sau seed | Trang chủ 200; 12 điểm đến, 5 nhãn tiện ích; ba truy vấn tương lai 200, tổng 1/1/2. Edge hiển thị đúng hai khách sạn cho Đà Nẵng 19–21/12/2026. | **Đạt trong lượt kiểm tra ẩn danh**. Trạng thái CloudFormation đã được xác nhận riêng. |
| Trang web và bốn backend cùng địa chỉ HTTPS AWS | Trang chủ, CSS tĩnh và Room trả 200; User, Booking và Notification trả 401 JSON `SIGN_IN_REQUIRED`; API không xác định bị chặn 404. Edge InPrivate mở đúng liên kết Hội An 19–21/12/2026 và hiển thị tồn hai hạng phòng. | **Đạt trong lượt kiểm tra ẩn danh lúc 17:37:00 ICT**; không chứng minh đăng nhập thành công, giao dịch hoặc gửi email. |
| Đăng nhập, tìm phòng, tạo đơn, nhân viên xác nhận, khách xem/hủy | Thao tác thành công từ frontend HTTPS trên dữ liệu thử tách biệt. | **Chưa kiểm thử đầu cuối trên AWS**. Đã xác minh định tuyến tới cả bốn backend qua HTTPS bằng yêu cầu ẩn danh. Không dùng ALB HTTP công khai cho API cần xác thực. |
| Sự kiện và thông báo web | Một đơn thử xác minh được sự kiện qua SNS/SQS, bản ghi DynamoDB và giao diện. | **Chưa xác minh đầu cuối**. |
| Email thật | Một mail đến hộp thư thử nghiệm do người dùng kiểm soát, qua cấu hình SMTP được phê duyệt. | **Chưa xác minh**; không gửi email thật trong lượt này. |
| Chi phí sau thử nghiệm | `DesiredCount=0` cho bốn backend, không thay đổi frontend. | **Đạt sau lượt smoke**. ECS Console xác nhận bốn backend đều `0/0` (đang chạy/mong muốn), frontend `1/1`. `DesiredCount=0` chỉ dừng task backend, không tắt ALB hay RDS. |

## 3. Commit và khả năng tái lập

Các ref dưới đây được đọc từ checkout Windows. Đây là **mốc mã nguồn có đối tượng Git**, không phải xác nhận 5 image hoặc template AWS đã được build từ đúng các commit này. Working tree có thay đổi local.

| Mốc | Commit / định danh |
| --- | --- |
| Nền Tuần 1; `HEAD` và ref local `origin/main` khi lập báo cáo | `577701569463a80e9f805a641394bd8aea73f8ba` |
| Mã nguồn 5 ứng dụng trên các nhánh đã lưu | User `5205442`, Room `e54e169`, Booking `7025503`, Notification `02dc9ac`, frontend `4053cfc` |
| Docker Compose hiện tại và template cập nhật Tuần 2 | Chưa xác minh commit riêng đại diện đúng các bản đã triển khai. SHA-256 **file template local** lúc lập báo cáo: `f4238b8cc250d2abd2e33f61043dc3dce6a4095327b147356ff102ab8a649a3e`. |
| Image ECR | Dùng thẻ `stayviet-20261216t134055z-dd5b676b` để tra lại các image digest. Không dùng thẻ thay cho commit. |

## 4. Minh chứng và việc còn lại

[Mục minh chứng](../evidence/week2/README.md) có năm ảnh Console thật: Stack info, hai phần Outputs, danh sách Resources lọc theo `Week2` (31 mục) và tab Tags của ECS Booking. Ảnh Booking chứng minh tag Owner trên một tài nguyên, không thay cho danh sách đầy đủ vì Learner Lab chặn tra cứu Resource Explorer. Ảnh Tuần 1 trong [báo cáo Tuần 1](./week1-report.md) không thay thế ảnh Tuần 2.

1. Nếu giảng viên yêu cầu danh sách đầy đủ các tài nguyên có tag Owner, bổ sung ảnh từ tài khoản có quyền Resource Explorer hoặc đối chiếu từng tài nguyên trong Console.
2. Chạy kiểm thử có xác thực qua HTTPS trên dữ liệu thử được phê duyệt. Kiểm tra riêng thông báo web và SMTP nếu đủ điều kiện; đưa số task backend về mức đã thống nhất sau buổi thử.

**Kết luận:** Danh mục demo Room đã được nạp vào RDS. Lượt kiểm tra ẩn danh xác minh trang web và cả bốn backend qua HTTPS; Edge mở trực tiếp đúng trang khách sạn. `hotel-foundation` và stack quản lý frontend đều xác nhận `UPDATE_COMPLETE`. Chưa xác minh đăng nhập thành công, giao dịch đặt phòng, thông báo web hay SMTP thật. Bằng chứng tag hiện ở mức một tài nguyên; còn thiếu danh sách đầy đủ nếu đề bài bắt buộc.

### Bổ sung minh chứng ngày 18/12/2026

- [Danh sách tag Owner](../evidence/week2/week2-owner-tag-all-resources.png) đã bổ sung kết quả AWS Resource Tagging API gồm 72 mục có cùng tag `Owner=PhanNgocTrung-24110366` và `Project=HotelBooking`.
- [ECS đang chạy](../evidence/week2/week2-ecs-five-services-running.png) xác nhận cả 5 service Fargate có 1/1 task. [Health check và CloudWatch](../evidence/week2/week2-backend-health-cloudwatch-https.png) xác nhận bốn backend Healthy và các phản hồi HTTP qua API Gateway.
- [Tìm phòng](../evidence/week2/week2-website-search.png), [tồn phòng](../evidence/week2/week2-website-room-availability.png) và [đơn đã tồn tại](../evidence/week2/week2-website-existing-booking.png) được chụp từ website triển khai thực tế. Đơn #1 đang chờ nhân viên xác nhận. Chưa có ảnh xác nhận/hủy đơn hoặc gửi email thật trong lượt này.
- [Scale-to-zero](../evidence/week2/week2-ecs-scale-to-zero.png) xác nhận lúc 12:46:47 ICT ngày 18/12/2026 cả 5 ECS Service có Desired, Pending và Running bằng 0 theo yêu cầu cuối buổi.

Danh mục đầy đủ và giới hạn của từng ảnh tại [README minh chứng Tuần 2](../evidence/week2/README.md).
