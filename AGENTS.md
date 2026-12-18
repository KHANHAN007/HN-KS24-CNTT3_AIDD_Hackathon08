# Quy ước TutorHub
- Dùng Java 17, Spring Boot 3 và MySQL. Controller nhận JSON, service kiểm tra nghiệp vụ, repository truy vấn. Ghi buổi và lịch sử hoặc điểm trong cùng giao dịch. Kiểm tra lại bằng GET sau khi POST lỗi.
- Đặt tên mã và bảng bằng tiếng Anh. Trả lỗi JSON `{"error":"…"}` với 400 cho đầu vào sai, 404 khi thiếu bản ghi và 409 khi xung đột. Dùng số nguyên VND, nhân bằng long trước khi chia.
- Lấy ngày từ getToday() và /api/health. Lấy ID, giá và hạn mức từ API hoặc MySQL. Chỉ dùng giá trị mẫu trong ca kiểm thử.
- Gọi API qua frontend/src/api. Tải lại dữ liệu sau thao tác ghi. Chạy npm run build và kiểm tra Console khi tải lại.
- Không sửa sample-agent.diff, database/init.sql hay ngày cấu hình. Chỉ nạp SQL vào MySQL thử nghiệm riêng vì script xóa CSDL. Kiểm tra git diff --cached --stat và git ls-files trước commit, loại .env, build, .gradle, dist và node_modules.
