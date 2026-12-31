# Báo cáo tiến độ Tuần 4 — Hotel Booking System (Microservices on ECS)

- **Sinh viên thực hiện** Phan Ngọc Trung — MSSV 24110366, làm cá nhân
- **Giảng viên hướng dẫn** Thầy Huỳnh Xuân Phụng
- **Thời gian thực hiện** 27–31/12/2026, tổng cộng **16,5 giờ**
- **Môi trường** AWS Academy Learner Lab, khu vực `us-east-1`, cụm ECS `hotel-cluster` và môi trường local
- **Kho mã nguồn** [phanngoctrung2006-art/hotel_booking](https://github.com/phanngoctrung2006-art/hotel_booking)
- **Hồ sơ** [Nhật ký tuần 4](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/worklogs/week4.md) · [Khai báo sử dụng AI](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/AI_Usage.md) · [Minh chứng tuần 4](https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/docs/evidence/week4) · [Video demo](https://drive.google.com/file/d/1e6NX7w7H7o267dTyf58nqnTfOMoUmt_q/view?usp=drive_link)

Tuần 3, em đã theo dõi đơn #4 từ lúc khách đăng nhập đến khi nhận email xác nhận. Trong tuần cuối, em kiểm tra khả năng tiếp nhận nhiều yêu cầu đặt phòng cùng lúc, thử cảnh báo bằng lỗi HTTP 503 thực tế và rà soát chi phí trước khi dọn dẹp môi trường AWS.

Hai lượt k6 tạo được **4 đơn chờ duyệt** và ghi nhận **0 lỗi trên 20 yêu cầu HTTP**. Trong phép thử lỗi riêng, CloudWatch kích hoạt cảnh báo của Room Service và SNS gửi email. Chi phí sử dụng tháng 12 ước tính **13,61 USD**, trong đó Elastic Load Balancing chiếm 64,1%.

## 1. Kiểm thử tổng thể và hoàn thiện ứng dụng

### 1.1. Đối chiếu luồng đặt phòng trên AWS

Em dùng đơn #4 tại An Hải Beach House làm mốc đối chiếu cho các phép thử tuần 4. Đơn gồm một phòng Standard và một phòng Deluxe, tổng tiền 5.000.000 đồng. Sau khi nhân viên kiểm tra giấy tờ và duyệt đơn, Booking ghi sự kiện vào Outbox lúc 09:44:45 UTC ngày 23/12. Hai giây sau, DynamoDB ghi nhận cùng mã sự kiện với trạng thái `sent=true`. Em đối chiếu thêm thư xác nhận trong hộp thư khách hàng.

**Minh chứng tuần 3** · [Log Booking và Outbox](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/week3/week3-20-cloudwatch-booking-approval-outbox-logs.png) · [Log Notification](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/week3/week3-21-cloudwatch-notification-sns-sqs-dynamodb-smtp-logs.png) · [DynamoDB](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/week3/week3-24-dynamodb-booking-4-notification-sent.png) · [Email đơn #4](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/week3/week3-17-email-booking-4-confirmation.png)

### 1.2. Kiểm tra giao diện theo vai trò trên local

Em bổ sung chức năng đổi mật khẩu cho người dùng đã đăng nhập, chuyển đổi tiếng Việt và tiếng Anh, đồng thời làm nổi bật mục đang chọn trên thanh điều hướng. User Service kiểm tra mật khẩu hiện tại, từ chối mật khẩu mới trùng mật khẩu cũ và vô hiệu hóa mã đặt lại mật khẩu sau khi đổi thành công.

Em dùng Playwright để ghi lại [71 ảnh giao diện trên máy local](https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/docs/evidence/giao-dien). Tài khoản, giấy tờ và dữ liệu lưu trú trong bộ ảnh là dữ liệu mẫu.

| Vai trò | Thao tác đối chiếu | Minh chứng |
|---|---|---|
| Khách chưa đăng nhập | Mở trang đăng ký, chuyển ngôn ngữ ở màn hình đăng nhập. | [Đăng ký](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/01-cong-khai/04-dang-ky.png) · [Đăng nhập bằng tiếng Anh](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/01-cong-khai/03-login-en.png) |
| Khách hàng | Khai báo giấy tờ, xem đơn chờ duyệt, nhận thông báo, đổi ngày, hủy đơn và mở chức năng đổi mật khẩu. | [Giấy tờ](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/02-khach-hang/17-giay-to.png) · [Thông báo](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/02-khach-hang/24-thong-bao-guest.png) · [Sau đổi ngày](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/02-khach-hang/27-sau-doi-ngay.png) · [Sau hủy](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/02-khach-hang/28-sau-huy.png) · [Đổi mật khẩu](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/02-khach-hang/25-doi-mat-khau-guest.png) |
| Nhân viên | Xem hồ sơ, duyệt đơn trong khách sạn được phân công, nhận và trả từng phòng. | [Duyệt đơn](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/03-nhan-vien/34-da-duyet.png) · [Nhận hai phòng](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/03-nhan-vien/38-hai-phong.png) · [Trả một phòng](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/03-nhan-vien/39-tra-phong.png) |
| Quản trị viên | Quản lý nhân viên, thay đổi phân công khách sạn và kiểm tra hộp thoại thu hồi quyền. | [Phân công](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/04-quan-tri/68-phan-cong.png) · [Thu hồi quyền](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/docs/evidence/giao-dien/04-quan-tri/69-thu-hoi-quyen.png) |

Ở môi trường local, em dùng đơn #1 để kiểm tra đặt nhiều loại phòng và duyệt hồ sơ. Do đơn này chưa đến ngày nhận phòng, em dùng đơn mẫu #2 đã đến hạn để kiểm tra nhận cả hai phòng rồi trả riêng một phòng. Cách tách dữ liệu giúp kiểm tra từng bước mà vẫn giữ quy tắc về thời gian lưu trú.

## 2. Kiểm thử tải luồng đặt phòng trên AWS

### 2.1. Kịch bản và phạm vi đo

Ngày 28/12, em chạy [kịch bản k6](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/load-test/scripts/booking-flow.js) qua API Gateway với hai mức tải. Mỗi người dùng ảo (VU) thực hiện một lần đặt phòng Standard tại cùng khách sạn. Lượt đầu đặt cho ngày 11–12/01/2027. Lượt thứ hai dùng ba phiên đồng thời trên cùng một tài khoản khách, cùng đặt cho ngày 13–14/01/2027.

Mỗi phiên gửi năm yêu cầu HTTP. Kịch bản kiểm tra đăng nhập, tìm phòng, tải giấy tờ giả lập, tạo đơn và đọc lại chi tiết. Khi API tạo đơn trả HTTP 202, k6 tiếp tục kiểm tra trạng thái chờ nhân viên xác nhận và trạng thái giữ phòng `HELD`. Thời gian chờ nhân viên duyệt và gửi email nằm ngoài phép đo.

### 2.2. Kết quả hai lượt chạy

| Chỉ số | 1 VU | 3 VU đồng thời |
|---|---:|---:|
| Bắt đầu ngày 28/12/2026 (UTC) | 07:25:47 | 07:54:42 |
| Mã đơn chờ duyệt | #5 | #6, #7, #8 |
| Kiểm tra đạt | 6/6 | 18/18 |
| Yêu cầu HTTP mỗi giây | 0,641481 | 4,729193 |
| Lượt đặt đến bước chờ duyệt mỗi giây | 0,128296 | 0,945839 |
| p95 của một yêu cầu HTTP | 3,34 giây | 724,88 ms |
| p95 của luồng đặt phòng | 7,79 giây | 3,12 giây |
| Tỷ lệ lỗi HTTP | 0% (0/5) | 0% (0/15) |
| Ảnh kết quả | [08 · k6 một phiên](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20151111.png) | [13 · k6 ba phiên](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20151311.png) |
| Nhật ký gốc | [Kết quả đơn #5](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/load-test/results/week4-1vu-1order-20261228-072547.txt) | [Kết quả đơn #6–8](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/load-test/results/week4-3vu-3orders-20261228-075442.txt) |

**Điểm cần lưu ý ở đơn #5.** Trong lúc chạy, k6 đạt cả sáu kiểm tra, gồm kiểm tra giữ phòng. Sau khi k6 kết thúc, tập lệnh đọc lại đơn #5 ghi trạng thái chờ duyệt nhưng trường `allocation` hiển thị `None`. Ba đơn còn lại đều trả về `HELD` khi đọc lại. Em chưa xác định nguyên nhân chênh lệch của đơn #5 nên chỉ kết luận theo từng thời điểm quan sát.

### 2.3. CPU và RAM của các dịch vụ

Em đối chiếu thời điểm bắt đầu của k6 với các mốc trên biểu đồ ECS. Bảng ghi giá trị trung bình trên biểu đồ, theo giờ UTC.

| Dịch vụ | Mốc 1 VU | CPU | RAM | Mốc 3 VU | CPU | RAM |
|---|---|---:|---:|---|---:|---:|
| Booking | [09 · 07:25](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20143520.png) | 2,52% | 30,74% | [14 · 07:50](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20150114.png) | 2,01% | 32,82% |
| Room | [10 · 07:25](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20144110.png) | 1,15% | 28,65% | [15 · 07:50](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20150233.png) | 1,33% | 29,79% |
| User | [11 · 07:25](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20144326.png) | 1,37% | 28,13% | [16 · 07:50](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20150453.png) | 1,24% | 29,10% |
| Notification | [12 · 07:30](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20145206.png) | 1,02% | 20,02% | [17 · 08:05](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20150842.png) | 1,99% | 21,84% |

Hai mốc của Notification nằm sau các lượt chạy. Em giữ các số đo này để tham khảo và chỉ so sánh Booking, Room và User tại cùng mốc.

### 2.4. Nhận xét và đề xuất số task

Booking có CPU và RAM trung bình cao nhất trong ba dịch vụ đo cùng mốc. Khi chạy ba phiên, RAM trung bình của Booking đạt 32,82%, tăng 2,08 điểm phần trăm so với lượt đầu. CPU trung bình giảm từ 2,52% xuống 2,01%. Các số đo này chưa cho thấy Booking đã dùng hết tài nguyên.

Lượt ba phiên có p95 thấp hơn lượt một phiên. Lượt đầu chỉ có một đơn, còn lượt sau có ba đơn và sử dụng ngày lưu trú khác. Với mẫu ngắn như vậy, em chưa thể kết luận tăng số phiên giúp hệ thống chạy nhanh hơn, xác định điểm nghẽn hay chọn cấu hình mở rộng tối ưu.

Trong phạm vi Lab, em đề xuất dùng một task cho mỗi dịch vụ khi kiểm tra chức năng và hai task ở hai vùng sẵn sàng khi kiểm tra khả năng phục hồi. Nếu tiếp tục thử tải, em sẽ ưu tiên đo thời gian Booking chờ khóa dữ liệu và thời gian gọi Room, sau đó so sánh một và hai task trên cùng tập dữ liệu, cùng thời lượng và nhiều tài khoản độc lập.

## 3. Kích hoạt cảnh báo 5XX bằng lỗi thực tế

Ở tuần 3, em dừng User Service để kiểm tra cảnh báo sức khỏe. Tuần 4, em cần biết hệ thống có phát hiện lỗi khi dịch vụ vẫn nhận yêu cầu nhưng trả về HTTP 5XX hay không.

Em dùng bản thử nghiệm của Room Service để tạo phản hồi HTTP 503 có kiểm soát. CloudWatch tính tỷ lệ lỗi bằng số phản hồi 5XX từ target chia cho tổng số yêu cầu của cùng target group, nhân với 100. Cảnh báo `hotel-room-error-rate` có ngưỡng trên 5% trong hai kỳ liên tiếp, mỗi kỳ một phút.

| Bước đối chiếu | Kết quả | Minh chứng |
|---|---|---|
| Gọi API thử nghiệm | Room trả HTTP 503 lúc 07:05:33 và 07:05:36 UTC. | [03 · Phản hồi API](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20141450.png) |
| Theo dõi CloudWatch | Biểu đồ ghi nhận tỷ lệ lỗi tăng và cảnh báo chuyển sang `ALARM`. | [04 · Trạng thái](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20140629.png) · [05 · Biểu đồ](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20140921.png) |
| Kiểm tra lịch sử và email | Lúc 07:05:42 UTC, tức 14:05:42 giờ Việt Nam, CloudWatch ghi nhận chuyển từ `OK` sang `ALARM` và thực hiện hành động gửi đến SNS. Em nhận được email cảnh báo. | [06 · Lịch sử](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20141101.png) · [07 · Email SNS](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-28%20141024.png) |

Tập lệnh thử nghiệm báo `EndpointConnectionError` lúc 07:05:45 UTC. Em đối chiếu lịch sử CloudWatch và email để xác nhận cảnh báo đã phát ra trước khi kết nối gặp lỗi. Các phản hồi 503 được tạo trong phép thử riêng, trước hai lượt k6.

## 4. Rà soát CloudFormation và bảo mật

Em đã chuyển quyền quản lý dịch vụ frontend về stack `hotel-foundation`. Khi tiếp tục chuyển `stayviet-https-edge`, API Gateway từ chối đặt `DeploymentId` cho stage đang bật `AutoDeploy`. CloudFormation hoàn tác lần chuyển này.

Em giữ riêng stack HTTPS để bảo toàn địa chỉ truy cập trong thời gian kiểm thử và quay demo. Lỗi ghi nhận cho thấy xung đột cấu hình của stage. Em chưa có căn cứ kết luận Learner Lab cấm chuyển stack. Tệp [hotel-foundation.yaml](https://github.com/phanngoctrung2006-art/hotel_booking/blob/main/hotel-foundation.yaml) tập hợp cấu hình hạ tầng, còn phạm vi quản lý thực tế được xác định theo tài nguyên thuộc từng stack.

**Minh chứng** · [01 · Danh sách stack](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-27%20171126.png) · [02 · Lỗi chuyển stack HTTPS](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-27%20171213.png)

Về bảo mật, em đã bổ sung kiểm tra mật khẩu hiện tại trước khi thay đổi thông tin đăng nhập. Trong kế hoạch tuần 3, em dự kiến chuyển mật khẩu SMTP của Notification Service sang Secrets Manager. Hồ sơ tuần 4 chưa có minh chứng xác nhận thay đổi này trên ECS hoặc kết quả kiểm thử lại quyền đọc giấy tờ giữa hai khách sạn trên AWS. Em giữ hai nội dung này trong phạm vi cần kiểm chứng thêm.

## 5. Chi phí và dọn dẹp tài nguyên

### 5.1. Chi phí tháng 12/2026

Em chọn khoảng ngày 01–31/12 trong Cost Explorer và đối chiếu hai cách nhóm theo loại chi phí và theo dịch vụ. Tại thời điểm chụp, **chi phí sử dụng ước tính là 13,61 USD**. Khoản tín dụng AWS là **−13,61 USD**, số tiền còn lại sau khi trừ tín dụng là **0,00 USD**.

| Dịch vụ | Chi phí trước tín dụng (USD) |
|---|---:|
| Elastic Load Balancing | 8,73 |
| Elastic Container Service | 1,61 |
| Relational Database Service | 1,34 |
| VPC | 0,97 |
| Secrets Manager | 0,53 |
| CloudWatch | 0,36 |
| ECR và các khoản còn lại tính theo tổng | 0,07 |
| **Tổng** | **13,61** |

Elastic Load Balancing chiếm khoảng 64,1% chi phí sử dụng. Đưa số task ECS về 0 giúp giảm chi phí tính toán, nhưng ALB vẫn tồn tại và tiếp tục phát sinh phí. Vì vậy, khi kết thúc đồ án, em cần dọn cả các tài nguyên ngoài ECS. Trong thời gian thực hành, em cũng dùng chung một RDS MySQL cho ba cơ sở dữ liệu và tránh duy trì NAT Gateway.

Em đã kiểm tra thẻ `Project` và `Owner` trên tài nguyên từ tuần 2. Trang Cost Allocation Tags cho biết quyền quản lý thẻ phân bổ chi phí thuộc tài khoản thanh toán. Do giới hạn này, bảng trên phản ánh chi phí của tài khoản Lab theo dịch vụ, chưa tách riêng theo thẻ dự án.

**Minh chứng** · [18 · Chi phí và tín dụng](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-31%20172730.png) · [19 · Chi phí từng dịch vụ](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-31%20172857.png) · [20 · Giới hạn quyền quản lý thẻ](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-31%20173156.png)

### 5.2. Dọn dẹp cuối kỳ

Sau khi lưu video, kết quả thử tải và ảnh chi phí, em đã thực hiện Reset Lab ngày 31/12. [Ảnh 21 · Hộp thoại Reset Lab](https://github.com/phanngoctrung2006-art/hotel_booking/blob/29037f7/docs/evidence/week4/Screenshot%202026-12-31%20173305.png) ghi lại bước xác nhận trước khi xóa. Em chưa lưu ảnh kiểm kê tài nguyên sau khi reset. Số dư 0,00 USD ở mục 5.1 là kết quả khấu trừ tín dụng, nên không dùng số dư này để xác nhận tài nguyên đã được xóa.

## 6. Phân bổ thời gian và bàn giao

Theo góp ý của giảng viên về việc phân bổ thời gian, em ghi riêng từng đầu việc trong [nhật ký bốn tuần](https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/docs/worklogs). Bảng dưới đây gộp 10 đầu việc tuần 4 theo ngày. Thời gian từng nhóm là ước tính hồi cứu theo tổng 16,5 giờ đã ghi nhận.

| Ngày | Công việc | Giờ |
|---|---|---:|
| 27/12 | Rà soát stack, thử chuyển HTTPS Edge và phân tích rollback | 2 |
| 28/12 | Thử lỗi 503 và kiểm tra cảnh báo CloudWatch, SNS | 2 |
| 28/12 | Chạy hai lượt k6 và đối chiếu CPU, RAM | 3 |
| 28/12 | Đổi mật khẩu, chuyển ngôn ngữ và điều hướng | 3,5 |
| 29/12 | Cập nhật 19 sơ đồ và bổ sung 4 sơ đồ | 3 |
| 30/12 | Chụp giao diện theo vai trò và hoàn thiện báo cáo | 1,5 |
| 31/12 | Tổng hợp chi phí, dọn dẹp Lab, kiểm tra video và hợp nhất các nhánh | 1,5 |
| **Tổng tuần 4** | | **16,5** |

### Các commit và tài liệu đối chiếu

| Nội dung | Commit |
|---|---|
| Chạy local với dữ liệu demo hiện có | [4d083e0](https://github.com/phanngoctrung2006-art/hotel_booking/commit/4d083e0) |
| Đổi mật khẩu trên User Service và giao diện Việt – Anh | [6225bcb](https://github.com/phanngoctrung2006-art/hotel_booking/commit/6225bcb) · [62943d3](https://github.com/phanngoctrung2006-art/hotel_booking/commit/62943d3) |
| Kịch bản k6 và hai tệp kết quả | [9fb12ba](https://github.com/phanngoctrung2006-art/hotel_booking/commit/9fb12ba) |
| [23 sơ đồ Draw.io và PNG](https://github.com/phanngoctrung2006-art/hotel_booking/tree/main/diagram), gồm bốn sơ đồ mới về trạng thái đơn, nhân viên, phục hồi đa AZ và cảnh báo | [b6ca6f5](https://github.com/phanngoctrung2006-art/hotel_booking/commit/b6ca6f5) |
| 71 ảnh giao diện local theo vai trò | [a5c1dc7](https://github.com/phanngoctrung2006-art/hotel_booking/commit/a5c1dc7) |
| 21 ảnh gốc tuần 4, nhật ký và bản báo cáo tại thời điểm lưu | [29037f7](https://github.com/phanngoctrung2006-art/hotel_booking/commit/29037f7) |
| Hợp nhất các nhánh ứng dụng và hạ tầng vào `main` | [9868980](https://github.com/phanngoctrung2006-art/hotel_booking/commit/9868980) |

Sau bốn tuần, em đã thực hiện **61 giờ**. Hồ sơ bàn giao gồm báo cáo tổng kết ([PDF](StayViet-24110366.pdf) · [Word](StayViet-24110366.docx)), [video demo](https://drive.google.com/file/d/1e6NX7w7H7o267dTyf58nqnTfOMoUmt_q/view?usp=drive_link), [nhật ký công việc](../worklogs/README.md), [khai báo sử dụng AI](../../AI_Usage.md) và [bộ minh chứng tuần 4](../evidence/week4/). Khi phát triển tiếp, em sẽ ưu tiên làm rõ kết quả đọc lại đơn #5 và đo tải kéo dài trước khi quyết định tăng số task.
