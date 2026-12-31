# Tuần 1 — Thiết kế và hạ tầng nền tảng

**Sinh viên** Phan Ngọc Trung · **MSSV** 24110366 · **Hình thức** Cá nhân

**Nộp báo cáo (UTC+7)** 10/12/2026 14:14

**Khoảng ngày có minh chứng** 08–10/12/2026 · **Môi trường** AWS Academy Learner Lab, `us-east-1`

[Nhật ký 4 tuần](README.md) · [Thư mục minh chứng](../evidence/week1/) · [Báo cáo tuần 1](../reports/week1-report.md)

Tổng 12,5 giờ theo báo cáo tuần 1. Thời lượng từng việc là ước tính hồi cứu. Số mục trong bảng tương ứng với báo cáo tuần này.

| Ngày (Date) | Công việc (Task performed) | Số giờ (Hours) | Dịch vụ và tài nguyên AWS (AWS services / resources) | Minh chứng (Evidence) | Vấn đề và cách xử lý (Problems & how solved) |
|---|---|---:|---|---|---|
| 08/12 | **Mục 1–2** · Rà soát giới hạn Learner Lab, yêu cầu tải, đa AZ, cảnh báo và IaC. Phân tích vai trò, chia hệ thống thành Next.js và bốn backend, xác định dữ liệu và giao tiếp REST, SNS/SQS. | 2 | ECS Fargate, RDS, DynamoDB (thiết kế) | [5edd14d](https://github.com/phanngoctrung2006-art/hotel_booking/commit/5edd14d953c1f17f11cf405f9e1480e7ed1ba2c4) · [0d65246](https://github.com/phanngoctrung2006-art/hotel_booking/commit/0d6524681066c4ef7571f9eb131fd2006854e284) | Tách trách nhiệm quản lý tồn phòng khỏi quản lý đơn đặt. |
| 08/12 | **Mục 4** · Khai báo VPC 10.0.0.0/16, 6 subnet trên hai AZ, định tuyến qua IGW, hai gateway endpoint S3 và DynamoDB cùng 7 nhóm bảo mật. | 3 | CloudFormation, VPC, IGW | [e19875a](https://github.com/phanngoctrung2006-art/hotel_booking/commit/e19875ad84adaec85005444bc2c2d105753be983) · [Subnet](../evidence/week1/Subnets.png) · [Tài nguyên](../evidence/week1/Resources.png) | Subnet ứng dụng riêng chưa có NAT. Ghi nhận giới hạn truy cập Internet để xử lý ở tuần 2. |
| 08–10/12 | **Mục 4** · Cấu hình 5 kho ECR, S3, DB subnet group, ECS cluster và kiểm tra các giá trị xuất của stack, gồm LabRoleArn. | 1,5 | ECS, ECR, S3, LabRole | [Cluster](../evidence/week1/Clusters.png) · [Kho image](../evidence/week1/Repositories.png) · [e19875a](https://github.com/phanngoctrung2006-art/hotel_booking/commit/e19875ad84adaec85005444bc2c2d105753be983) | Sử dụng LabRole có sẵn theo giới hạn Learner Lab. |
| 10/12 | **Mục 5** · Tổ chức thư mục mã nguồn, cấu hình triển khai và tài liệu của dự án. | 0,5 | Cấu trúc dự án local | [d178c87](https://github.com/phanngoctrung2006-art/hotel_booking/commit/d178c87f915d7f05b0242ba3835932466ccf5c06) | Tách phần ứng dụng và tài liệu để thuận tiện triển khai từng dịch vụ. |
| 10/12 | **Mục 3** · Hoàn thiện 19 sơ đồ gồm ca sử dụng, kiến trúc, dữ liệu, 11 luồng tuần tự, mạng và AWS. Đối chiếu lại sơ đồ 02, 11, 12 với CloudFormation rồi xuất PNG. | 3,5 | Kiến trúc ứng dụng và mạng AWS | [fe584d6](https://github.com/phanngoctrung2006-art/hotel_booking/commit/fe584d661ea15904adf019476983add2ebe484a4) · [7e62f34](https://github.com/phanngoctrung2006-art/hotel_booking/commit/7e62f34d8ecdb7ffd615af57c8e71ea0d6350657) | Lưu cả bản chỉnh sửa và bản xem nhanh để theo dõi thay đổi. |
| 08–10/12 | **Mục 4** · Kiểm tra 46 tài nguyên của stack, cập nhật tag cho 28 tài nguyên hỗ trợ gắn nhãn và tổng hợp báo cáo. | 2 | CloudFormation, Project, Owner | [Tag](../evidence/week1/Tags.png) · [5777015](https://github.com/phanngoctrung2006-art/hotel_booking/commit/577701569463a80e9f805a641394bd8aea73f8ba) | Bổ sung Owner=PhanNgocTrung-24110366 và kiểm tra UPDATE_COMPLETE. |
| **Tổng tuần 1** | | **12,5** | | | |

Tổng 12,5 giờ theo báo cáo tuần 1. Các liên kết commit giữ lại phiên bản thiết kế ban đầu, trước lần cập nhật 23 sơ đồ ở tuần 4.

Ảnh [Resources](../evidence/week1/Resources.png) ghi stack được tạo ngày 08/12. Hai commit ngày 10/12 lưu template (`e19875a`, 14:25:25) và minh chứng, báo cáo (`5777015`, 14:52:49) đến sau giờ nộp. Các liên kết này dùng để đối chiếu nội dung. Không tính thêm thời gian lưu Git sau khi nộp vào 12,5 giờ.
