package com.shopping.order;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

// orders 테이블에서 주문을 저장하고 조회합니다.
public interface OrderRepository extends JpaRepository<Order, Long> {

    // 회원의 주문 목록
    Page<Order> findByMemberMemberId(Long memberId, Pageable pageable);

    // 주문 1건을 회원, 주문 상품, 상품과 함께 조회합니다.
    @Query("""
            select o from Order o
            join fetch o.member
            join fetch o.items i
            join fetch i.product
            where o.orderId = :orderId
            """)
    Optional<Order> findDetail(@Param("orderId") Long orderId);

    // 상태를 바꿀 주문을 조회합니다. 처리가 끝날 때까지 다른 요청은 기다립니다. (SELECT ... FOR UPDATE)
    // 취소와 발송을 동시에 누르거나, 취소를 두 번 눌러도 한 번만 처리됩니다.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.orderId = :orderId")
    Optional<Order> findForUpdate(@Param("orderId") Long orderId);

    // 관리자용 주문 목록. status가 null이면 모든 상태를 조회합니다. 회원을 함께 조회합니다.
    @EntityGraph(attributePaths = "member")
    @Query("select o from Order o where (:status is null or o.status = :status)")
    Page<Order> findForAdmin(@Param("status") OrderStatus status, Pageable pageable);
}
