# Minh chứng tuần 4 · StayViet

[Nhật ký và bảng đối chiếu 17 ảnh kiểm thử](../../worklogs/week4.md) · [Kịch bản k6](../../../load-test/scripts/booking-flow.js) · [Kết quả 1 VU](../../../load-test/results/week4-1vu-1order-20261228-072547.txt) · [Kết quả 3 VU](../../../load-test/results/week4-3vu-3orders-20261228-075442.txt)

## Chi phí và dọn dẹp ngày 31/12/2026

Bốn ảnh dưới đây bổ sung số liệu cho Chương 6 của [báo cáo tổng kết](../../reports/StayViet-24110366-30-trang.docx). Cost Explorer hiển thị số ước tính tại thời điểm chụp.

| Ảnh gốc | Kết quả |
|---|---|
| [Chi phí và tín dụng tháng 12](Screenshot%202026-12-31%20172730.png) | Chi phí sử dụng 13,61 USD, tín dụng −13,61 USD, còn lại 0,00 USD. |
| [Chi phí theo dịch vụ](Screenshot%202026-12-31%20172857.png) | Elastic Load Balancing 8,73 USD, ECS 1,61 USD, RDS 1,34 USD, VPC 0,97 USD. |
| [Quyền quản lý Cost Allocation Tags](Screenshot%202026-12-31%20173156.png) | AWS yêu cầu tài khoản thanh toán quản lý thẻ phân bổ chi phí. Tài khoản Learner Lab không có quyền kích hoạt thẻ. |
| [Hộp thoại Reset Lab](Screenshot%202026-12-31%20173305.png) | Sinh viên xác nhận đã reset môi trường. Ảnh lưu bước hỏi xác nhận trước khi xóa. Bộ ảnh không có trạng thái sau khi hoàn tất. |

Elastic Load Balancing chiếm khoảng 64,1% chi phí sử dụng. Khi giảm số task ECS về 0, bộ cân bằng tải vẫn tồn tại. Vì vậy, khi kết thúc đồ án cần dọn cả hạ tầng ngoài ECS. Do giới hạn quyền quản lý thẻ, số liệu được trình bày theo dịch vụ của tài khoản, chưa tách riêng theo `Project` hay `Owner`.
