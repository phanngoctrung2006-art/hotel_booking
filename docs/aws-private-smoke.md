# Chạy thử luồng đặt phòng và thông báo Tuần 2 qua ALB nội bộ

Các bước dưới đây dành cho **AWS Learner Lab có dữ liệu thử nghiệm riêng**. Đây không phải hướng dẫn triển khai. Tool không gọi AWS SDK/CLI, không đổi ECS, CloudFormation, IAM, ALB hay đọc RDS/Secrets Manager. Chế độ ghi gọi đúng các API ứng dụng cần cho một đơn giả; không dùng tài khoản khách thật.

## 1. Điều kiện trước buổi thử

- Kiểm tra DNS `Week2InternalAlbDns` trong Outputs của stack `hotel-foundation`, vùng `us-east-1`. Dùng terminal được phép trong VPC có thể đến ALB nội bộ cổng 8081–8084; đừng mở listener ra Internet, tạo tunnel ngoài phạm vi hoặc truyền mật khẩu/token qua `hotel-alb` HTTP công khai.
- Có sẵn đúng **một khách sạn giả dành riêng cho kiểm thử**, tên bắt đầu bằng `StayViet AWS Smoke `, và một loại phòng riêng còn chỗ. Dùng một đêm cách hôm chạy 3–60 ngày; giữ fixture không có người khác sử dụng cùng lúc để so sánh tồn phòng trước/sau.
- Chỉ dùng hai tài khoản giả đã được xác minh: `aws-smoke-customer-<nhãn>@example.invalid` và `aws-smoke-staff-<nhãn>@example.invalid` (cũng chấp nhận miền `stayviet.test`). Nhân viên phải thuộc đúng khách sạn thử. Không thêm khách sạn, tạo người dùng, khởi tạo dữ liệu hoặc trộn DB trong script. Nếu chưa có sẵn fixture, dừng ở chế độ chỉ đọc.
- Để xác minh thông báo web, kiểm tra Booking revision đang chạy có publisher hoạt động, và Notification đến được SNS/SQS/DynamoDB. Ở mã hiện tại, `STAYVIET_MAINTENANCE_ENABLED=false` ngừng cả publisher lẫn worker bảo trì; đừng bật chung chỉ để kiểm thử nếu có dữ liệu không phải fixture. Hãy xem xét outbox tồn từ trước và chính sách gửi trước khi bật tính năng trong môi trường còn dữ liệu khác.
- SMTP **không phải điều kiện để nhìn thấy bản ghi thông báo web**: Notification lưu dữ liệu lúc nhận việc trước khi thực hiện mail. Với SMTP tắt, việc có thể được nhận lại/SQS DLQ vì chưa gửi xong. Chỉ chạy giai đoạn notification sau khi đồng ý chấp nhận phần dư lại trong hàng đợi cô lập, hoặc khi có hộp thư/capture test không chuyển tiếp. Không xóa/mở cả queue chỉ để sửa một ca test.

## 2. Ca nhanh chỉ đọc

```bash
python3 scripts/smoke-aws-private.py --internal-alb '<Week2InternalAlbDns>'
```

Mặc định kiểm tra bốn health endpoint, Room destinations, và Booking/Notification chặn người dùng ẩn danh. Không đăng nhập, upload hoặc tạo đơn. Script yêu cầu hostname đúng định dạng ALB internal ở `us-east-1`, chỉ kết nối các địa chỉ IPv4 nội bộ của ALB đã phân giải, không theo redirect, không dùng proxy và không in response body mang dữ liệu riêng tư.

### Sau khi nạp fixture danh mục phòng

Xác nhận một lần chạy task seed đã dừng với exit code `0` và CloudWatch chỉ có 13 khách sạn, 12 địa điểm, 26 loại phòng, 41 phòng, 37 liên kết tiện ích và 5 nhãn tiện ích. Nếu chưa đạt, không chạy lại mù: kiểm tra task, schema và bộ đếm trước.

Từ URL ALB công khai, có thể thử **chỉ GET** danh sách điểm đến (12 phần tử), tiện ích (5 phần tử) và truy vấn phòng có địa điểm, ngày đến và ngày đi tương lai. Ví dụ chọn Đà Nẵng và ID khách sạn demo `9101` để xác minh một kết quả còn phòng. Không gửi mật khẩu qua HTTP công khai.

