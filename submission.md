# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 08
- **Họ và tên:** Đặng Khánh An
- **Lớp:** HN_KS24_CNTT3
- **Link repository GitHub:** [HN-KS24-CNTT3_AIDD_Hackathon08](https://github.com/KHANHAN007/HN-KS24-CNTT3_AIDD_Hackathon08)
- **Hệ điều hành:** macOS
- **Phiên bản Java, Node.js:** Microsoft OpenJDK 17.0.18, Node.js 20.20.2

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

- [AGENTS.md](AGENTS.md) quy định cấu trúc mã, xử lý lỗi và kiểm tra Git.
- [SPEC.md](SPEC.md) mục “Gia sư về sớm” trình bày cách phân bổ tiền theo giờ thực dạy trước khi đổi điểm.
- [PLAN.md](PLAN.md) chia công việc thành sáu bước. Ba tài liệu được lưu trước khi sửa ứng dụng trong lịch sử phát triển gốc. Trong kho bàn giao, các tệp này nằm ở commit `2863c19`.
- Công cụ thực hiện là Codex. Kiểm tra bằng Gradle Wrapper, MySQL 9.6, Node.js và Chrome qua Playwright.

Chạy theo [README](README.md) với init.sql gốc trên MySQL thử nghiệm. Tại thư mục gốc chạy `node tests/check.mjs`. Dưới đây là 54 yêu cầu đầu tiên theo thứ tự chạy, tiếp theo là 11 yêu cầu bổ sung. Mỗi dòng ghi phương thức, đường dẫn, JSON nếu có, mã HTTP và phản hồi đã lược bớt thông tin gia sư, học viên. Danh sách chỉ in ID theo thứ tự API.

## 2. Bằng chứng chạy thật – mục 4.1 (Thứ tự danh sách, lọc theo học viên, xác nhận buổi)

Ngày 23/12 có #1 và #3 lúc 09:00 trước #2 lúc 18:00. Khi lọc PENDING còn #3 trước #2.

~~~text
GET /api/sessions  → 200 {"ids":[20,18,7,8,5,9,21,4,6,1,3,2,10,11,22,19,12,13,14,15,16,17]}
GET /api/sessions?status=PENDING  → 200 {"ids":[20,18,7,21,4,3,2,19]}
GET /api/sessions?studentId=3  → 200 {"ids":[7,3,11,19,15]}
GET /api/sessions?studentId=3&status=PENDING  → 200 {"ids":[7,3,19]}
GET /api/sessions?studentId=0  → 400 {"error":"studentId phải là số nguyên dương"}
GET /api/sessions?studentId=x  → 400 {"error":"studentId phải là số nguyên dương"}
GET /api/sessions?studentId=1.5  → 400 {"error":"studentId phải là số nguyên dương"}
GET /api/sessions?studentId=  → 400 {"error":"studentId phải là số nguyên dương"}
GET /api/sessions?studentId=999  → 404 {"error":"Không tìm thấy học viên"}
POST /api/sessions/3/confirm {} → 200 {"session":{"id":3,"sessionDate":"2026-12-23","startTime":"09:00","hours":1,"price":250000,"status":"CONFIRMED","extensionCount":0,"extensionFee":0,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"10:00"}}
POST /api/sessions/3/confirm {} → 409 {"error":"Buổi phải ở trạng thái chờ xác nhận"}
POST /api/sessions/19/confirm {} → 409 {"error":"Đã qua ngày học"}
POST /api/sessions/9/confirm {} → 409 {"error":"Buổi phải ở trạng thái chờ xác nhận"}
POST /api/sessions/999/confirm {} → 404 {"error":"Không tìm thấy buổi học"}
~~~

## 3. Bằng chứng chạy thật – mục 4.2 (Thêm giờ và lịch sử)

Buổi #4 thêm 2 giờ trước 18h. Buổi #8 thêm từ 17h đến 19h rồi đến 21h. Lúc này học viên 4 đã đủ 10 giờ trong tuần nên lần tiếp theo trên #4 bị từ chối.

~~~text
POST /api/sessions/4/extend {"extraHours":0} → 400 {"error":"Chỉ được thêm 1 hoặc 2 giờ"}
POST /api/sessions/4/extend {"extraHours":3} → 400 {"error":"Chỉ được thêm 1 hoặc 2 giờ"}
POST /api/sessions/4/extend {"extraHours":1.5} → 400 {"error":"extraHours phải là số nguyên"}
POST /api/sessions/4/extend {"extraHours":"a"} → 400 {"error":"extraHours phải là số nguyên"}
POST /api/sessions/4/extend {} → 400 {"error":"Chỉ được thêm 1 hoặc 2 giờ"}
POST /api/sessions/5/extend {"extraHours":1} → 409 {"error":"Vượt hạn mức giờ trong tuần"}
POST /api/sessions/7/extend {"extraHours":1} → 409 {"error":"Đã thêm giờ hai lần"}
POST /api/sessions/20/extend {"extraHours":1} → 409 {"error":"Vượt giờ đóng cửa 21:00"}
POST /api/sessions/9/extend {"extraHours":1} → 409 {"error":"Buổi đã kết thúc hoặc bị hủy"}
POST /api/sessions/19/extend {"extraHours":1} → 409 {"error":"Đã qua ngày học"}
POST /api/sessions/11/extend {"extraHours":1} → 409 {"error":"Buổi đã kết thúc hoặc bị hủy"}
POST /api/sessions/999/extend {"extraHours":1} → 404 {"error":"Không tìm thấy buổi học"}
POST /api/sessions/4/extend {"extraHours":2} → 200 {"fee":320000,"session":{"id":4,"sessionDate":"2026-12-24","startTime":"14:00","hours":4,"price":320000,"status":"PENDING","extensionCount":1,"extensionFee":320000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"18:00"},"history":[{"id":1,"sessionId":4,"oldEndTime":"16:00","newEndTime":"18:00","extraHours":2,"fee":320000,"createdDate":"2026-12-23"}]}
POST /api/sessions/8/extend {"extraHours":2} → 200 {"fee":450000,"session":{"id":8,"sessionDate":"2026-12-27","startTime":"15:00","hours":4,"price":360000,"status":"CONFIRMED","extensionCount":1,"extensionFee":450000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"19:00"},"history":[{"id":2,"sessionId":8,"oldEndTime":"17:00","newEndTime":"19:00","extraHours":2,"fee":450000,"createdDate":"2026-12-23"}]}
POST /api/sessions/8/extend {"extraHours":2} → 200 {"fee":540000,"session":{"id":8,"sessionDate":"2026-12-27","startTime":"15:00","hours":6,"price":360000,"status":"CONFIRMED","extensionCount":2,"extensionFee":990000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"21:00"},"history":[{"id":2,"sessionId":8,"oldEndTime":"17:00","newEndTime":"19:00","extraHours":2,"fee":450000,"createdDate":"2026-12-23"},{"id":3,"sessionId":8,"oldEndTime":"19:00","newEndTime":"21:00","extraHours":2,"fee":540000,"createdDate":"2026-12-23"}]}
POST /api/sessions/4/extend {"extraHours":1} → 409 {"error":"Vượt hạn mức giờ trong tuần"}
POST /api/sessions/6/extend {"extraHours":1} → 200 {"fee":330000,"session":{"id":6,"sessionDate":"2026-12-24","startTime":"19:00","hours":2,"price":220000,"status":"CONFIRMED","extensionCount":1,"extensionFee":330000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"21:00"},"history":[{"id":4,"sessionId":6,"oldEndTime":"20:00","newEndTime":"21:00","extraHours":1,"fee":330000,"createdDate":"2026-12-23"}]}
GET /api/sessions/8  → 200 {"session":{"id":8,"sessionDate":"2026-12-27","startTime":"15:00","hours":6,"price":360000,"status":"CONFIRMED","extensionCount":2,"extensionFee":990000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"21:00"},"history":[{"id":2,"sessionId":8,"oldEndTime":"17:00","newEndTime":"19:00","extraHours":2,"fee":450000,"createdDate":"2026-12-23"},{"id":3,"sessionId":8,"oldEndTime":"19:00","newEndTime":"21:00","extraHours":2,"fee":540000,"createdDate":"2026-12-23"}]}
~~~

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn thành buổi, điểm thưởng và báo cáo)

