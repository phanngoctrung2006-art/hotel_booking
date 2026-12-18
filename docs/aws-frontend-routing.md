# Frontend StayViet qua cùng miền HTTPS trên AWS

**Chưa triển khai.** [Template đề xuất](../infra/stayviet-https-edge.yaml) có `EnableEdge=false` mặc định. Chỉ tạo tài nguyên sau khi có phê duyệt, xác nhận quyền AWS Academy Learner Lab (đặc biệt **HTTP API VPC Link**) và xem rõ Change Set. Mục tiêu là không rebuild frontend, không chuyển mật khẩu/token qua ALB HTTP công khai và không thay stack nền.

## Vì sao không chỉ sửa biến ECS frontend?

Trình duyệt dùng các đường dẫn tương đối `/api/auth`, `/api/rooms`, `/api/bookings`, `/api/notifications`. Docker frontend sao chép kết quả `next build` và chạy `next start`; các destination trong `frontend/next.config.mjs` được ghi trong `.next/routes-manifest.json` lúc build. Bản image build theo mặc định Docker dùng DNS Compose `user-service`, `room-service`, `booking-service`, `notification-service`; các backend AWS đang dùng ALB nội bộ theo port 8081–8084. Thêm `USER_URL` và các biến tương tự lúc khởi động container không ghi lại các rewrite đã build. Route mới do edge chọn trước khi đi tới Next.js nên không cần sửa image.

Nếu đã có **domain do bạn kiểm soát + chứng chỉ ACM issued ở vùng của ALB**, dùng listener HTTPS trên ALB hiện tại và các rule đã được chuẩn bị trong stack nền: ít tài nguyên hơn. Không dùng tên `*.elb.amazonaws.com` làm domain của chứng chỉ và không đặt cờ `Week2ListenerVerifiedHttps=true` cho listener HTTP. Phương án dưới đây dùng domain HTTPS do AWS cấp, không cần sở hữu domain riêng.

## Thiết kế không có domain riêng

```text
Trình duyệt ── TLS ── https://<api-id>.execute-api.us-east-1.amazonaws.com
        HTTP API $default ── VPC Link ── private ALB HTTP:8080
        /, /_next/*, /photos/*  ── private frontend TG → frontend hiện có
        /api/auth*              ── private User TG
        /api/rooms*             ── private Room TG
        /api/bookings*          ── private Booking TG
        /api/notifications*     ── private Notification TG
```

Path family được so khớp chính xác gốc và các đường con, không phải mọi chuỗi có cùng tiền tố. Rule ưu tiên cao trả 404 cho `/internal`, `/actuator`, và `/api/<family>/internal`; sau bốn route hợp lệ, mọi `/api` còn lại trả 404 thay vì rơi vào Next rewrites cũ. Query string và body vẫn đi theo HTTP proxy; mapping `overwrite:path=$request.path` loại tiền tố stage nếu có. Không bật CORS rộng, không thêm gateway authorizer thay cho Spring Security, không cache API riêng tư. TLS kết thúc tại API Gateway; đoạn HTTP phía sau VPC Link chỉ nằm trong VPC. Không bật route nhạy cảm qua ALB HTTP Internet.

## Trình tự thực hiện sau khi được duyệt

### Preflight và gắn target group thứ hai

Lưu bộ giá trị cho template thành JSON theo dạng map chuỗi (tên parameter trùng template; danh sách subnet phân tách bằng dấu phẩy) hoặc mảng AWS CLI `ParameterKey` / `ParameterValue`. Không đưa mật khẩu/khóa vào file. Có thể để `EnableEdge=false` khi kiểm tra cấu hình.

```bash
python3 scripts/check-aws-edge.py --expected-account <12-digit-Lab-ID> --parameters <edge-parameters.json>
# Chỉ chạy bước sau nếu đã có phiên AWS Lab trên máy được phép và có boto3:
python3 scripts/check-aws-edge.py --verify-current-lab --expected-account <12-digit-Lab-ID> \
  --parameters <edge-parameters.json> --cluster <existing-cluster> --frontend <existing-frontend-service>
```

Ở stack quản lý frontend, sao lưu cấu hình `LoadBalancers` hiện tại. Change Set frontend chỉ **thêm** một mục `TargetGroupArn` từ output private; giữ mục TG công khai và lấy nguyên `ContainerName` / `ContainerPort` từ mục hiện tại. Không thay `TaskDefinition`, `DesiredCount`, networking, hoặc target group công khai. Nếu owner chỉ có ECS manual thì thao tác update phải gửi **cả hai mục**, vì trường LoadBalancers là toàn bộ danh sách, không phải một lệnh thêm. Nếu frontend thuộc CloudFormation, cập nhật đúng stack owner để không tạo drift; không nhận quản lý ECS service đó vào stack edge. Desired count frontend 1 cần rolling headroom cho task thay thế (kiểm tra max percent hiện hữu đạt 200). Sau cập nhật, theo dõi cả hai TG khỏe và đường HTTP công khai cũ vẫn mở trang trước khi thử URL HTTPS. Các service backend còn lại không cần redeploy hay bật sớm: đợi VPC Link `AVAILABLE` và frontend private healthy rồi mới xin bật mỗi backend cần thử, tối đa một task mỗi service.


