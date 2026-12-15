package com.shopping.order;

import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shopping.cart.Cart;
import com.shopping.cart.CartItem;
import com.shopping.cart.CartItemRepository;
import com.shopping.cart.CartService;
import com.shopping.common.Paging;
import com.shopping.member.Member;
import com.shopping.member.MemberRepository;
import com.shopping.product.ProductRepository;

import lombok.RequiredArgsConstructor;

// 고객의 주문과 관련된 업무를 처리합니다.
// 하나의 메소드 안에서 문제가 생기면 그 메소드에서 저장한 내용이 모두 취소됩니다. (@Transactional)
@Service
@RequiredArgsConstructor
@Transactional
public class OrderService {

    public static final int PAGE_SIZE = 10;   // 한 페이지에 보여 줄 주문의 개수

    private final OrderRepository orderRepository;
    private final DeliveryRepository deliveryRepository;
    private final CartService cartService;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final MemberRepository memberRepository;

    // 회원 정보로 채운 주문서를 만듭니다. 주문할 수 있는 상품이 없으면 OrderException이 발생합니다.
    @Transactional(readOnly = true)
    public OrderFormResponse getForm(Long memberId) {
        Cart cart = cartService.getCart(memberId);
        if (cart.getOrderableItems().isEmpty()) {
            throw new OrderException("주문할 수 있는 상품이 없습니다.");
        }
        return OrderFormResponse.of(findMember(memberId), cart);
    }

    // 장바구니에 담은 상품을 주문하고 주문 번호를 돌려줍니다.
    public Long place(Long memberId, OrderRequest request) {
        Member member = findMember(memberId);
        Cart cart = cartService.getCart(memberId);

        // 재고를 줄이는 순서를 상품 번호 순서로 맞춥니다. 여러 주문이 서로를 기다리며 멈추는 것을 막기 위해서입니다.
        List<CartItem> items = cart.getOrderableItems().stream()
                .sorted(Comparator.comparing((CartItem item) -> item.getProduct().getProductId()))
                .toList();

        if (items.isEmpty()) {
            throw new OrderException("주문할 수 있는 상품이 없습니다.");
        }
        // 주문서를 보는 동안 가격이나 장바구니가 바뀌었는지 확인합니다.
        if (request.expectedTotal() == null || request.expectedTotal() != cart.getTotalPrice()) {
            throw new OrderException("주문 금액이 바뀌었습니다. 금액을 다시 확인해 주세요.");
        }

        // 1) 주문할 상품을 장바구니에서 삭제합니다. 버튼을 두 번 눌러도 한 번만 주문됩니다.
        List<Long> cartItemIds = items.stream().map(CartItem::getCartItemId).toList();
        if (cartItemRepository.deleteItems(cartItemIds) != cartItemIds.size()) {
            throw new OrderException("이미 처리된 주문입니다. 주문 내역을 확인해 주세요.");
        }

        // 2) 재고를 줄입니다. 재고가 부족하거나 판매가 중지되었으면 전체를 취소합니다.
        for (CartItem item : items) {
            if (productRepository.decreaseStock(item.getProduct().getProductId(), item.getQuantity()) == 0) {
                throw new OrderException("'" + item.getProduct().getName() + "'의 재고가 부족하거나 판매가 중지되었습니다.");
            }
        }

        // 3) 주문, 주문 상품, 배송을 저장합니다.
        Order order = orderRepository.save(Order.create(member, items, request));
        deliveryRepository.save(Delivery.create(order));

        // [다음에도 이 주소 사용]을 선택하면 회원 정보에 주소를 저장합니다. (변경 감지)
        if (request.saveAddress()) {
            member.changeAddress(request.zipcode(), request.address().trim(), request.addressDetail());
        }
        return order.getOrderId();
    }

    // 회원의 주문 목록을 최신순으로 조회합니다. page는 1부터 시작합니다.
    @Transactional(readOnly = true)
    public Page<OrderSummary> getOrders(Long memberId, int page) {
        PageRequest request = PageRequest.of(Paging.toIndex(page), PAGE_SIZE, Sort.by("orderId").descending());
        Page<OrderSummary> result = orderRepository.findByMemberMemberId(memberId, request).map(OrderSummary::from);

        // 마지막 페이지보다 큰 번호를 요청하면 마지막 페이지를 보여 줍니다.
        if (request.getPageNumber() > 0 && request.getPageNumber() >= result.getTotalPages()) {
            int lastIndex = Math.max(result.getTotalPages() - 1, 0);
            result = orderRepository.findByMemberMemberId(memberId, PageRequest.of(lastIndex, PAGE_SIZE, request.getSort())).map(OrderSummary::from);
        }
        return result;
    }

    // 회원의 주문 1건을 조회합니다. 다른 회원의 주문이면 찾을 수 없다고 처리합니다.
    @Transactional(readOnly = true)
    public OrderDetailResponse getOrder(Long memberId, Long orderId) {
        Order order = orderRepository.findDetail(orderId)
                .filter(found -> found.getMember().getMemberId().equals(memberId))
                .orElseThrow(OrderNotFoundException::new);
        return OrderDetailResponse.of(order, findDelivery(orderId));
    }

    // 주문을 취소하고 재고를 되돌립니다. 바뀐 주문을 돌려줍니다.
    public OrderDetailResponse cancel(Long memberId, Long orderId) {
        Order order = orderRepository.findForUpdate(orderId)
                .filter(found -> found.getMember().getMemberId().equals(memberId))
                .orElseThrow(OrderNotFoundException::new);

        order.cancel();
        Delivery delivery = findDelivery(orderId);
        delivery.cancel();

        order.getItems().stream()
                .sorted(Comparator.comparing((OrderItem item) -> item.getProduct().getProductId()))
                .forEach(item -> productRepository.increaseStock(item.getProduct().getProductId(), item.getQuantity()));
        return OrderDetailResponse.of(order, delivery);
    }

    private Member findMember(Long memberId) {
        return memberRepository.findById(memberId)
                .orElseThrow(() -> new OrderException("회원 정보를 찾을 수 없습니다."));
    }

    private Delivery findDelivery(Long orderId) {
        return deliveryRepository.findByOrderOrderId(orderId).orElseThrow(OrderNotFoundException::new);
    }
}
