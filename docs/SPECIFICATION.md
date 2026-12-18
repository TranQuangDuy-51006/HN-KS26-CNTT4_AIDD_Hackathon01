# SPECIFICATION - EventTix Orders

## 1. Cau hinh chung
- TODAY lay tu `EVENTTIX_TODAY`; gia tri du kien la `2026-12-19`.
- Truong enum: `PENDING`, `PAID`, `CANCELLED`; ticket type: `STANDARD`, `VIP`.
- Su kien va don hang doc tu MySQL; khong hard-code nghiep vu trong backend/frontend.

## 2. Phan trang va loc
Endpoint: `GET /api/orders`.

- `status`: optional, enum hop le; status sai tra 400.
- `ticketType`: optional, chi `STANDARD` hoac `VIP`; sai tra 400.
- `page`: optional, mac dinh 1, phai la so nguyen whole-number >= 1; sai tra 400.
- `size`: optional, mac dinh 10, phai la so nguyen trong doan 1..50; sai tra 400.
- Loc sau do phan trang tren danh sach da loc.
- Sort theo ID tang dan.
- `totalItems` va `totalPages` tinh sau khi loc.
- `totalPages = ceil(totalItems / size)`.
- Trang vuot qua tong trang tra `orders: []`, HTTP 200.
- Offset dung formula `(page - 1) * size`.

## 3. Huy don PENDING
Endpoint: `POST /api/orders/{id}/cancel`.

- Khong tim thay don: 404.
- Chi PENDING duoc huy:
  - PAID/CANCELLED tra 409.
- Ngay su kien - TODAY >= 3 thi cho phep huy.
- Duoi 3 ngay hoac event da qua tra 409.
- `CANCELLED` khong con giu cho va khong xoa dong.
- Frontend can nut Huy va xac nhan.

## 4. Them ve
Endpoint: `POST /api/orders/{id}/add-tickets`.

Payload: `{ "addedTickets": integer }`.

- Don khong ton tai: 404.
- Khong phai PENDING: 409.
- Su kien co ngay <= TODAY: 409.
- `addedTickets` phai la so nguyen 1..6; ngoai do tra 400.
- Moi don toi da 2 lan; lan thu 3 tra 409.
- Suc chua tinh cho tung event va tung ticket type, gom ca PENDING/PAID va ca so ve cua don hien tai.
- Vuot suc chua tra 409; vua du suc chua tra thanh cong.
- Failure khong thay doi quantity, addCount, addedFee hoac lich su.

Phi moi lan them:
- 2 ve dau tien moi ve theo gia ban theo loai ve.
- Tu ve thu 3 tro len giam 15% tren gia ve cua tung ve.
- Lam tron theo luong nguyen VND theo phep tinh bang (gia * 85 / 100).
- Vi du 4 ve gia 500.000: `2*500000 + 2*500000*0.85 = 1.850.000 VND`.

Thanh cong update `quantity`, `add_count`, `added_fee`, va ghi bang lich su:
`id, order_id, previous_quantity/new_quantity, added_tickets, fee, added_date`.

Xem lich su: `GET /api/orders/{id}` tra `{ order, history }`, sap theo id lich su tang dan.

## 5. Thanh toan
Endpoint du kien: `POST /api/orders/{id}/pay`.

Payload: `{ "discountCode": "TIX10" | null }`.

- Khong ton tai: 404.
- PAID/CANCELLED: 409.
- eventDate < TODAY: 409. Cho phep thanh toan trong ngay TODAY.
- Khong thanh toan hai lan.
- `subtotal = ticketAmount + addedFee`.
- Khong co ma: discount = 0.
- Ma TIX10:
  - quantity hien tai >= 2; neu it hon tra 400.
  - discount = 10% subtotal, toi da 150.000.
  - ma khac hoac quantity khong du tra 400.
- `finalAmount = subtotal - discount`.
- Luon luu discountCode, discount, finalAmount, paidDate = TODAY, status = PAID.

## 6. Quyet dinh hoan tien khi su kien doi gio
- Cho phep huy PAID chi khi su kien co `rescheduled = true` va khach yeu cau huy.
- Khong ap dung min 3 ngay cho ngoai le nay.
- `refundAmount = finalAmount`; huy toan bo 100% so tien thuc thu.
- Khong xoa du lieu thanh toan goc va khong xoa lich su them ve.
- Tat ca thay doi status/refund thuc hien trong transaction.
- Neu da CANCELLED tra 409; khong cho huy lai.
- PENDING vao su kien rescheduled van ap dung quy tac huy PENDING thong thuong neu du dieu kien 3 ngay; PAID moi dung ngoai le.
- Endpoint huy van dung `POST /api/orders/{id}/cancel`; backend tu xac dinh status + rescheduled.

## 7. Bao cao doanh thu
Endpoint: `GET /api/reports/revenue?from=YYYY-MM-DD&to=YYYY-MM-DD`.

- Thieu `from`/`to`: 400.
- Ngay khong hop le hoac ngay khong that: 400.
- `from > to`: 400.
- Chi PAID va paidDate trong khoang dong thu; CANCELLED khong duoc lay.
- Response:
  - `totalOrders`
  - `discountedOrders`
  - `discountRate`
  - `totalRevenue`
- `discountedOrders`: co discountCode TIX10 va discount > 0.
- `discountRate = round(discountedOrders / totalOrders * 100)`; totalOrders=0 thi 0.
- `totalRevenue = SUM(finalAmount)`.
- Uu tien aggregation trong SQL/repository.

## 8. Ma HTTP va bien
- 400: tham so, ngay, filter, payload, ma giam gia khong hop le.
- 404: su kien/don khong ton tai.
- 409: trang thai khong hop le, vuot suc chua, qua lan them, su kien qua han.
- 200: truy van/cap nhat thanh cong.
- 201: tao don thanh cong.
