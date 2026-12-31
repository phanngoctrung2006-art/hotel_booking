# Tuần 4 — Kiểm thử, chi phí và bàn giao StayViet

**Sinh viên** Phan Ngọc Trung · **MSSV** 24110366 · **Hình thức** Cá nhân

**Thời gian thực hiện** 27–31/12/2026 · **Tổng cộng** 16,5 giờ

**Dự kiến nộp** 19:00 ngày 31/12/2026 (giờ Việt Nam, UTC+7)

**Môi trường** AWS Academy Learner Lab, `us-east-1` và máy local

[Nhật ký 4 tuần](README.md) · [21 ảnh tuần 4](../evidence/week4/) · [Báo cáo tổng kết](../reports/StayViet-24110366.docx) · [Video demo](https://drive.google.com/file/d/1e6NX7w7H7o267dTyf58nqnTfOMoUmt_q/view?usp=drive_link)

Hai lượt k6 tạo thành công **4 đơn chờ duyệt**, với **0 lỗi trên 20 yêu cầu HTTP**. CloudWatch chuyển cảnh báo Room sang `ALARM` và SNS gửi email. Elastic Load Balancing chiếm **64,1%** chi phí sử dụng tháng 12 trước khi trừ tín dụng.

## 1. Nhật ký công việc

Tổng 16,5 giờ là thời lượng em đã xác nhận cho tuần 4. Số giờ từng việc được ước tính theo khối lượng thực hiện. Ngày trong bảng là ngày làm việc, các commit tổng hợp được lưu ngày 31/12.

| Ngày | Công việc | Giờ | Dịch vụ và công cụ | Minh chứng | Kết quả và cách xử lý |
|---|---|---:|---|---|---|
| 27/12 | Rà soát việc chuyển frontend về `hotel-foundation` và thử gộp stack HTTPS. | 2 | CloudFormation, API Gateway, ECS | [01 · Danh sách stack](../evidence/week4/week4-01-cloudformation-stack-overview.png) · [02 · Rollback](../evidence/week4/week4-02-cloudformation-https-edge-refactor-rollback.png) | API Gateway từ chối đặt `DeploymentId` khi stage bật `AutoDeploy`. Em giữ `stayviet-https-edge` riêng để bảo toàn địa chỉ website trong thời gian thử nghiệm. |
| 28/12 | Tạo lỗi HTTP 503 có kiểm soát ở Room Service và theo dõi cảnh báo đến hộp thư. | 2 | ALB, CloudWatch, SNS | [03 · HTTP 503](../evidence/week4/week4-03-room-5xx-probe-http-503.png) · [04 · Trạng thái](../evidence/week4/week4-04-cloudwatch-room-5xx-alarm-status.png) · [05 · Biểu đồ](../evidence/week4/week4-05-cloudwatch-room-5xx-error-rate-graph.png) · [06 · Lịch sử](../evidence/week4/week4-06-cloudwatch-room-5xx-alarm-history.png) · [07 · Email](../evidence/week4/week4-07-sns-room-5xx-alarm-email.png) | Cảnh báo `hotel-room-error-rate` chuyển từ `OK` sang `ALARM` lúc 14:05:42 giờ Việt Nam. Khi tập lệnh báo `EndpointConnectionError` sau đó, em đối chiếu lịch sử CloudWatch và email SNS để xác minh kết quả. |
| 28/12 | Chạy một người dùng ảo để kiểm tra từng bước đặt phòng. | 1 | k6, API Gateway, ECS Fargate | [08 · Kết quả 1 VU](../evidence/week4/week4-08-k6-1vu-booking-5-results.png) | Đạt 6/6 kiểm tra. Hệ thống giữ phòng cho đơn #5 và đưa đơn vào trạng thái chờ nhân viên duyệt. |
| 28/12 | Chạy ba phiên đồng thời trên cùng tài khoản khách. | 1 | k6, API Gateway, ECS Fargate | [13 · Kết quả 3 VU](../evidence/week4/week4-13-k6-3vu-bookings-6-to-8-results.png) | Đạt 18/18 kiểm tra. Mỗi phiên tạo một đơn riêng, lần lượt là #6, #7 và #8. |
| 28/12 | Đối chiếu CPU và RAM của bốn dịch vụ với thời gian chạy k6. | 1 | ECS, CloudWatch | [Ảnh 09–12 và 14–17](#cpu-ram) | Em tách số đo của Notification vì thời điểm ghi nhận muộn hơn ba dịch vụ còn lại. |
| 28/12 | Bổ sung đổi mật khẩu, chuyển tiếng Việt – Anh và đánh dấu mục đang chọn trên thanh điều hướng. | 3,5 | Spring Boot, Next.js, Docker Compose | [User Service](https://github.com/phanngoctrung2006-art/hotel_booking/commit/6225bcb539ca472ae7a57a975f1e7008cbed3644) · [Frontend](https://github.com/phanngoctrung2006-art/hotel_booking/commit/62943d3136f1994bfc9448dc7c0b4693396d9407) · [Chạy local](https://github.com/phanngoctrung2006-art/hotel_booking/commit/4d083e0db6042ddeff31d368b461f0c2ec2e13d9) | Kiểm tra mật khẩu hiện tại trước khi cho phép đổi. Đối chiếu giao diện theo từng vai trò trên máy local. |
| 29/12 | Cập nhật 19 sơ đồ và bổ sung 4 sơ đồ về trạng thái đơn, quản lý nhân viên, chuyển đổi dự phòng giữa hai vùng sẵn sàng và cảnh báo. | 3 | Draw.io, ECS, ALB, CloudWatch, SNS | [23 cặp Draw.io và PNG](../../diagram/) · [Commit sơ đồ](https://github.com/phanngoctrung2006-art/hotel_booking/commit/b6ca6f5e6a810cc97c6847ee7804d562f3fc12cc) | Đối chiếu sơ đồ với mã nguồn và kiến trúc đã triển khai, làm rõ ranh giới giữa các dịch vụ. |
| 30/12 | Chụp màn hình theo vai trò và hoàn thiện nội dung báo cáo tổng kết. | 1,5 | Playwright, StayViet local, Word | [71 ảnh giao diện](../evidence/giao-dien/) · [Báo cáo](../reports/StayViet-24110366.docx) | Tách ảnh giao diện local khỏi ảnh AWS để người đọc nhận biết môi trường kiểm thử. |
| 31/12 | Tổng hợp chi phí tháng 12, kiểm tra quyền phân bổ chi phí theo thẻ và dọn dẹp Learner Lab. | 1 | Cost Explorer, AWS Academy | [Ảnh 18–21](#chi-phi) | Đối chiếu chi phí sử dụng với tín dụng. Do tài khoản Lab thiếu quyền quản lý thẻ, em phân tích chi phí theo dịch vụ. |
| 31/12 | Tổng hợp video demo, kiểm tra liên kết và hợp nhất các nhánh vào `main`. | 0,5 | Google Drive, GitHub | [Video demo](https://drive.google.com/file/d/1e6NX7w7H7o267dTyf58nqnTfOMoUmt_q/view?usp=drive_link) · [Commit hợp nhất](https://github.com/phanngoctrung2006-art/hotel_booking/commit/9868980cdf7d23e066328244b0d8edc63f3b6c29) | Đối chiếu mã nguồn, sơ đồ, kết quả kiểm thử và nhật ký của bốn tuần trên GitHub. |
| **Tổng tuần 4** | | **16,5** | | | |

## 2. Kết quả kiểm thử đặt phòng trên AWS

[Kịch bản k6](../../load-test/scripts/booking-flow.js) đo từ lúc khách đăng nhập, tìm phòng, tải giấy tờ giả lập, tạo đơn đến khi đọc lại đơn và xác nhận phòng đã được giữ. Thời gian chờ nhân viên duyệt và gửi email nằm ngoài phép đo. [Nhật ký tuần 3](week3.md) ghi nhận các bước này với đơn #4.

| Lượt thử | Bắt đầu (UTC) | Yêu cầu HTTP/giây | p95 mỗi yêu cầu | p95 luồng đặt phòng | Tỷ lệ lỗi HTTP | Đơn chờ duyệt |
|---|---|---:|---:|---:|---:|---:|
| [1 người dùng ảo](../../load-test/results/week4-1vu-1order-20261228-072547.txt) | 07:25:47 | 0,641481 | 3,34 giây | 7,79 giây | 0% (0/5) | 1 |
| [3 người dùng ảo](../../load-test/results/week4-3vu-3orders-20261228-075442.txt) | 07:54:42 | 4,729193 | 724,88 ms | 3,12 giây | 0% (0/15) | 3 |

Mỗi đơn phát sinh 5 yêu cầu HTTP. Trong lượt đầu, p95 của cả luồng chỉ phản ánh một lần đặt phòng. Lượt ba phiên có p95 thấp hơn, nhưng bốn đơn chưa đủ để kết luận tốc độ tăng theo số người dùng hoặc xác định tải tối đa.

<a id="cpu-ram"></a>

### CPU và RAM trung bình theo mốc quan sát

Các mốc thời gian trong bảng dùng UTC để đối chiếu trực tiếp với biểu đồ ECS. Các ảnh 09–12 thuộc lượt 1 VU, các ảnh 14–17 thuộc lượt 3 VU.

| Dịch vụ | Ảnh 1 VU | CPU | RAM | Ảnh 3 VU | CPU | RAM |
|---|---|---:|---:|---|---:|---:|
| Booking | [09 · 07:25](../evidence/week4/week4-09-ecs-1vu-booking-cpu-memory.png) | 2,52% | 30,74% | [14 · 07:50](../evidence/week4/week4-14-ecs-3vu-booking-cpu-memory.png) | 2,01% | 32,82% |
| Room | [10 · 07:25](../evidence/week4/week4-10-ecs-1vu-room-cpu-memory.png) | 1,15% | 28,65% | [15 · 07:50](../evidence/week4/week4-15-ecs-3vu-room-cpu-memory.png) | 1,33% | 29,79% |
| User | [11 · 07:25](../evidence/week4/week4-11-ecs-1vu-user-cpu-memory.png) | 1,37% | 28,13% | [16 · 07:50](../evidence/week4/week4-16-ecs-3vu-user-cpu-memory.png) | 1,24% | 29,10% |
| Notification | [12 · 07:30](../evidence/week4/week4-12-ecs-1vu-notification-cpu-memory.png) | 1,02% | 20,02% | [17 · 08:05](../evidence/week4/week4-17-ecs-3vu-notification-cpu-memory.png) | 1,99% | 21,84% |

Trong ba dịch vụ đo cùng mốc, Booking có CPU và RAM trung bình cao nhất ở cả hai lượt. Em sẽ ưu tiên theo dõi Booking khi thử tải dài hơn. Các số đo hiện tại chưa đủ để kết luận Booking là điểm nghẽn. Hai ảnh Notification được ghi nhận sau từng lượt thử nên chỉ dùng để tham khảo.

<a id="chi-phi"></a>

## 3. Chi phí và dọn dẹp cuối kỳ

| Minh chứng ngày 31/12 | Kết quả đối chiếu |
|---|---|
| [18 · Chi phí và tín dụng](../evidence/week4/week4-18-cost-explorer-december-usage-and-credits.png) | Cost Explorer ước tính chi phí sử dụng từ 01 đến 31/12 là **13,61 USD**. Tín dụng bù 13,61 USD, số tiền còn lại là **0,00 USD** tại thời điểm chụp. |
| [19 · Chi phí theo dịch vụ](../evidence/week4/week4-19-cost-explorer-december-by-service.png) | Elastic Load Balancing 8,73 USD, ECS 1,61 USD, RDS 1,34 USD và VPC 0,97 USD. Riêng cân bằng tải chiếm khoảng 64,1% tổng chi phí sử dụng. |
| [20 · Quyền quản lý thẻ](../evidence/week4/week4-20-billing-cost-allocation-tags-access-denied.png) | AWS chỉ cho phép tài khoản thanh toán quản lý Cost Allocation Tags. Số liệu trên phản ánh chi phí của tài khoản Lab, chưa tách theo `Owner` hoặc `Project`. |
| [21 · Hộp thoại Reset Lab](../evidence/week4/week4-21-learner-lab-reset-confirmation-dialog.png) | Em đã thực hiện Reset Lab sau khi lưu minh chứng. Ảnh 21 ghi lại bước hỏi xác nhận trước khi xóa. Bộ ảnh hiện có chưa thể hiện trạng thái tài nguyên sau khi reset. |

Giảm số task ECS về 0 giúp tiết kiệm chi phí chạy ứng dụng. Bộ cân bằng tải vẫn tồn tại khi các task dừng, nên việc dọn dẹp cuối kỳ cần bao gồm cả hạ tầng ngoài ECS.
