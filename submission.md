# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 11
- **Họ và tên:** (Chua cung cap)
- **Lớp:** (Chua cung cap)
- **Link repository GitHub:** (Chua cung cap)
- **Hệ điều hành:** macOS
- **Phiên bản Java, Node.js:** Java 17; Node.js kiem tra qua npm build

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về hoàn vé khi sự kiện đổi giờ (mục 4.3):

```text
AGENTS.md
docs/SPECIFICATION.md
docs/IMPLEMENTATION_PLAN.md
Quyết định hoàn vé sự kiện đổi giờ nằm trong docs/SPECIFICATION.md mục 6:
cho phép huỷ PAID khi rescheduled = true, refundAmount = finalAmount, transaction nguyên tử.
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Phân trang, lọc loại vé, huỷ đơn)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: trang cuối với `size=5`, `page=0`, loại vé sai, huỷ đơn còn dưới 3 ngày, huỷ đơn không tồn tại).

```shell
Các lệnh đã chạy thực tế:
cd eventtix-orders/backend && ./gradlew test
cd eventtix-orders/frontend && npm run build
cd eventtix-orders && source .env && mysql -u"$DB_USERNAME" -p"$DB_PASSWORD" < database/init.sql
mysql -uroot -e 'SELECT 1'
brew services restart mysql
```

```text
Gradle: BUILD SUCCESSFUL.
Frontend: Vite build thành công, 32 modules, vite v5.4.21.
MySQL: init thất bại HTTP/DB vì Access denied for user 'root'@'localhost';
do đó chưa ghi nhận kết quả chạy API hay kết quả database vì chưa thể truy cập MySQL.
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Thêm vé và lịch sử)

Ghi các ca: thêm 1–2 vé, thêm từ 3 vé, vượt sức chứa, vừa đủ sức chứa, thêm vé lần 3, số vé thêm sai, sự kiện diễn ra hôm nay, xem lịch sử.

```shell
./gradlew test
npm run build
```

```text
Backend và frontend compile/build thành công. Chưa thực hiện curl/database cho
ca thêm vé vì MySQL local không cho phép truy cập với credential hiện có.
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Thanh toán và báo cáo)

Ghi các ca: thanh toán không mã, dùng `TIX10`, giảm chạm mức tối đa, mã sai, `TIX10` cho đơn 1 vé, thanh toán đơn đã huỷ, huỷ đơn của sự kiện đổi giờ (theo quyết định của bạn), báo cáo một khoảng ngày, báo cáo sai tham số.

```shell
./gradlew test
npm run build
```

```text
Backend và frontend compile/build thành công. Chưa thực hiện curl/database cho
ca thanh toán và báo cáo vì MySQL local không cho phép truy cập.
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `int totalPages = (int) Math.ceil(totalItems / size);` | Với 22 đơn và size 10, phép chia nguyên tạo 2.0 rồi ceilling vẫn 2; case 5 đơn/size10 trả 0 thay vì 1. Trang cuối cũng có thể sai. | Dùng `(int) Math.ceil((double) totalItems / size)`, hoặc `(totalItems + size - 1) / size`. |
| 2 | `TicketOrder order = orderRepository.findById(orderId).get();` trong cancel | Nếu id không tồn tại, `.get()` ném `NoSuchElementException` thay vì 404; đồng thời chỉ cho PENDING nên PAID rescheduled không được hoàn tiền. | Dùng `findOrder()` bắt `NOT_FOUND`, kiểm tra CANCELLED 409, PENDING theo 3 ngày, PAID rescheduled mới hoàn `finalAmount`. |
| 3 | `int fee = ticketPrice * addedTickets; if (addedTickets > 2) fee -= ticketPrice * 15 / 100;` | Chỉ giảm 15% cho một vé duy nhất dù add 4 vé hoặc 6 vé. 4 vé Standard giá 500.000 bị tính 1.925.000 thay vì 1.850.000. | Chia `fullPriceTickets = min(2, addedTickets)` và `discountedTickets = addedTickets - fullPriceTickets`; fee = full*price + discounted*price*85/100. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
git log --oneline:
39b2a38 feat: complete EventTix order management interface
182a817 feat: implement payment discount and sales reports
0316d8e feat: implement ticket addition and order history
d26a16c feat: fix order pagination filtering and cancellation
f885af0 docs: add agent rules specification and implementation plan
5ff6ad1 chore: add original EventTix starter kit

git diff --stat 5ff6ad1 HEAD:
15 files changed, 898 insertions(+), 13 deletions(-)

npm run build (frontend): thành công.
./gradlew test (backend): BUILD SUCCESSFUL.
git status: sau commit sẽ kiểm tra sạch; không commit .env/build/.gradle/node_modules/dist.
```
