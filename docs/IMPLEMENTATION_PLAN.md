# IMPLEMENTATION PLAN

## Giai doan 1 - Hoan thien tai lieu
### Muc tieu
- Xac lap quy tac va kien truc truoc khi sua code.

### Pham vi file
- `AGENTS.md`
- `docs/SPECIFICATION.md`
- `docs/IMPLEMENTATION_PLAN.md`
- `submission.md` khong sua trong giai doan nay.

### Cong viec
- Ghi day du quy tac, HTTP status, bien va commit.

### Dieu kien hoan thanh
- Ba tai lieu ton tai; spec day du cac muc 4.1-4.3 va quy tac event rescheduled.

---

## Giai doan 2 - Backend 4.1
### Muc tieu
- Hoan thien list/filter/paging/cancel.

### Pham vi du kien
- `TicketOrderController.java`
- `TicketOrderService.java`
- Co the them DTO neu can.
- `GlobalExceptionHandler.java` neu can mo rong.

### Cong viec Backend
- Parse page/size la String de validate; page>=1, size 1..50.
- Loc status va ticketType; tinh total sau loc.
- Dung offset `(page-1)*size`, khong clamp page.
- Cancel PENDING va ngoai le PAID rescheduled.

### Database
- Khong thay doi schema trong giai doan nay.

### Frontend
- Chua thay doi o giai doan nay.

### Kiem thu
- size 5/page 0; size 51; page abc; ticketType sai; loc ket hop; trang vuot.
- Cancel PENDING, PAID, CANCELLED, khong ton tai, duoi 3 ngay.

### Dieu kien hoan thanh
- Moi API tra dung status va response; build backend thanh cong.

---

## Giai doan 3 - Database va Backend 4.2
### Muc tieu
- Them ve va lich su theo transaction.

### Pham vi du kien
- `database/init.sql`
- `TicketAddition.java`
- `TicketAdditionRepository.java`
- `AddTicketsRequest.java`
- `TicketOrderController.java`
- `TicketOrderService.java`

### Cong viec Backend
- Them endpoint detail va add-tickets.
- Validate integer 1..6, PENDING, ngay, addCount, suc chua.
- Tinh fee dung hai ve dau tien va giam 15% tu ve thu ba.
- Transaction va ghi lich su.

### Database
- Them bang lich su moi voi FK va cot bat buoc.
- Khong reset du lieu neu backend chay; init.sql reset chi khi test doc lap.

### Frontend
- Chua thay doi o giai doan nay.

### Kiem thu
- 1,2,3,4,6 ve; vua du/vuot suc chua; lan thu 3; thanh cong va reload detail.

### Dieu kien hoan thanh
- Failure khong thay doi du lieu; history luu va doc lai tu MySQL.

---

## Giai doan 4 - Backend 4.3
### Muc tieu
- Thanh toan, hoan tien va bao cao doanh thu.

### Pham vi du kien
- DTO thanh toan neu can.
- Controller/service/repository.
- `database/init.sql` chi neu schema can bo sung.

### Cong viec Backend
- Pay PENDING, TODAY, TIX10, discount cap 150.000.
- Cancel PAID rescheduled atomically voi refundAmount.
- Revenue aggregate va validate ngay.

### Database
- Su dung cot hien co: discount_code, discount, final_amount, paid_date, refund_amount.

### Frontend
- Chua thay doi o giai doan nay.

### Kiem thu
- Khong ma; TIX10; 1 ve; cap giam; ma sai; paid/cancelled; event qua ngay; rescheduled; report bien.

### Dieu kien hoan thanh
- Moi ca thanh cong that bai dung status va du lieu persist.

---

## Giai doan 5 - Frontend
### Muc tieu
- Hoan thien giao dien va ket noi API.

### Pham vi
- `frontend/src/App.jsx`
- `frontend/src/api/ordersApi.js`
- `frontend/src/styles.css`

### Cong viec Frontend
- Loc status/type, paging, cancel co xac nhan, add tickets, history, pay + discount, report.
- Loading va banner success/error; hien loi tieng Viet.
- Reload van lay du lieu backend.

### Dieu kien hoan thanh
- Luong tao don cu van hoat dong; khong co loi console o luong chinh.

---

## Giai doan 6 - Tich hop
### Muc tieu
- Chay full stack va xac minh API/database.

### Cong viec
- Khoi tao MySQL bang init.sql; backend bootRun; frontend dev; build.
- Chay ca thanh cong va that bai cho 4.1-4.3.
- Kiem tra console va database sau moi thao tac.

### Dieu kien hoan thanh
- Backend/frontend/backend build thanh cong va khong co loi nghiem trong.

---

## Giai doan 7 - Ban giao
### Muc tieu
- Dien submission va phan bien agent diff.

### Pham vi
- `submission.md`
- Khong sua `sample-agent.diff`.

### Cong viec
- Ghi bang chung that, git log/status/diff/npm build.
- Tim dung ba loi nghiep vu trong diff va cach sua.

### Dieu kien hoan thanh
- It nhat 7 commit dung tien trinh; working tree sach; secret/build/node_modules khong duoc commit.
