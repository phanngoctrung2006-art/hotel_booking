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

---

# Sử dụng AI trong Tuần 4 — Hotel Booking System

**Phan Ngọc Trung · MSSV 24110366 · 27–31/12/2026 · 16,5 giờ**

[Nhật ký tuần 4](docs/worklogs/week4.md) · [Minh chứng AWS và k6](docs/evidence/week4/) · [Báo cáo tổng kết, mục 8.2](docs/reports/StayViet-24110366.docx)

Trong tuần cuối, em dùng ChatGPT để tìm hiểu lỗi trên AWS và cách đọc kết quả kiểm thử. Em dùng OpenAI Codex để hỗ trợ sửa mã nguồn, chạy thử, đối chiếu tài liệu và chuẩn bị báo cáo. Em quyết định phạm vi thử nghiệm, trực tiếp theo dõi hệ thống trên Learner Lab và chọn minh chứng cho từng kết quả.

## 1. Nội dung hỗ trợ và cách kiểm chứng

| Phần công việc | Công cụ AI | Em đã yêu cầu và sử dụng kết quả như thế nào? | Em đã kiểm tra và điều chỉnh những gì? |
|---|---|---|---|
| Hợp nhất hạ tầng | ChatGPT, Codex | Em hỏi cách chuyển tài nguyên về `hotel-foundation` mà vẫn giữ địa chỉ website. Codex hỗ trợ rà soát mẫu CloudFormation. ChatGPT giải thích lỗi liên quan đến `AutoDeploy` và `DeploymentId`. | Em đối chiếu [danh sách stack](docs/evidence/week4/week4-01-cloudformation-stack-overview.png) với [kết quả rollback](docs/evidence/week4/week4-02-cloudformation-https-edge-refactor-rollback.png). Sau khi chuyển frontend, em giữ riêng `stayviet-https-edge` để bảo toàn địa chỉ truy cập trong thời gian thử nghiệm. |
| Cảnh báo lỗi 5XX | ChatGPT, Codex | Em cần kiểm tra cảnh báo tỷ lệ lỗi khi Room Service trả HTTP 503. ChatGPT hướng dẫn đọc chỉ số của target group. Codex hỗ trợ chuẩn bị bản thử nghiệm và chạy tập lệnh gọi API. | Em kiểm tra [phản hồi 503](docs/evidence/week4/week4-03-room-5xx-probe-http-503.png), [lịch sử CloudWatch](docs/evidence/week4/week4-06-cloudwatch-room-5xx-alarm-history.png) và [email SNS](docs/evidence/week4/week4-07-sns-room-5xx-alarm-email.png). Em ghi lại cả lỗi kết nối của tập lệnh sau khi cảnh báo được kích hoạt. |
| Kiểm thử tải đặt phòng | ChatGPT, Codex | Em chọn hai mức tải là 1 và 3 người dùng ảo. Codex hỗ trợ viết và chạy [kịch bản k6](load-test/scripts/booking-flow.js) từ đăng nhập, tìm phòng, tải giấy tờ giả lập đến tạo và xem lại đơn. | Em đối chiếu [đơn #5](load-test/results/week4-1vu-1order-20261228-072547.txt) và [các đơn #6–8](load-test/results/week4-3vu-3orders-20261228-075442.txt). Em ghi rõ ba phiên dùng chung một tài khoản khách. Mỗi lượt đo kết thúc khi hệ thống đã giữ phòng và đơn đang chờ duyệt. |
| Phân tích hiệu năng | ChatGPT, Codex | Em hỏi cách phân biệt số yêu cầu HTTP mỗi giây, p95 của một yêu cầu và p95 của cả luồng đặt phòng. Codex hỗ trợ tổng hợp số liệu k6 và biểu đồ ECS. | Em so sánh [mốc giờ trên các biểu đồ CPU và RAM](docs/worklogs/week4.md#cpu-ram) với thời điểm chạy k6. Em tách số đo Notification vì hai ảnh được ghi nhận sau lượt thử. |
| Đổi mật khẩu và giao diện Việt – Anh | Codex | Em yêu cầu bổ sung chức năng đổi mật khẩu, chuyển ngôn ngữ và làm nổi bật mục đang chọn. Codex hỗ trợ sửa [User Service](https://github.com/phanngoctrung2006-art/hotel_booking/commit/6225bcb) và [frontend](https://github.com/phanngoctrung2006-art/hotel_booking/commit/62943d3). | Em xác định vị trí cần làm nổi bật ở mục Đơn đặt phòng và yêu cầu điều chỉnh lại. Em dùng [ảnh giao diện theo vai trò](docs/evidence/giao-dien/) để minh họa phiên bản local, tách riêng với minh chứng chạy trên AWS. |
| Sơ đồ và báo cáo | ChatGPT, Codex | Em cung cấp mẫu báo cáo, rubric và minh chứng từng tuần. Codex hỗ trợ cập nhật [23 sơ đồ](diagram/), chụp giao diện bằng Playwright, soạn báo cáo, kịch bản demo và nhật ký. | Em yêu cầu trình bày lại theo mẫu của giảng viên, giữ báo cáo trong 30 trang và dùng ảnh mới cho giao diện. Em xác nhận tổng giờ từng tuần. Thời lượng theo từng việc là ước tính hồi cứu. |
| Chi phí và dọn dẹp | ChatGPT, Codex | Em hỏi cách đọc Cost Explorer, phân biệt chi phí sử dụng với tín dụng và chọn ảnh minh chứng dọn dẹp. Codex hỗ trợ đối chiếu các con số trong ảnh. | Em kiểm tra [chi phí theo dịch vụ](docs/evidence/week4/week4-19-cost-explorer-december-by-service.png) và [thông báo giới hạn quyền](docs/evidence/week4/week4-20-billing-cost-allocation-tags-access-denied.png). Em trình bày chi phí theo dịch vụ vì tài khoản Lab không có quyền quản lý thẻ phân bổ chi phí. |
| Bàn giao mã nguồn | Codex | Em yêu cầu tách thay đổi theo từng nhánh. Codex chạy kiểm tra Maven và TypeScript, tạo commit, đẩy các nhánh lên GitHub và [hợp nhất vào main](https://github.com/phanngoctrung2006-art/hotel_booking/commit/9868980) theo yêu cầu của em. | Em yêu cầu giữ nguyên 21 ảnh tuần 4. Sau lần hợp nhất, em đề nghị đổi tên ảnh theo nội dung và cập nhật đường dẫn trong nhật ký để thuận tiện đối chiếu. |

## 2. Những kết luận em rút ra từ minh chứng

- **Cảnh báo 5XX.** Lúc 14:05:42 ngày 28/12/2026 theo giờ Việt Nam, CloudWatch ghi nhận `hotel-room-error-rate` chuyển từ `OK` sang `ALARM`. Tập lệnh báo `EndpointConnectionError` sau đó. Em dựa vào lịch sử cảnh báo và thư SNS để xác nhận bước gửi cảnh báo thành công.
- **Phạm vi kiểm thử tải.** Hai lượt k6 tạo bốn đơn chờ duyệt, với 0 lỗi trên 20 yêu cầu HTTP. Mẫu đo này chưa đủ để xác định giới hạn tải hoặc kết luận Booking là điểm nghẽn. Phần nhân viên duyệt và gửi thông báo được kiểm chứng riêng trong [luồng đơn #4 ở tuần 3](docs/worklogs/week3.md).
- **Chi phí và trạng thái sau khi dọn dẹp.** [Cost Explorer](docs/evidence/week4/week4-18-cost-explorer-december-usage-and-credits.png) ghi nhận 13,61 USD chi phí sử dụng và 13,61 USD tín dụng. Số tiền còn lại tại thời điểm chụp là 0,00 USD. Em đã thực hiện Reset Lab. [Ảnh 21](docs/evidence/week4/week4-21-learner-lab-reset-confirmation-dialog.png) chỉ ghi lại hộp thoại trước khi xác nhận, nên chưa thể dùng ảnh này để đối chiếu danh sách tài nguyên sau khi reset.

## 3. Đóng góp cá nhân và xác nhận theo Appendix B

| Sinh viên | Trách nhiệm chính | Tổng giờ trong 4 tuần | Chữ ký |
|---|---|---:|---|
| Phan Ngọc Trung · 24110366 | Phân tích yêu cầu, lựa chọn kiến trúc, phát triển ứng dụng, triển khai trên Learner Lab, kiểm thử, đối chiếu minh chứng và trình bày kết quả. | [61 giờ](docs/worklogs/README.md) | __________________ |

**Lời cam kết để sinh viên xem xét trước khi ký**

Em cam kết đây là đồ án cá nhân của em, được triển khai trên tài khoản AWS Learner Lab của em. Em đã khai báo các phần có sự hỗ trợ của AI và ghi nguồn tài liệu tham khảo trong báo cáo. Em chịu trách nhiệm về nội dung đã nộp và có thể giải thích các phần có sử dụng AI.
