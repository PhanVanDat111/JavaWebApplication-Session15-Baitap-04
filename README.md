# Bài 4 - Tối ưu hóa Cập nhật Giá Hàng Loạt

## Phần A - Phân tích và đề xuất

### Input

| Input | Kiểu dữ liệu | Ý nghĩa |
|---|---|---|
| `categoryName` | `String` | Tên danh mục cần giảm giá, ví dụ `Laptop` |
| `discountPercentage` | `BigDecimal` | Phần trăm giảm giá, ví dụ `15` |

### Output

- Thành công: trả về số sản phẩm đã cập nhật.
- Thất bại:
  - `% giảm giá < 0` hoặc `> 100`: ném `InvalidDiscountException`.
  - Danh mục không có sản phẩm `ACTIVE`: ném `ProductUpdateException` với thông báo `Không tìm thấy sản phẩm nào để cập nhật`.

### Giải pháp 1 - Load entity rồi cập nhật

Repository có thể viết:

```java
List<Product> findByCategoryAndStatus(String category, ProductStatus status);
```

Service gọi repository lấy toàn bộ sản phẩm `ACTIVE`, lặp qua từng entity, set giá mới, sau đó dựa vào dirty checking hoặc gọi `saveAll()`.

Ưu điểm: dễ viết, tận dụng entity lifecycle của Hibernate.

Nhược điểm: với 50.000 sản phẩm sẽ tốn RAM, tạo nhiều entity trong persistence context và có thể sinh nhiều câu SQL update.

### Giải pháp 2 - Bulk update bằng JPQL

Repository viết custom query:

```java
@Modifying(clearAutomatically = true, flushAutomatically = true)
@Query("""
        UPDATE Product p
        SET p.price = p.price - (p.price * :discountRate)
        WHERE p.category = :category
          AND p.status = :status
        """)
int applyDiscountToActiveProducts(...);
```

Ưu điểm: database cập nhật trực tiếp, không load 50.000 entity lên RAM, thường chỉ sinh một câu SQL update.

Nhược điểm: bulk update đi thẳng xuống database nên có thể làm dữ liệu entity đang nằm trong persistence context bị cũ. Vì vậy code dùng `clearAutomatically = true` và `flushAutomatically = true`.

## Phần B - So sánh và lựa chọn

| Tiêu chí | Giải pháp 1: Load List + loop | Giải pháp 2: Bulk JPQL update |
|---|---|---|
| Memory Footprint | Cao, vì phải đưa 50.000 entity vào RAM | Thấp, không load toàn bộ entity |
| Performance / SQL | Chậm hơn, có thể sinh rất nhiều câu update | Nhanh hơn, thường là một câu update |
| Persistence Context | Ít rủi ro stale data vì entity đang được quản lý | Có rủi ro stale data nếu context đang giữ entity cũ |
| Độ phù hợp với 50.000 bản ghi | Không tối ưu | Phù hợp nhất |

Lựa chọn: dùng giải pháp 2, bulk update bằng JPQL `@Modifying` và `@Query`.

## Phần C - Thiết kế luồng logic

1. Controller truyền `categoryName` và `discountPercentage` xuống `ProductService`.
2. Service kiểm tra `categoryName` null hoặc blank thì báo lỗi.
3. Service kiểm tra `discountPercentage` null, nhỏ hơn `0`, hoặc lớn hơn `100` thì ném `InvalidDiscountException`.
4. Service chuẩn hóa tên danh mục bằng `trim()`.
5. Service gọi `countByCategoryAndStatus(category, ACTIVE)`.
6. Nếu count bằng `0`, ném `ProductUpdateException("Không tìm thấy sản phẩm nào để cập nhật")`.
7. Service tính `discountRate = discountPercentage / 100`.
8. Service gọi repository bulk update.
9. Repository chỉ update sản phẩm có `category` khớp và `status = ACTIVE`.

Source code chính nằm trong:

- `src/main/java/com/rikkei/ss15/bai4/repository/ProductRepository.java`
- `src/main/java/com/rikkei/ss15/bai4/service/ProductService.java`
