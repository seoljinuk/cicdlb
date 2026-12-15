package com.shopping.order;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.shopping.cart.CartItem;
import com.shopping.member.Member;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// orders 테이블과 연결되는 클래스입니다. 주문 1건이 1행이 됩니다.
// ORDER는 SQL 예약어이므로 테이블의 이름은 orders입니다.
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderId;

    // 주문한 회원입니다. 회원 1명이 여러 번 주문할 수 있습니다. (N : 1)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(nullable = false)
    private long totalPrice;

    @Column(nullable = false, length = 50)
    private String receiverName;

    @Column(nullable = false, length = 20)
    private String receiverPhone;

    @Column(nullable = false, length = 10)
    private String zipcode;

    // 주소와 상세 주소를 합친 값입니다. 회원의 주소가 바뀌어도 주문 당시의 주소가 남습니다.
    @Column(nullable = false, length = 300)
    private String address;

    @Column(nullable = false)
    private LocalDateTime orderDate;

    // 주문한 상품들입니다. 주문을 저장하면 함께 저장됩니다. (1 : N)
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("orderItemId")
    private List<OrderItem> items = new ArrayList<>();

    // 장바구니에 담은 상품으로 새로운 주문을 만듭니다.
    // 실제 결제는 하지 않으므로 바로 결제 완료(PAID) 상태가 됩니다.
    public static Order create(Member member, List<CartItem> cartItems, OrderRequest request) {
        Order order = new Order();
        order.member = member;
        order.status = OrderStatus.PAID;
        order.receiverName = request.receiverName().trim();
        order.receiverPhone = request.receiverPhone();
        order.zipcode = request.zipcode();
        order.address = request.fullAddress();
        order.orderDate = LocalDateTime.now().withNano(0);
        for (CartItem cartItem : cartItems) {
            order.items.add(OrderItem.create(order, cartItem.getProduct(), cartItem.getQuantity()));
        }
        order.totalPrice = order.items.stream().mapToLong(OrderItem::getTotalPrice).sum();
        return order;
    }

    // 주문을 취소합니다.
    public void cancel() {
        if (!status.isCancelable()) {
            throw new OrderException("취소할 수 없는 주문입니다. (현재 상태 : " + status.getLabel() + ")");
        }
        status = OrderStatus.CANCELED;
    }

    // 결제 완료 -> 상품 준비 중
    public void prepare() {
        changeStatus(OrderStatus.PAID, OrderStatus.PREPARING);
    }

    // 상품 준비 중 -> 배송 중
    public void ship() {
        changeStatus(OrderStatus.PREPARING, OrderStatus.SHIPPING);
    }

    // 배송 중 -> 배송 완료
    public void deliver() {
        changeStatus(OrderStatus.SHIPPING, OrderStatus.DELIVERED);
    }

    // 정해진 순서로만 상태를 바꿀 수 있습니다.
    private void changeStatus(OrderStatus from, OrderStatus to) {
        if (status != from) {
            throw new OrderException("'" + to.getLabel() + "'(으)로 바꿀 수 없습니다. (현재 상태 : " + status.getLabel() + ")");
        }
        status = to;
    }
}