Fixture danh mục demo này chỉ chứng minh tìm phòng; nó **không tự tạo khách sạn/tài khoản cô lập cho thử đặt phòng**. Ca booking yêu cầu khách sạn tên `StayViet AWS Smoke ` kèm customer/staff giả và phạm vi đúng khách sạn, như mục 1. Nếu kiểm thử thông báo, xác minh publisher, SNS/SQS/DynamoDB và chính sách mail trước.

## 3. Một đơn giả có kiểm soát

Chỉ chọn chế độ ghi sau khi có phê duyệt cho đợt thử, đã kiểm tra dữ liệu giả ở trên. Dùng ngày và ID được đối chiếu của fixture (**không sao chép ID local 9101 vào AWS**):

```bash
python3 scripts/smoke-aws-private.py \
  --internal-alb '<Week2InternalAlbDns>' \
  --run-synthetic-booking --expect-web-notifications \
  --hotel-name 'StayViet AWS Smoke <nhãn>' --city '<thành phố>' \
  --hotel-id <id> --room-type <id> --check-in <YYYY-MM-DD> --check-out <YYYY-MM-DD> \
  --customer-email 'aws-smoke-customer-<nhãn>@example.invalid' \
  --staff-email 'aws-smoke-staff-<nhãn>@example.invalid'
```

Hai mật khẩu tài khoản giả được hỏi bằng prompt ẩn. Nếu dùng một task thử riêng đã được phê duyệt và cấu hình **ECS secret injection** cho hai mật khẩu giả, có thể thêm `--fixture-passwords-injected`; khai báo đúng tên `STAYVIET_AWS_SMOKE_CUSTOMER_PASSWORD`, `STAYVIET_AWS_SMOKE_STAFF_PASSWORD` bằng tham chiếu secret, không truyền giá trị thẳng vào task, tham số shell, repo hoặc chat. Không dùng master database password, JWT signing secret, hay reuse tài khoản thật.

Script chọn đúng khách sạn/room type đã xác minh, đăng nhập tài khoản giả, upload một PNG 1 px, giữ đúng một phòng, xác minh khách không được duyệt đơn, dùng đúng staff duyệt, hủy bằng customer rồi đối chiếu tồn phòng trở lại mức ban đầu. Với `--expect-web-notifications`, test còn đợi thông báo xác nhận và hủy cho chính ID đơn. Nếu chỉ cần kiểm tra nghiệp vụ, bỏ cờ này và ghi kết quả thông báo là **chưa kiểm tra**.

Khi lỗi sau lúc đã có ID đúng fixture, script cố hủy đúng đơn giả để trả phòng. Sau ca thử, đơn đã hủy và ảnh giả có thể còn lưu theo vòng đời/policy của hệ thống. Nếu script báo `CLEANUP UNVERIFIED` hoặc chưa có ID, đối chiếu danh sách đơn của chính tài khoản giả trước khi chạy lại; không đổi hàng loạt. Đưa bốn backend về mức task ban đầu sau buổi test và ghi tình trạng; script không scale ECS. Không coi kết quả ALB nội bộ là kiểm thử qua frontend hay HTTPS công khai.

## 4. Email và xác minh bằng chứng

Chỉ thử SMTP ở **ca riêng**, có chủ hộp thư thử nghiệm đồng ý, cấu hình secrets và chống chuyển tiếp phù hợp. Xác minh đúng thư đến hộp thư/capture được chỉ định mà không đăng nội dung nhạy cảm. Thấy hai mục trên API thông báo chỉ chứng minh luồng đến bản ghi web, không chứng minh SQS đã ACK hay SMTP đã được nhận. Không gửi thư OTP hoặc yêu cầu dùng hộp thư thật bằng tool này.

Khi báo cáo, giữ mốc thời gian, ID đơn giả, dòng PASS và tình trạng scale-down; bỏ thông tin đăng nhập, response body, ảnh giấy tờ và token. Xem [báo cáo Tuần 2](./reports/week2-report.md) để phân biệt mốc đã chạy với checklist chưa thực hiện.