1. **Preflight chỉ đọc:** Kiểm tra đúng tài khoản Lab/vùng, VPC, private app subnet còn IP và thuộc hai AZ hỗ trợ VPC Link; listener 8080 còn trống. Xác nhận chính xác ALB có scheme `internal`, SG của ALB và frontend task, four TG loại `ip` đã gắn chính ALB đó và đúng port 8081–8084. Không dùng TG của ALB công khai. Xem live listener/rules, danh sách TG hiện tại của frontend và thư mục/stack đang quản lý frontend. Kiểm tra SG không có rule nguồn rộng ở 8080 và chưa có cặp rule frontend↔ALB nội bộ sẽ bị tạo trùng. Kiểm tra API Gateway và khả năng tạo VPC Link được phép trong Lab; không tự thêm IAM hay bẻ quyền nếu bị từ chối.
2. **Tạo và review Change Set riêng:** Cấp chính xác ARNs/SG/subnet vào file edge, đặt `EnableEdge=true` sau duyệt. Dự kiến chỉ có tài nguyên lớp edge mới; không sửa stack nền hoặc ECS service. Xem đổi 3 rule SG hẹp, TG frontend, listener, rule, HTTP API và VPC Link. Không áp dụng thay đổi nếu AWS báo xóa/thay thế tài nguyên có sẵn. Chờ VPC Link `AVAILABLE` và stack mới thành công. URL HTTPS chưa sẵn sàng cho người dùng khi private frontend TG chưa có target.
3. **Gắn frontend sau khi xác minh quyền quản lý:** Thêm ARN từ output `PrivateFrontendTargetGroupArn` làm **target group thứ hai** của frontend đang có (container name/port theo task định nghĩa, giữ nguyên public TG và desired count), trong chính stack/nguồn đang quản lý ECS frontend. Không tự tạo ECS service thứ hai. Kiểm tra ECS dùng deployment controller hỗ trợ nhiều TG và có quyền service-linked role; thay đổi TG sẽ tạo deployment mới. Chờ cả public TG cũ và private TG mới đều Healthy. Nếu bước này không qua, không gửi URL HTTPS như đã hoạt động.
4. **Kiểm thử không có secret:** Từ URL output `HttpsUrl`, chạy script bên dưới. Đối chiếu trang chủ và tài nguyên Next, danh mục Room, GET đặt phòng/thông báo 401 khi ẩn danh, và 404 cho route nội bộ/không biết. User, Booking, Notification phải có task khỏe trong buổi thử nếu muốn xác minh cả bốn route; không mặc định tăng desired count khi chưa duyệt.
5. **Ca chức năng riêng:** Chỉ sau bước 4, dùng tài khoản/fixture giả trên **URL HTTPS mới** để thử login, đặt/hủy, trang quản trị, upload và đọc lại ảnh; bật thử outbox/SMTP theo phạm vi được cho phép. Với Google Sign-In, kiểm tra build có cấu hình client ID, sau đó owner phải thêm origin HTTPS mới trong OAuth nếu được duyệt riêng. Không lấy kết quả anonymous GET làm bằng chứng đăng nhập/Google/SMTP.
6. **Vận hành/rollback:** Ghi trạng thái target groups, trước/sau count, URL thử và mã HTTP không có dữ liệu cá nhân. Sau nghiệm thu, cung cấp URL HTTPS. Xem lại việc redirect các trang truy cập cổng 80 cũ sang HTTPS sau khi xác nhận đường HTTPS không phụ thuộc ALB công khai; tuyệt đối không tạo route auth trên HTTP làm fallback. Nếu rollback, tháo riêng private frontend TG khỏi frontend owner stack trước khi xóa edge stack; giữ public TG cũ, backend TG cũ, dữ liệu và stack nền. Đưa count demo về mức đã thống nhất sau buổi thử.

```bash
python3 scripts/smoke-aws-same-origin.py --origin https://<api-id>.execute-api.us-east-1.amazonaws.com
```

Giới hạn cần thử: [HTTP API quotas](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-quotas.html) có payload tối đa 10 MB và integration timeout tối đa 30s. Spring hiện giới hạn file 5 MB / multipart 6 MB; vẫn thử một upload giả có kích thước gần mức cấu hình, kiểm tra kiểu nội dung, tải về và quyền. Frontend dùng token theo origin trình duyệt nên người đang đăng nhập ở địa chỉ cũ sẽ phải đăng nhập lại ở URL mới.

Tham khảo: [HTTP API private integration và giữ nguyên path](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-develop-integrations-private.html), [ví dụ HTTPS mặc định với ECS](https://docs.aws.amazon.com/apigateway/latest/developerguide/http-api-private-integration.html), [ECS service với nhiều target groups](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/register-multiple-targetgroups.html). Nếu Lab không cho tạo VPC Link, giữ demo tìm phòng ẩn danh hiện tại và chỉ kiểm thử tài khoản giả qua lối truy cập VPC đã được phê duyệt; không hạ về HTTP Internet.