Buổi #1 dùng đúng trần sau khi giảm còn 1 giờ. Buổi #3 không dùng điểm. Báo cáo ngày 22/12 vẫn ghi nhận #10 dù hoàn thành ngày 23/12.

~~~text
POST /api/sessions/10/complete {"pointsUsed":-1} → 400 {"error":"Điểm dùng không được âm"}
POST /api/sessions/10/complete {"pointsUsed":1.5} → 400 {"error":"pointsUsed phải là số nguyên"}
POST /api/sessions/10/complete {"pointsUsed":"x"} → 400 {"error":"pointsUsed phải là số nguyên"}
POST /api/sessions/10/complete {"pointsUsed":41} → 409 {"error":"Học viên không đủ điểm"}
POST /api/sessions/10/complete {"pointsUsed":40} → 200 {"studentPoints":46,"session":{"id":10,"sessionDate":"2026-12-22","startTime":"18:00","hours":2,"price":500000,"status":"COMPLETED","extensionCount":0,"extensionFee":0,"pointsUsed":40,"paidAmount":460000,"pointsEarned":46,"completedDate":"2026-12-23","actualHours":2,"endTime":"20:00"}}
POST /api/sessions/1/complete {"pointsUsed":121} → 409 {"error":"Vượt trần 30%"}
POST /api/sessions/1/complete {"pointsUsed":0,"actualHours":3} → 400 {"error":"Số giờ thực dạy ngoài lịch"}
POST /api/sessions/1/complete {"pointsUsed":60,"actualHours":1} → 200 {"studentPoints":74,"session":{"id":1,"sessionDate":"2026-12-23","startTime":"09:00","hours":2,"price":400000,"status":"COMPLETED","extensionCount":0,"extensionFee":0,"pointsUsed":60,"paidAmount":140000,"pointsEarned":14,"completedDate":"2026-12-23","actualHours":1,"endTime":"11:00"}}
POST /api/sessions/3/complete {} → 200 {"studentPoints":25,"session":{"id":3,"sessionDate":"2026-12-23","startTime":"09:00","hours":1,"price":250000,"status":"COMPLETED","extensionCount":0,"extensionFee":0,"pointsUsed":0,"paidAmount":250000,"pointsEarned":25,"completedDate":"2026-12-23","actualHours":1,"endTime":"10:00"}}
POST /api/sessions/3/complete {"pointsUsed":0} → 409 {"error":"Chỉ hoàn thành buổi đã xác nhận"}
POST /api/sessions/2/complete {"pointsUsed":0} → 409 {"error":"Chỉ hoàn thành buổi đã xác nhận"}
POST /api/sessions/5/complete {"pointsUsed":0} → 409 {"error":"Chưa đến ngày học"}
POST /api/sessions/999/complete {"pointsUsed":0} → 404 {"error":"Không tìm thấy buổi học"}
POST /api/sessions/3/extend {"extraHours":1} → 409 {"error":"Buổi đã kết thúc hoặc bị hủy"}
POST /api/sessions/3/confirm {} → 409 {"error":"Buổi phải ở trạng thái chờ xác nhận"}
GET /api/sessions/report?from=2026-12-21&to=2026-12-27  → 200 {"revenue":1450000,"cancellationRate":17,"completed":5,"cancelled":1}
GET /api/sessions/report?from=2026-12-22&to=2026-12-22  → 200 {"revenue":460000,"cancellationRate":0,"completed":1,"cancelled":0}
GET /api/sessions/report?from=2026-12-24&to=2026-12-24  → 200 {"revenue":0,"cancellationRate":0,"completed":0,"cancelled":0}
GET /api/sessions/report?to=2026-12-23&from=  → 400 {"error":"from must be a valid YYYY-MM-DD date"}
GET /api/sessions/report?to=2026-12-23&from=2026-02-30  → 400 {"error":"from is not a valid calendar date"}
GET /api/sessions/report?to=2026-12-23&from=2026-12-31  → 400 {"error":"Khoảng ngày bị đảo"}
GET /api/sessions/report  → 400 {"error":"from must be a valid YYYY-MM-DD date"}
~~~

