package com.shopping.order;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// deliveries 테이블과 연결되는 클래스입니다. 주문 1건에 배송 1건이 있습니다. (1 : 1)
@Entity
@Table(name = "deliveries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long deliveryId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    @Column(length = 50)
    private String courier;

    @Column(length = 30)
    private String trackingNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryStatus status;

    private LocalDateTime shippedAt;

    private LocalDateTime deliveredAt;

    // 주문하면 배송 준비 상태로 만듭니다.
    public static Delivery create(Order order) {
        Delivery delivery = new Delivery();
        delivery.order = order;
        delivery.status = DeliveryStatus.READY;
        return delivery;
    }

    // 발송합니다.
    public void ship(String courier, String trackingNo) {
        this.courier = courier;
        this.trackingNo = trackingNo;
        this.status = DeliveryStatus.SHIPPING;
        this.shippedAt = LocalDateTime.now().withNano(0);
    }

    // 배송을 완료합니다.
    public void deliver() {
        this.status = DeliveryStatus.DELIVERED;
        this.deliveredAt = LocalDateTime.now().withNano(0);
    }

    // 배송을 취소합니다.
    public void cancel() {
        this.status = DeliveryStatus.CANCELED;
    }
}
