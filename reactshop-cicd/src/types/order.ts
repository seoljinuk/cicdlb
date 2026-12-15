import type { CartItem } from './cart'

// 주문 상태입니다. value는 Spring Boot의 OrderStatus와 같습니다.
export const ORDER_STATUSES = [
  { value: 'PAID', label: '결제 완료' },
  { value: 'PREPARING', label: '상품 준비 중' },
  { value: 'SHIPPING', label: '배송 중' },
  { value: 'DELIVERED', label: '배송 완료' },
  { value: 'CANCELED', label: '취소됨' },
] as const

export type OrderStatus = (typeof ORDER_STATUSES)[number]['value']

// 주문서 (GET /api/orders/new, Spring Boot의 OrderFormResponse)
export type OrderFormData = {
  receiverName: string | null
  receiverPhone: string | null
  zipcode: string | null
  address: string | null
  addressDetail: string | null
  items: CartItem[]        // 주문할 수 있는 상품만
  totalPrice: number       // 주문 금액
  excludedCount: number    // 주문할 수 없어서 장바구니에 남는 상품의 종류 수
}

// 주문서에서 입력하는 값입니다. 이름은 Spring Boot의 OrderRequest와 같습니다.
export type OrderInput = {
  receiverName: string
  receiverPhone: string
  zipcode: string
  address: string
  addressDetail: string
  saveAddress: boolean
}

// 주문 목록의 주문 1건 (Spring Boot의 OrderSummary)
export type OrderSummary = {
  orderId: number
  orderDate: string        // 예 : 2026-12-07T13:20:00
  status: OrderStatus
  statusLabel: string
  totalPrice: number
  title: string            // 예 : 접이식 캠핑 의자 외 1종류
  ordererName: string
}

// 주문 상품 1종류 (Spring Boot의 OrderItemResponse)
export type OrderItem = {
  productId: number
  name: string
  imageUrl: string | null
  price: number            // 주문 당시의 가격
  quantity: number
  totalPrice: number
}

// 배송 정보 (Spring Boot의 DeliveryResponse)
export type Delivery = {
  status: 'READY' | 'SHIPPING' | 'DELIVERED' | 'CANCELED'
  statusLabel: string
  courier: string | null
  trackingNo: string | null
  shippedAt: string | null
  deliveredAt: string | null
}

// 주문 상세 (Spring Boot의 OrderDetailResponse)
export type OrderDetail = {
  orderId: number
  orderDate: string
  status: OrderStatus
  statusLabel: string
  cancelable: boolean
  totalPrice: number
  ordererName: string
  ordererEmail: string
  receiverName: string
  receiverPhone: string
  zipcode: string
  address: string
  items: OrderItem[]
  delivery: Delivery
}

// 날짜와 시각을 보여 줍니다. 예 : 2026-12-07T13:20:00 → 2026-12-07 13:20
export function formatDateTime(value: string | null): string {
  return value ? value.replace('T', ' ').substring(0, 16) : '-'
}
