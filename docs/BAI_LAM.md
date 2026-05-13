# Bai 4 - Gio hang tam va dong bo kho

## Phan 1 - Phan tich va de xuat

Input:

- `productId`, `quantity` khi giu hang
- `orderId` khi thanh toan
- Thoi diem hien tai khi tac vu quet don het han chay

Output:

- Giu hang thanh cong: tao don `PENDING`, tru stock tam thoi, gan `reservedUntil = now + 15 minutes`
- Thanh toan thanh cong: doi don `PENDING` thanh `PAID`
- Qua han/huy: doi don thanh `EXPIRED`/`CANCELLED`, cong lai stock neu san pham con ton tai

Giai phap 1: Transaction ngan + trang thai `PENDING`.

- Khi checkout, mo transaction ngan, khoa san pham, tru stock va tao order pending.
- Khong giu transaction 15 phut.
- Khi thanh toan, chi doi trang thai order thanh `PAID`.

Giai phap 2: Scheduled Task quet va hoan kho.

- Dinh ky quet order `PENDING` da qua `reservedUntil`.
- Khoa san pham bang `PESSIMISTIC_WRITE`, cong lai stock, doi order thanh `EXPIRED`.
- Neu san pham da bi xoa mem, van doi order thanh `EXPIRED` va ghi log/canh bao de doi van hanh xu ly.

## Phan 2 - So sanh

| Tieu chi | Pending + Transaction ngan | Scheduled Task hoan kho |
| --- | --- | --- |
| Toc do xu ly | Nhanh vi transaction ngan | Nhanh voi nguoi dung, chay nen |
| An toan du lieu | Cao neu co lock khi tru kho | Cao neu task idempotent va co lock |
| Tai nguyen bo nho | Thap, khong giu session lau | Thap den trung binh tuy tan suat quet |
| Bao tri | Don gian | Can them job, logging, retry |

Lua chon: ket hop ca hai. Checkout dung transaction ngan voi `PENDING`; job nen quet don het han de release. Cach nay phu hop e-commerce traffic cao vi khong tao long-running transaction.

## Phan 3 - Flow

1. Reserve: begin transaction.
2. Khoa product bang `PESSIMISTIC_WRITE`.
3. Kiem tra product ton tai, chua xoa, du stock.
4. Tru stock, tao order `PENDING`, set han 15 phut.
5. Commit.
6. Scheduled job quet order pending qua han.
7. Voi moi order qua han: khoa product, cong lai stock neu product con ton tai, doi order thanh `EXPIRED`.
8. Commit; loi thi rollback.

Code xem `src/main/java/com/rikkei/ecommerce/service/CartReservationService.java`.
