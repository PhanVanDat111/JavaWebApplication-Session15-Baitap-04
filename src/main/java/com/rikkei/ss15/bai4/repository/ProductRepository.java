package com.rikkei.ss15.bai4.repository;

import com.rikkei.ss15.bai4.entity.Product;
import com.rikkei.ss15.bai4.entity.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    long countByCategoryAndStatus(String category, ProductStatus status);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Product p
            SET p.price = p.price - (p.price * :discountRate)
            WHERE p.category = :category
              AND p.status = :status
            """)
    int applyDiscountToActiveProducts(
            @Param("category") String category,
            @Param("status") ProductStatus status,
            @Param("discountRate") BigDecimal discountRate
    );
}