### Kiểm tra bổ sung

Chạy lại `SERVER_PORT=18080 node tests/check.mjs` trên schema thử nghiệm riêng với cùng dữ liệu mẫu. Cả 65 yêu cầu đạt, bao gồm kiểm tra cấu trúc JSON lỗi. Dưới đây là 11 yêu cầu cuối. Buổi #23 trong lượt này được tạo riêng với ngày học 04/01/2027.

~~~text
POST /api/sessions/abc/confirm {} → 400 {"error":"Mã buổi học phải là số nguyên"}
POST /api/sessions {"studentId":4,"tutorId":2,"sessionDate":"2027-01-04","startTime":"14:00","hours":1.5} → 400 {"error":"Invalid JSON payload"}
POST /api/sessions {"studentId":4,"tutorId":2,"sessionDate":"2027-01-04","startTime":"14:00","hours":2} → 201 {"session":{"id":23,"sessionDate":"2027-01-04","startTime":"14:00","hours":2,"price":320000,"status":"PENDING","extensionCount":0,"extensionFee":0,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"16:00"}}
POST /api/sessions {"studentId":3,"tutorId":2,"sessionDate":"2027-01-04","startTime":"14:00","hours":2} → 409 {"error":"Tutor already has a session on this date"}
POST /api/sessions {"studentId":4,"tutorId":3,"sessionDate":"2027-01-04","startTime":"14:00","hours":2} → 409 {"error":"Student already has a session on this date"}
POST /api/sessions/23/confirm {} → 200 {"session":{"id":23,"sessionDate":"2027-01-04","startTime":"14:00","hours":2,"price":320000,"status":"CONFIRMED","extensionCount":0,"extensionFee":0,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"16:00"}}
POST /api/sessions/23/extend {"extraHours":2} → 200 {"session":{"id":23,"sessionDate":"2027-01-04","startTime":"14:00","hours":4,"price":320000,"status":"CONFIRMED","extensionCount":1,"extensionFee":320000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"18:00"},"history":[{"id":5,"sessionId":23,"oldEndTime":"16:00","newEndTime":"18:00","extraHours":2,"fee":320000,"createdDate":"2026-12-23"}],"fee":320000}
POST /api/sessions/23/extend {"extraHours":1} → 200 {"session":{"id":23,"sessionDate":"2027-01-04","startTime":"14:00","hours":5,"price":320000,"status":"CONFIRMED","extensionCount":2,"extensionFee":560000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"19:00"},"history":[{"id":5,"sessionId":23,"oldEndTime":"16:00","newEndTime":"18:00","extraHours":2,"fee":320000,"createdDate":"2026-12-23"},{"id":6,"sessionId":23,"oldEndTime":"18:00","newEndTime":"19:00","extraHours":1,"fee":240000,"createdDate":"2026-12-23"}],"fee":240000}
POST /api/sessions/23/extend {"extraHours":1} → 409 {"error":"Đã thêm giờ hai lần"}
GET /api/sessions/23  → 200 {"session":{"id":23,"sessionDate":"2027-01-04","startTime":"14:00","hours":5,"price":320000,"status":"CONFIRMED","extensionCount":2,"extensionFee":560000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"19:00"},"history":[{"id":5,"sessionId":23,"oldEndTime":"16:00","newEndTime":"18:00","extraHours":2,"fee":320000,"createdDate":"2026-12-23"},{"id":6,"sessionId":23,"oldEndTime":"18:00","newEndTime":"19:00","extraHours":1,"fee":240000,"createdDate":"2026-12-23"}]}
GET /api/sessions/10  → 200 {"session":{"id":10,"sessionDate":"2026-12-22","startTime":"18:00","hours":2,"price":500000,"status":"COMPLETED","extensionCount":0,"extensionFee":0,"pointsUsed":40,"paidAmount":460000,"pointsEarned":46,"completedDate":"2026-12-23","actualHours":2,"endTime":"20:00"},"history":[]}
~~~

