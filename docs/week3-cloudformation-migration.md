# Hợp nhất CloudFormation tuần 3

Đối chiếu AWS Learner Lab, `us-east-1`, tài khoản `109149227903`, ngày 23/12/2026. [hotel-foundation.yaml](../hotel-foundation.yaml) chứa các định nghĩa hiện có và các nhóm tài nguyên chờ tiếp nhận quyền quản lý. Những nhóm này mặc định tắt để thao tác Update thông thường không tạo bản sao.

## Kết quả kiểm kê

| Thành phần | Trạng thái thực tế |
|---|---|
| `hotel-foundation` | 77 tài nguyên đang được quản lý, `UPDATE_COMPLETE` |
| `stayviet-https-edge` | 17 tài nguyên, `CREATE_COMPLETE` |
| Stack ECS Console của frontend | 1 ECS Service, `UPDATE_COMPLETE` |
| ECS | 5 service, cùng cluster `hotel-cluster`, mỗi service đã bật Availability Zone rebalancing |
| ALB | 1 internal ALB, 5 target group đã liên kết, không có target group frontend cũ |
| RDS | `hotel-mysql`, private, MySQL 8.4.13, 20 GiB, dữ liệu đã tồn tại |
| DynamoDB | `hotel-notifications`, `PAY_PER_REQUEST`, khóa `user` và `event` |
| ECR | 5 repository immutable |
| SNS/SQS | Topic nghiệp vụ, queue chính, DLQ, topic `hotel-monitoring-alerts` và 1 đăng ký email đã xác nhận |
| CloudWatch | 10 alarm, đều tắt alarm actions theo cấu hình hiện tại |
| API Gateway | API `cl72c30e22`, sử dụng VPC Link và internal ALB |
| Secrets Manager | Secret dùng chung MySQL, secret ký JWT/internal, secret master do RDS quản lý |

SNS từ chối đọc thuộc tính và subscription của topic `RedshiftSNS` ngoài phạm vi StayViet. Hai topic của dự án đọc thành công. Không lấy giá trị các secret. Bốn service backend đang dùng revision mới có image `latest`, được giữ bằng ARN revision hiện có. Các task definition cũ vốn thuộc stack vẫn được giữ nguyên. Notification có cấu hình SMTP hiện tại trong revision đã đăng ký, template không sao chép giá trị mật khẩu đó.

## Update thông thường trước khi hợp nhất quyền quản lý

1. Với Update thông thường chỉ thay đổi ECS và cấu hình hạ tầng, đặt cả năm application service về zero rồi dừng tạm RDS. Từ AWS CloudShell với script trong repo:

   ```bash
   python3 scripts/foundation-scale-to-zero.py
   python3 scripts/foundation-scale-to-zero.py --apply
   ```

   Lệnh đầu chỉ kiểm kê. Lệnh sau dừng đúng năm ECS Service đã xác minh, đợi DesiredCount, RunningCount và PendingCount đều về 0, rồi yêu cầu RDS dừng tạm `hotel-mysql` và xác nhận trạng thái `stopped`. Có thể chạy lại an toàn nếu RDS đang dừng hoặc đã dừng. ALB, DynamoDB, API Gateway, SNS/SQS, ECR và S3 được giữ lại. RDS tự khởi động sau tối đa 7 ngày và vẫn tính phí lưu trữ, bản sao lưu trong thời gian dừng. Khi change set cần thao tác trên chính RDS, khởi động database trước nếu AWS yêu cầu trạng thái `available`, sau đó chạy script lại khi hoàn tất. Khởi động lại RDS trước khi tăng số task backend. CloudFormation có thể giữ nguyên DesiredCount đã khai báo khi tài nguyên bị thay đổi bên ngoài stack, vì vậy bước này cũng xử lý trường hợp một Update không có thay đổi.

2. Vào CloudFormation, chọn stack `hotel-foundation`, chọn **Create change set for current stack** và upload template. Giữ nguyên các tham số tuần 1/2 đã dùng trên stack; bốn tham số `Week2*Count` chỉ chấp nhận `0`. Các tham số ARN task definition mới có giá trị mặc định là revision thực tế đã kiểm kê.
3. Giữ tất cả `Week3Import*` là `false` ở lần Update này. Sau khi một nhóm đã được import thành công, giữ giá trị `true` cho nhóm đó trong các lần Update sau.
4. Kiểm tra change set. Với trạng thái hiện tại, phép kiểm đối chiếu điều kiện template offline cho ra đúng 77 logical ID đang được quản lý, không thêm hoặc bớt logical ID. Chỉ các định nghĩa ECS Service backend thay đổi. Xác nhận change set thực tế không chứa `Add`, `Remove` hay `Replacement` trước khi Execute.

