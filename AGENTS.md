# AGENTS.md - Quy uoc cho Coding Agent

## 1. Pham vi va kien truc
- Thu muc ung dung: `eventtix-orders/`.
- Backend: Java 17, Spring Boot 3, Spring Data JPA, MySQL 8, chay cong 8080.
- Frontend: React, Vite, chay cong 5173 va goi API qua `/api`.
- Database khoi tao: `eventtix-orders/database/init.sql`; schema mac dinh la `eventtix_db`.
- Ngay he thong: `EVENTTIX_TODAY`, mac dinh va bat buoc la `2026-12-19`.
- Khong hard-code ID su kien/don hang/ngay/gia/dulieu mau trong logic nghiep vu.

## 2. Quy tac dat ten
- Ten thu muc va ten file Java theo conventional English: lowercase package, PascalCase class, camelCase method/field.
- Ten bang va cot moi dung tiep bang tieng Anh va map ro trong JPA (`@Table`, `@Column`).
- Khong doi ten bang/cot starter da ton tai.
- DTO dung suffix `Request` hoac `Response`; enum dung ma nghiep vu nguon.
- Truy van cong khai phai co ten route va response on dinh.

## 3. Quy tac API va loi
- Dung REST controller + service + repository.
- Khong tao endpoint trung lap voi endpoint da ton tai.
- Loi nghiep vu dung `ApiException` va HTTP status phu hop:
  - 400: tham so/ngay/mã khong hop le.
  - 404: su kien hoac don khong ton tai.
  - 409: xung dot trang thai/suc chua/ngay.
- Validation JSON va payload khong doc duoc tra 400.
- Response loi dung `{ "error": "..." }`.
- Trả vao trang vuot qua so trang mot danh sach rong voi HTTP 200.

## 4. Giao dich va du lieu
- Moi thao tac thay doi suc chua, trang thai don, thanh toan hoac hoan tien phai dung `@Transactional`.
- Check va update trong cung transaction; khong cap nhat mot phan khi thao tac that bai.
- Dung lock repository neu can tranh tao don hoac thay doi so luong dong thoi; khong load toan bo du lieu de tinh tong neu co the dung SQL.
- Khong xoa du lieu don thanh toan/kich lich su. Su dung status va refund fields.
- Moi schema moi phai duoc cap nhat trong `database/init.sql`; khong doi so lieu starter ngoai muc dich.

## 5. Frontend
- Giao dien hien thi tieng Viet; ma trang thai duoc hien bang nhan tieng Viet.
- Loading, thong bao thanh cong va loi phai ro rang va nam tren API backend.
- Khong hard-code du lieu nghiep vu; lay su kien/don tu API.
- Reload trang khong duoc lam mat du lieu da luu.
- Giu nguyen luong tao don hien co; cac action moi phai co xac nhan khi can.

## 6. Bao mat va cau hinh
- Tuyet doi khong commit `.env`, password, API key hoac secret.
- MySQL lay cau hinh tu `.env` va application properties.
- Khong log payload hay secret.
- Khong thay doi thu vien/technology stack/chieu ban.

## 7. Testing
- Uu tien kiem thu nho nhat bao trum thay doi: unit/service neu co, sau do curl va database.
- Moi thay doi nghiep vu can co ca thanh cong va ca loi.
- Xac minh HTTP status, response, database va reload.
- Khong ghi ket qua chung thuc neu chua chay lenh thuc te.

## 8. Git
- Commit tach theo giai doan va dung dung commit message duoc yeu cau.
- Khong reset, rebase, amend lich su da ton tai neu khong duoc yeu cau.
- Khong commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, `frontend/dist/`.
- Khong sua `sample-agent.diff`.
- Moi commit code can giu sach no build va khong co thay doi ngoai pham vi.

## 9. Cam thuc hien
- Khong hard-code TODAY 2026-12-19 trong source Java; TODAY chi den tu cau hinh.
- Khong thay doi cong nghe, nang cap major dependency.
- Khong viet lai chuc nang dang hoat dong tot neu khong can.
- Khong tao API lap lai; khong doi ten table/cot existing.
- Khong dung du lieu gia de thay the API/database.
