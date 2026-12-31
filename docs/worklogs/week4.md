# Tuần 4 — Kiểm thử tải và hoàn thiện hệ thống

**Sinh viên** Phan Ngọc Trung · **MSSV** 24110366 · **Hình thức** Cá nhân

**Nộp báo cáo (UTC+7)** Chưa có mốc nộp

**Khoảng ngày có minh chứng** 27–31/12/2026 · **Môi trường** AWS Academy Learner Lab, `us-east-1`

[Nhật ký 4 tuần](README.md) · [Thư mục minh chứng](../evidence/week4/)

Tổng 16,5 giờ do sinh viên xác nhận. Thời lượng từng việc là ước tính hồi cứu.

| Ngày (Date) | Công việc (Task performed) | Số giờ (Hours) | Dịch vụ và tài nguyên AWS (AWS services / resources) | Minh chứng (Evidence) | Vấn đề và cách xử lý (Problems & how solved) |
|---|---|---:|---|---|---|
| 27/12 | Rà soát các stack sau khi chuyển frontend về hotel-foundation. Kiểm tra kết quả chuyển stayviet-https-edge. | 2 | CloudFormation, API Gateway, ECS | [Các stack](../evidence/week4/Screenshot%202026-12-27%20171126.png) · [Refactor](../evidence/week4/Screenshot%202026-12-27%20171213.png) | Refactor rollback vì stage bật AutoDeploy không nhận DeploymentId. Giữ stack HTTPS riêng để bảo toàn địa chỉ website. |
| 28/12 | Gọi điểm thử lỗi Room trả HTTP 503, theo dõi tỷ lệ 5XX và xác minh cảnh báo qua email. | 2 | Room, ALB, CloudWatch, SNS | [HTTP 503](../evidence/week4/Screenshot%202026-12-28%20141450.png) · [Trạng thái](../evidence/week4/Screenshot%202026-12-28%20140629.png) · [Biểu đồ](../evidence/week4/Screenshot%202026-12-28%20140921.png) · [Lịch sử](../evidence/week4/Screenshot%202026-12-28%20141101.png) · [Email](../evidence/week4/Screenshot%202026-12-28%20141024.png) | Alarm hotel-room-error-rate chuyển từ OK sang ALARM lúc 07:05:42 UTC. Script gặp EndpointConnectionError sau đó, nên kiểm tra kết quả qua Console và thư SNS. |
| 28/12 | Chạy k6 với 1 người dùng ảo. Đăng nhập, tìm phòng, tải giấy tờ, tạo và xem đơn #5. | 1 | API Gateway, ECS Fargate, k6 | [Kết quả 1 VU](../evidence/week4/Screenshot%202026-12-28%20151111.png) | Đạt 6/6 kiểm tra. Đơn chờ nhân viên duyệt. Thời gian đo kết thúc trước bước duyệt. |
| 28/12 | Chạy k6 với 3 người dùng ảo đồng thời, tạo các đơn #6, #7 và #8. | 1 | API Gateway, ECS Fargate, k6 | [Kết quả 3 VU](../evidence/week4/Screenshot%202026-12-28%20151311.png) | Đạt 18/18 kiểm tra. Ba phiên dùng chung một tài khoản khách, cả ba đơn được giữ phòng và chờ duyệt. |
| 28/12 | Đối chiếu CPU và RAM của 4 backend trong khoảng chạy 1 VU. | 0,5 | ECS, CloudWatch | [Booking](../evidence/week4/Screenshot%202026-12-28%20143520.png) · [Room](../evidence/week4/Screenshot%202026-12-28%20144110.png) · [User](../evidence/week4/Screenshot%202026-12-28%20144326.png) · [Notification](../evidence/week4/Screenshot%202026-12-28%20145206.png) | Đối chiếu mốc UTC của k6 với khoảng thời gian trên biểu đồ ECS. |
| 28/12 | Thu thập biểu đồ tài nguyên khi chạy 3 VU và so sánh với lần chạy trước. | 0,5 | ECS, CloudWatch | [Booking](../evidence/week4/Screenshot%202026-12-28%20150114.png) · [Room](../evidence/week4/Screenshot%202026-12-28%20150233.png) · [User](../evidence/week4/Screenshot%202026-12-28%20150453.png) · [Notification](../evidence/week4/Screenshot%202026-12-28%20150842.png) | Mẫu thử ngắn và ít đơn. Chưa đủ căn cứ kết luận về giới hạn tải hay cấu hình mở rộng tối ưu. |
| 28/12 | Bổ sung đổi mật khẩu và chuyển giao diện Việt – Anh trong mã nguồn local. | 3,5 | User Service, Next.js | [User Service](https://github.com/phanngoctrung2006-art/hotel_booking/commit/6225bcb539ca472ae7a57a975f1e7008cbed3644) · [Frontend](https://github.com/phanngoctrung2006-art/hotel_booking/commit/62943d3136f1994bfc9448dc7c0b4693396d9407) · [Đổi mật khẩu](../../diagram/diagram_PNG/15-change-password-sequence.drawio.png) | Đối chiếu mã nguồn với [ảnh giao diện local](../evidence/giao-dien/). Các commit ghi nhận phiên bản mã nguồn, chưa xác định bản chạy trên ECS. |
| 29/12 | Cập nhật 19 sơ đồ và bổ sung 4 sơ đồ về trạng thái đơn, nhân viên, failover và cảnh báo. Xuất 23 cặp Draw.io và PNG. | 6 | ECS, ALB, CloudWatch, SNS | [AWS](../../diagram/diagram_PNG/12-aws-architecture.drawio.png) · [Trạng thái](../../diagram/diagram/20-booking-state-machine.drawio) · [Nhân viên](../../diagram/diagram/21-staff-management-sequence.drawio) · [Failover](../../diagram/diagram/22-multi-az-failover.drawio) · [Alarm](../../diagram/diagram/23-monitoring-alerting.drawio) | Đối chiếu kiến trúc với kiểm kê AWS và minh chứng, phân biệt cấu hình local với hạ tầng đã triển khai. |
| **Tổng tuần 4** | | **16,5** | | | |

### Phạm vi đối chiếu

Nhật ký dựa trên 21 ảnh tuần 4, mã nguồn và bộ sơ đồ. Mục 6 của báo cáo tuần 3 là kế hoạch.

### Kết quả k6 ngày 28/12/2026

| Ca thử | Bắt đầu (UTC) | HTTP/giây | p95 HTTP | p95 luồng đặt phòng | Lỗi HTTP | Đơn chờ duyệt |
|---|---|---:|---:|---:|---:|---:|
| 1 VU | 07:25:47 | 0,641481 | 3,34 giây | 7,79 giây | 0/5 | 1 |
| 3 VU | 07:54:42 | 4,729193 | 724,88 ms | 3,12 giây | 0/15 | 3 |

Số yêu cầu HTTP mỗi giây lấy từ `http_reqs`. p95 của cả luồng lấy từ `booking_flow_duration`. Với một lần đặt ở ca đầu, p95 của luồng chỉ phản ánh lần chạy đó.

### Minh chứng bổ sung ngày 31/12

[Chi phí và dọn dẹp](../evidence/week4/) gồm số liệu Cost Explorer, giới hạn quyền quản lý thẻ và hộp thoại xác nhận Reset Lab. [Báo cáo tổng kết](../reports/StayViet-24110366-30-trang.docx) có liên kết video demo. Các tài liệu này được bổ sung sau khi chốt bảng giờ đến ngày 29/12. Tổng giờ đã khai vẫn là 16,5 giờ.