## Tiếp nhận tài nguyên hiện có

Thực hiện riêng theo từng nhóm bằng **Resource Import** hoặc **Stack Refactoring**. Trong thao tác Update thường, bật một nhóm import chưa hoàn thành có thể yêu cầu AWS tạo thêm tài nguyên. Vì vậy chỉ bật nhóm đó trong thao tác tiếp nhận đã xác định đúng physical ID. Các tài nguyên tiếp nhận đều có `DeletionPolicy: Retain` và `UpdateReplacePolicy: Retain`.

| Tham số | Nhóm resource trong template | Quyền quản lý hiện tại |
|---|---|---|
| `Week3ImportData` | `Week3ExistingRds`, `Week3ExistingDynamoTable`, `Week3ExistingSigningSecret`, `Week3ExistingSharedDbSecret` | Tạo thủ công |
| `Week3ImportMonitoring` | `Week3MonitoringTopic`, `Week3MonitoringSubscription`, 10 resource `Week3Alarm*` | Tạo thủ công |
| `Week3ImportEdge` | 17 resource `Week3Edge*` | Stack `stayviet-https-edge` |
| `Week3ImportFrontendTask` | `Week3FrontendTask`, `Week3FrontendLogGroup` | Tạo thủ công |
| `Week3ImportFrontendService` | `Week3FrontendService` | Stack `ECS-Console-V2-Service-hotel-frontend-hotel-cluster-01e959b4` |

### Resource Import đối với tài nguyên tạo thủ công

- Chọn thao tác import vào stack hiện có. Xác định resource bằng tên/ARN/ID hiện có theo trình wizard CloudFormation, giữ nguyên tên RDS `hotel-mysql`, DynamoDB `hotel-notifications`, topic `hotel-monitoring-alerts`, các tên alarm và các secret đã liệt kê.
- Với subscription, điền chính xác địa chỉ email đã xác nhận vào tham số `Week3MonitoringEmail` trong Console. Giá trị không được ghi vào repo.
- Trước khi import RDS, DynamoDB và SNS, kiểm tra bổ sung tags, TTL, PITR và cấu hình policy trên Console để bảo đảm các thuộc tính chưa được liệt kê trong lần kiểm kê không bị thay đổi. Secret master do RDS sở hữu và các phiên bản secret hiện tại vẫn được duy trì.
- Tạo change set loại `IMPORT`, kiểm tra các resource mới có thao tác `Import` đúng physical ID; sau đó kiểm tra drift. Import được thực hiện theo nhóm, không kết hợp với cập nhật hoặc xóa tài nguyên đang được quản lý.

### Các tài nguyên đang thuộc stack khác

17 resource `Week3Edge*` giữ cấu hình routing, security group, target group, API Gateway, VPC Link và tên vật lý đã kiểm kê. `Week3FrontendService` sử dụng đúng service `hotel-frontend`, target group hiện tại và task definition đã đăng ký, DesiredCount `0`.

AWS chỉ cho phép resource thuộc một stack tại một thời điểm. Trước khi chuyển, cần tạo preview Stack Refactoring, kiểm tra resource type, điều kiện và phụ thuộc giữa các stack. Nếu Learner Lab không hỗ trợ refactoring, chỉ sử dụng phương án Retain và Resource Import khi đã kiểm chứng toàn bộ resource trong nhóm có thể import và được phép thực hiện. Không xóa stack nguồn hoặc bỏ tài nguyên khỏi stack nguồn trước khi xác minh kế hoạch chuyển giao. Sau mỗi nhóm, kiểm tra API ID, listener ARN, target group ARN và ECS service ARN vẫn giữ nguyên.

Hiện template đã được chuẩn bị trên nhánh hạ tầng. Các thao tác import, chuyển quyền quản lý, tạo change set và thực thi chưa được thực hiện. Cần kiểm chứng trực tiếp preview AWS trước khi áp dụng. Khi toàn bộ nhóm đã được tiếp nhận, template duy nhất quản lý các tài nguyên lõi và monitoring của StayViet, sử dụng các IAM role của Learner Lab và các revision task definition có sẵn.