Trong backend, `./gradlew test` chạy SessionServiceTest với 2 ca, 0 bỏ qua, 0 lỗi, 0 thất bại. Ca gia sư dạy 1/2 giờ của buổi giá 400.000 đồng, không dùng điểm, thu 200.000 và cộng 20 điểm. Ca báo cáo có 7 buổi hoàn thành, 1 hủy và 1 chờ xác nhận cho tỷ lệ hủy 13%.

### Đối chiếu MySQL sau 54 yêu cầu đầu ở lượt gốc

~~~sql
SELECT * FROM session_extensions;
SELECT status, COUNT(*), SUM(paid_amount) FROM sessions
WHERE session_date BETWEEN '2026-12-21' AND '2026-12-27' GROUP BY status;
~~~

~~~text
id	created_date	extra_hours	fee	new_end_time	old_end_time	session_id
1	2026-12-23	2	320000	18:00:00.000000	16:00:00.000000	4
2	2026-12-23	2	450000	19:00:00.000000	17:00:00.000000	8
3	2026-12-23	2	540000	21:00:00.000000	19:00:00.000000	8
4	2026-12-23	1	330000	21:00:00.000000	20:00:00.000000	6
status	count(*)	sum(paid_amount)
COMPLETED	5	1450000
PENDING	3	0
CONFIRMED	3	0
CANCELLED	1	0
~~~

