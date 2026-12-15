// 장바구니에 담은 상품 1개 (Spring Boot의 CartItemResponse)
export type CartItem = {
  cartItemId: number
  productId: number
  name: string
  price: number
  imageUrl: string | null
  quantity: number
  totalPrice: number      // 가격 × 수량
  onSale: boolean         // 판매 중인지 (false이면 상품 화면 링크를 만들지 않음)
  maxQuantity: number     // 수량 입력 칸의 최댓값 (재고와 99 중 작은 값)
  problem: string | null  // 주문할 수 없는 이유 (문제가 없으면 null)
}

// 장바구니 전체 (GET /api/cart, Spring Boot의 CartResponse)
export type Cart = {
  items: CartItem[]
  orderableCount: number  // 주문할 수 있는 상품의 종류 수
  totalPrice: number      // 주문할 수 있는 상품의 합계 금액
}
