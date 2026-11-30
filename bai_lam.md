# Bài làm CinemaBox – Database + Backend

Họ tên: Sinh Viên Mẫu (repo kiểm thử hệ thống chấm)
Mã sinh viên: SV000
Lớp: K24-Lop01

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/bookings/{id}
- [x] F1  - [x] F2  - [x] F3  - [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Trừ ghế bằng một câu UPDATE có điều kiện `available_seats >= :qty` (ShowtimeRepository.decreaseSeats). CSDL khoá dòng suất chiếu khi cập nhật nên request sau phải chờ và đọc lại số ghế mới; trả 0 dòng nghĩa là không đủ ghế -> 409. Kiểm chứng bằng test 20 luồng vào suất 8 ghế: đúng 8 vé, còn 0 ghế. Thêm CHECK (available_seats >= 0) trong schema.sql.

### Cách bạn hoàn tác khi thanh toán lỗi

Trừ ghế, lưu vé và gọi PaymentGateway trong cùng một phương thức @Transactional. PaymentFailedException là RuntimeException nên Spring rollback cả việc trừ ghế lẫn vé; GlobalExceptionHandler đổi thành 402 PAYMENT_FAILED.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

- BookingServiceTest: đặt hợp lệ, giảm giá GOLD, không đủ ghế, thanh toán lỗi hoàn tác ghế và vé, đồng thời 20 luồng, huỷ vé.
- BookingApiTest: 400 khi quantity sai, 404 khi suất không tồn tại, 402 khi thanh toán lỗi.

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Cách chống bán vượt ghế khi nhiều request | Dùng synchronized trong service | Bỏ: chỉ đúng một instance. Dùng UPDATE có điều kiện, kiểm chứng bằng test đồng thời |
| 2 |  |  |  |
| 3 |  |  |  |