### Kiểm tra giao diện độc lập

Sau khi nạp lại mẫu, đặt buổi ngày 23/12/2026 lúc 08h, gia sư 2, học viên 4, một giờ. Lọc học viên 4 và PENDING, xác nhận #23, thêm một giờ, hoàn thành với 96 điểm. Tải lại trang, xem lịch sử và chọn báo cáo riêng ngày 23/12. Kết quả Chrome sau khi sửa lỗi tải favicon:

~~~text
Lọc [ '#20', '#4', '#23' ]
#23	23/12/2026
08:00 – 10:00
	Pham Quoc Khanh
226 điểm
	Tran Bao Ngoc
MATH
	224.000 ₫
2h · −96 / +22 điểm
	Đã học xong	Lịch sử
Lịch sử #23
×

Pham Quoc Khanh · 23/12/2026 · 08:00–10:00

1 lần thêm · 160.000 ₫

23/12/2026 · 09:00 → 10:00 (+1 giờ) · 160.000 ₫
Hoàn thành
1
Đã hủy
0
Tỷ lệ hủy
0%
Doanh thu
224.000 ₫
Console/page errors []
~~~

Kiểm tra trùng lịch ở lượt giao diện đầu tiên sau khi đã đặt #23. POST /api/sessions với `{"tutorId":2,"studentId":1,"sessionDate":"2026-12-23","startTime":"12:00","hours":1}` trả 409 `{"error":"Tutor already has a session on this date"}`.

### Ảnh kiểm tra trên Chrome

**Hình 1.** Tổng quan trước khi đặt buổi mới. Lịch có 22 buổi, báo cáo từ 01 đến 23/12 ghi nhận 2.470.000 đồng.

![Tổng quan trước khi đặt buổi mới. Lịch có 22 buổi, báo cáo từ 01 đến 23/12 ghi nhận 2.470.000 đồng.](screenshots/01-overview.png)

**Hình 2.** Lọc theo Pham Quoc Khanh và trạng thái chờ xác nhận. Kết quả gồm #20, #4 và #23.

