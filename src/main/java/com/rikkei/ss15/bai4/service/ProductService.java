package com.rikkei.ss15.bai4.service;

import com.rikkei.ss15.bai4.entity.ProductStatus;
import com.rikkei.ss15.bai4.exception.InvalidDiscountException;
import com.rikkei.ss15.bai4.exception.ProductUpdateException;
import com.rikkei.ss15.bai4.repository.ProductRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public int applyCategoryDiscount(String categoryName, BigDecimal discountPercentage) {
        if (categoryName == null || categoryName.isBlank()) {
            throw new ProductUpdateException("Tên danh mục không được để trống");
        }

        if (discountPercentage == null
                || discountPercentage.compareTo(BigDecimal.ZERO) < 0
                || discountPercentage.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new InvalidDiscountException("Phần trăm giảm giá phải nằm trong khoảng từ 0 đến 100");
        }

        String normalizedCategory = categoryName.trim();
        long activeProducts = productRepository.countByCategoryAndStatus(normalizedCategory, ProductStatus.ACTIVE);
        if (activeProducts == 0) {
            throw new ProductUpdateException("Không tìm thấy sản phẩm nào để cập nhật");
        }

        BigDecimal discountRate = discountPercentage
                .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);

        return productRepository.applyDiscountToActiveProducts(
                normalizedCategory,
                ProductStatus.ACTIVE,
                discountRate
        );
    }
}
