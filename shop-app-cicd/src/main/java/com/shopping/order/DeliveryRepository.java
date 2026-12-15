package com.shopping.order;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

// deliveries 테이블에서 배송을 저장하고 조회합니다.
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    // 주문의 배송을 찾습니다.
    Optional<Delivery> findByOrderOrderId(Long orderId);

    // 이미 사용한 운송장 번호인지 확인합니다.
    boolean existsByTrackingNo(String trackingNo);
}