![Lọc theo Pham Quoc Khanh và trạng thái chờ xác nhận. Kết quả gồm #20, #4 và #23.](screenshots/02-filter.png)

**Hình 3.** Sau khi xác nhận, buổi #23 xuất hiện trong danh sách đã xác nhận của học viên.

![Sau khi xác nhận, buổi #23 xuất hiện trong danh sách đã xác nhận của học viên.](screenshots/03-confirmed.png)

**Hình 4.** Buổi #23 sau khi thêm một giờ có tổng phí 320.000 đồng. Dùng tối đa 96 điểm, học viên trả 224.000 đồng và nhận thêm 22 điểm.

![Buổi #23 sau khi thêm một giờ có tổng phí 320.000 đồng. Dùng tối đa 96 điểm, học viên trả 224.000 đồng và nhận thêm 22 điểm.](screenshots/04-payment.png)

**Hình 5.** Sau khi tải lại trang, lịch sử #23 vẫn ghi nhận giờ kết thúc đổi từ 09:00 sang 10:00 với phí 160.000 đồng.

![Sau khi tải lại trang, lịch sử #23 vẫn ghi nhận giờ kết thúc đổi từ 09:00 sang 10:00 với phí 160.000 đồng.](screenshots/05-history.png)

**Hình 6.** Báo cáo ngày 23/12 ghi nhận một buổi hoàn thành, không có buổi hủy và doanh thu 224.000 đồng. Bộ lọc bên dưới áp dụng riêng cho lịch học.

![Báo cáo ngày 23/12 ghi nhận một buổi hoàn thành, không có buổi hủy và doanh thu 224.000 đồng. Bộ lọc bên dưới áp dụng riêng cho lịch học.](screenshots/06-report.png)

**Hình 7.** Buổi #5 bị từ chối khi thêm một giờ vì học viên đã dùng đủ 6 giờ trong tuần. API trả HTTP 409.

![Buổi #5 bị từ chối khi thêm một giờ vì học viên đã dùng đủ 6 giờ trong tuần. API trả HTTP 409.](screenshots/07-weekly-limit.png)

### Kiểm tra thêm với dữ liệu khác

Sau lượt giao diện, bổ sung gia sư 81 giá 167.200 đồng/giờ, học viên 91 có 500 điểm và hạn mức 4 giờ. Cùng cặp này có một buổi hủy 2 giờ ngày 21/12 và #25 chờ xác nhận ngày 23/12 từ 15h đến 17h. POST lần lượt dưới /api/sessions/. Buổi hủy không chiếm hạn mức. Tổng 752.400 đồng cho phép 225 điểm.

~~~text
25/extend { extraHours: 2 } 200 {"history":[{"id":2,"sessionId":25,"oldEndTime":"17:00","newEndTime":"19:00","extraHours":2,"fee":418000,"createdDate":"2026-12-23"}],"session":{"id":25,"tutor":{"id":81,"name":"Mai","subject":"MATH","hourlyRate":167200},"student":{"id":91,"name":"Lan","weeklyHourLimit":4,"points":500},"sessionDate":"2026-12-23","startTime":"15:00","hours":4,"price":334400,"status":"PENDING","extensionCount":1,"extensionFee":418000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"19:00"},"fee":418000}
25/confirm {} 200 {"session":{"id":25,"tutor":{"id":81,"name":"Mai","subject":"MATH","hourlyRate":167200},"student":{"id":91,"name":"Lan","weeklyHourLimit":4,"points":500},"sessionDate":"2026-12-23","startTime":"15:00","hours":4,"price":334400,"status":"CONFIRMED","extensionCount":1,"extensionFee":418000,"pointsUsed":0,"paidAmount":0,"pointsEarned":0,"completedDate":null,"actualHours":null,"endTime":"19:00"}}
25/complete { pointsUsed: 226 } 409 {"error":"Vượt trần 30%"}
25/complete { pointsUsed: 225 } 200 {"session":{"id":25,"tutor":{"id":81,"name":"Mai","subject":"MATH","hourlyRate":167200},"student":{"id":91,"name":"Lan","weeklyHourLimit":4,"points":327},"sessionDate":"2026-12-23","startTime":"15:00","hours":4,"price":334400,"status":"COMPLETED","extensionCount":1,"extensionFee":418000,"pointsUsed":225,"paidAmount":527400,"pointsEarned":52,"completedDate":"2026-12-23","actualHours":4,"endTime":"19:00"},"studentPoints":327}
~~~

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi trong sample-agent.diff | Hậu quả trên dữ liệu mẫu | Cách sửa |
|---|---|---|---|
| 1 | Dòng 224, `hourlyRate * (ratePercentFor(hourStart) / 100)` | Chia nguyên 150/100 còn 1. #8 thêm 17–19h chỉ thu 360.000 thay vì 450.000, thiếu 90.000. | Nhân trước khi chia cho từng giờ bằng `(long) hourlyRate * ratePercentFor(hourStart) / 100`. |
| 2 | Dòng 293, `session.setStatus(SessionStatus.CONFIRMED)` chỉ sau kiểm tra ngày | #9 đã hủy ngày 25/12 vẫn bị chuyển thành đã xác nhận. Lịch và hạn mức của học viên 1 bị tính thêm 2 giờ. | Kiểm tra `session.getStatus() != SessionStatus.PENDING` và trả 409 trước khi ghi. Vẫn chặn ngày quá khứ. |
| 3 | Dòng 315, `if (!newEndTime.isBefore(CLOSING_TIME))` | #6 kết thúc 20h thêm 1 giờ đạt đúng 21h và 8/8 giờ tuần nhưng bị trả 409, mất khoản phí 330.000. | Chỉ từ chối khi `newEndTime.isAfter(CLOSING_TIME)`. |

## 6. Git, phạm vi sửa và build (mục 4.5)

Kho bàn giao được chia lại theo từng phần từ mã đã hoàn thiện. Nhật ký và thống kê dưới đây được lấy tại `dc5dc9d`, trước khi commit phiếu nộp và bảy ảnh giao diện. Thời gian commit phản ánh thời điểm đóng gói từng phần.

~~~text
$ git log --oneline
dc5dc9d Bổ sung kiểm thử nghiệp vụ, kiểm tra dữ liệu đầu vào và hướng dẫn chạy dự án
3cf5af6 Hoàn thiện giao diện React, tích hợp API quản lý buổi học và báo cáo
4f2dfec Hoàn thành buổi học, xử lý điểm thưởng, tính tiền thực trả và báo cáo doanh thu
8a8e043 Thêm chức năng gia hạn buổi học, tính phí theo khung giờ và lưu lịch sử MySQL
3dd39d9 Sửa thứ tự danh sách, lọc theo học viên và xác nhận buổi học
2863c19 Thêm quy ước dự án, đặc tả nghiệp vụ và kế hoạch triển khai
bd03c8c Nhập starter-kit TutorHub nguyên bản

$ git diff --stat bd03c8c HEAD
AGENTS.md                                          |   6 +
 PLAN.md                                            |   7 +
 README.md                                          |  33 ++
 SPEC.md                                            |  17 +
 tests/check.mjs                                    | 155 ++++++
 .../com/tutorhub/controller/SessionController.java |  42 +-
 .../tutorhub/exception/GlobalExceptionHandler.java |   6 +
 .../main/java/com/tutorhub/model/Extension.java    |  33 ++
 .../java/com/tutorhub/model/TutoringSession.java   |   5 +
 .../tutorhub/repository/ExtensionRepository.java   |   9 +
 .../repository/TutoringSessionRepository.java      |  10 +-
 .../java/com/tutorhub/service/SessionService.java  | 125 ++++-
 .../src/main/resources/application.properties      |   1 +
 .../com/tutorhub/service/SessionServiceTest.java   |  64 +++
 tutorhub-sessions/frontend/index.html              |   1 +
 tutorhub-sessions/frontend/src/App.jsx             | 594 ++++++++++++++++-----
 tutorhub-sessions/frontend/src/api/sessionsApi.js  |  17 +-
 tutorhub-sessions/frontend/src/styles.css          | 249 +++++++--
 18 files changed, 1202 insertions(+), 172 deletions(-)

$ git status
On branch main
Changes not staged for commit:
  (use "git add <file>..." to update what will be committed)
  (use "git restore <file>..." to discard changes in working directory)
	modified:   submission.md

Untracked files:
  (use "git add <file>..." to include in what will be committed)
	screenshots/

no changes added to commit (use "git add" and/or "git commit -a")

~~~

Các thay đổi từ starter-kit đến commit thứ bảy gồm tài liệu, API, lưu trữ lịch sử, giao diện React và kiểm thử. Đã kiểm tra `sample-agent.diff` và `tutorhub-sessions/database/init.sql` không thay đổi so với `bd03c8c`. Hai mục chưa commit trong kết quả trên là phiếu này và thư mục ảnh minh chứng.

### Kết quả build trong tutorhub-sessions/frontend

~~~text
$ npm run build
> tutorhub-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.46 kB │ gzip:  0.30 kB
dist/assets/index-D8wuB8CW.css    2.45 kB │ gzip:  1.09 kB
dist/assets/index--cn5-d-U.js   151.27 kB │ gzip: 49.12 kB
✓ built in 263ms
~~~
