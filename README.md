# TutorHub · Quản lý buổi học

Xem [phiếu nộp](submission.md), [quy tắc và API](SPEC.md), [quy ước](AGENTS.md) và [kế hoạch](PLAN.md).

## Chạy từ bản clone
Cần JDK 17, MySQL và Node.js 20. Chạy từ thư mục gốc. Trên macOS nếu có nhiều JDK, chọn bằng `export JAVA_HOME=$(/usr/libexec/java_home -v 17)`.

**Cảnh báo:** init.sql xóa toàn bộ tutorhub_db. Chỉ chạy trên máy chủ thử nghiệm khi backend đã dừng. Ví dụ dưới đây dùng MySQL cục bộ cổng 3306.

```sh
cd tutorhub-sessions
cp -n .env.example .env
# Điền DB_URL, DB_USERNAME, DB_PASSWORD trong .env, giữ nguyên TUTORHUB_TODAY.
mysql -h 127.0.0.1 -P 3306 -u root -p < database/init.sql
cd backend
./gradlew bootRun
```

JPA tự thêm bảng session_extensions và cột actual_hours. Tài khoản ứng dụng cần quyền tạo và sửa cấu trúc bảng. Kiểm tra http://localhost:8080/api/health rồi mở terminal thứ hai từ gốc.

```sh
cd tutorhub-sessions/frontend
npm ci
npm run build
npm run dev
```

Mở http://localhost:5173. Báo cáo mặc định tính từ đầu tháng đến ngày hệ thống. Bộ lọc lịch không ảnh hưởng đến báo cáo. Bấm Lịch sử để xem từng lần gia hạn mới. Buổi #7 và #13 trong SQL gốc chỉ có số lần và tổng phí.

## Kiểm thử
Chạy `node tests/check.mjs` tại gốc khi backend vừa khởi động với dữ liệu gốc chưa thao tác. Script gửi 65 yêu cầu HTTP, thay đổi dữ liệu và dừng nếu sai kỳ vọng. Nạp lại mẫu trước mỗi lượt kiểm độc lập.

Từ thư mục `tutorhub-sessions/backend`, chạy `./gradlew test` để kiểm tra độc lập ca gia sư về sớm và tỷ lệ hủy 12,5%. Hai kiểm thử này dùng repository giả lập, không ghi MySQL.
