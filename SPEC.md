# Hợp đồng nghiệp vụ
Mọi đường dẫn dưới đây dùng tiền tố /api/sessions. ID không tồn tại trả 404, đầu vào sai trả 400, vi phạm nghiệp vụ trả 409. Ngày so với TUTORHUB_TODAY, không xét giờ máy.

## Lịch
GET nhận status và studentId nguyên dương, kết hợp bằng AND. Luôn xếp ngày giảm, giờ tăng rồi ID tăng. POST giữ giới hạn đặt 1–3 giờ tròn trong 08–21h, một buổi mỗi ngày cho từng người. POST /{id}/confirm chỉ chuyển PENDING hôm nay hoặc tương lai thành CONFIRMED.

## Gia hạn
POST /{id}/extend nhận extraHours nguyên 1 hoặc 2 cho PENDING hoặc CONFIRMED từ hôm nay. Tối đa hai lần, có thể dài hơn 3 giờ và kết thúc đúng 21h. Tổng giờ học viên thứ Hai đến Chủ nhật của ngày học kể cả giờ mới được bằng hạn mức. Bỏ CANCELLED khi kiểm tra đặt và gia hạn. Mỗi giờ nối tiếp bắt đầu trước 18h tính 100%, còn lại 150% giá giờ, bỏ phần lẻ đồng từng giờ. Giữ price, tăng hours, extensionCount, extensionFee. Trả session, fee và history theo thứ tự ghi gồm hai giờ kết thúc, số giờ thêm, phí và ngày thao tác. GET /{id} đọc lại lịch sử. Không suy diễn ngày gia hạn cho dữ liệu cũ.

## Thanh toán
POST /{id}/complete chỉ nhận CONFIRMED đến hôm nay. Tổng chuẩn bằng price + extensionFee. pointsUsed mặc định 0, phải nguyên không âm, tối đa min(điểm hiện có, floor(tổng × 3 / 10000)). Mỗi điểm giảm 1000 đồng. Cộng floor(thực trả / 10000) sau khi trừ điểm dùng. Lưu ngày hệ thống, số tiền, điểm dùng và điểm cộng, trả session COMPLETED và studentPoints. Không cho ghi tiếp.

### Gia sư về sớm
Nếu gia sư dạy thiếu thì thu bao nhiêu và tích điểm ra sao? Nhân viên chọn số giờ thực dạy actualHours trong hộp Hoàn thành (1 đến hours, mặc định đủ). Tính tổng điều chỉnh bằng phần nguyên của tổng chuẩn nhân số giờ thực dạy chia số giờ đã lên lịch, rồi áp dụng trần và điểm như trên. Cách này chia đều chi phí cả phụ thu, tránh thu đủ khi lỗi thuộc gia sư và vẫn đối soát được lịch gốc. Lưu actualHours riêng, giữ hạn mức theo lịch đã giữ chỗ. Buổi #1 dạy 1/2 giờ, dùng 0 điểm thì thu 200.000, cộng 20, còn 140. Không xử lý phút lẻ, hủy mới, hoàn tiền hay sửa lịch.

## Báo cáo
GET /report?from=YYYY-MM-DD&to=YYYY-MM-DD bắt buộc hai ngày hợp lệ, from ≤ to. Theo ngày học gồm hai đầu, chỉ đếm COMPLETED và CANCELLED. Doanh thu cộng paidAmount đã hoàn thành. Tỷ lệ hủy tính trên tổng hai nhóm, làm tròn nửa lên (1/8 thành 13%), rỗng trả 0.
