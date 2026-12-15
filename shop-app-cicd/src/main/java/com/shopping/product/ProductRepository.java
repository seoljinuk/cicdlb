package com.shopping.product;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

// products 테이블에서 상품을 조회합니다.
public interface ProductRepository extends JpaRepository<Product, Long> {

    // 판매 중인 상품 중에서 조건에 맞는 상품을 페이지 단위로 조회합니다.
    // 조건의 값이 null이면 해당 조건은 사용하지 않습니다.
    // keyword는 소문자로 바꾸고 앞뒤에 %를 붙인 값을 받습니다. (예 : %의자%)
    @Query("""
            select p from Product p
            where p.status = com.shopping.product.ProductStatus.SALE
              and (:category is null or p.category = :category)
              and (:keyword is null or lower(p.name) like :keyword escape '!')
            """)
    Page<Product> search(@Param("category") String category,
                         @Param("keyword") String keyword,
                         Pageable pageable);

    // 판매 상태를 함께 확인하면서 상품 1개를 찾습니다.
    Optional<Product> findByProductIdAndStatus(Long productId, ProductStatus status);

    // 재고를 줄입니다. 재고가 부족하거나 판매 중이 아니면 0을 돌려줍니다.
    // 재고 확인과 차감을 하나의 SQL로 처리하므로, 여러 사람이 동시에 주문해도 재고가 음수가 되지 않습니다.
    @Modifying
    @Query("""
            update Product p set p.stock = p.stock - :quantity
            where p.productId = :productId
              and p.stock >= :quantity
              and p.status = com.shopping.product.ProductStatus.SALE
            """)
    int decreaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    // 주문을 취소하면 재고를 되돌립니다.
    @Modifying
    @Query("update Product p set p.stock = p.stock + :quantity where p.productId = :productId")
    int increaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
