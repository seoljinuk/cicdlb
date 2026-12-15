import { Link } from 'react-router-dom'
import { showNoImage } from '../lib/image'
import { formatDateTime, type OrderDetail, type OrderSummary } from '../types/order'
import { NO_IMAGE, formatPrice } from '../types/product'

// 고객 화면과 관리자 화면에서 함께 사용하는 주문 화면의 조각들입니다.

// 주문 목록 : 주문 일시, 상품, 상태, 금액 (누르면 상세 화면)
// detailPath : 상세 화면의 주소 앞부분 (고객 /orders, 관리자 /admin/orders)
export function OrderTable({ orders, detailPath, showOrderer = false }: {
  orders: OrderSummary[]
  detailPath: string
  showOrderer?: boolean
}) {
  return (
    <ul className="order-list">
      {orders.map((order) => (
        <li key={order.orderId}>
          <Link to={`${detailPath}/${order.orderId}`} className="order-row">
            <span className="order-date">
              {formatDateTime(order.orderDate)}
              <span className="notice"> · 주문 {order.orderId}번</span>
            </span>
            <span className="order-title">
              {showOrderer && <span className="notice">{order.ordererName} · </span>}
              {order.title}
            </span>
            <span className="tag">{order.statusLabel}</span>
            <span className="order-price">{formatPrice(order.totalPrice)}</span>
          </Link>
        </li>
      ))}
    </ul>
  )
}

// 주문 상품 목록과 합계
export function OrderItems({ order }: { order: OrderDetail }) {
  return (
    <>
      <ul className="cart-list">
        {order.items.map((item) => (
          <li key={item.productId} className="cart-item">
            <img src={item.imageUrl || NO_IMAGE} alt="" className="cart-image" onError={showNoImage} />
            <div className="cart-info">
              <Link to={`/products/${item.productId}`} className="cart-name">{item.name}</Link>
              <span className="notice">{formatPrice(item.price)} × {item.quantity}개</span>
            </div>
            <span />
            <span className="cart-price">{formatPrice(item.totalPrice)}</span>
          </li>
        ))}
      </ul>
      <p className="cart-total">
        합계 <b className="cart-total-price">{formatPrice(order.totalPrice)}</b>
      </p>
    </>
  )
}

// 주문 정보, 받는 사람, 배송 정보
export function OrderInfo({ order, showOrderer = false }: { order: OrderDetail; showOrderer?: boolean }) {
  const delivery = order.delivery
  return (
    <dl className="info-list">
      <dt>주문 번호</dt>
      <dd>{order.orderId}</dd>
      <dt>주문 일시</dt>
      <dd>{formatDateTime(order.orderDate)}</dd>
      <dt>주문 상태</dt>
      <dd><span className="tag">{order.statusLabel}</span></dd>
      {showOrderer && (
        <>
          <dt>주문한 회원</dt>
          <dd>{order.ordererName} ({order.ordererEmail})</dd>
        </>
      )}
      <dt>받는 사람</dt>
      <dd>{order.receiverName} · {order.receiverPhone}</dd>
      <dt>배송 주소</dt>
      <dd>({order.zipcode}) {order.address}</dd>
      <dt>배송 상태</dt>
      <dd>{delivery.statusLabel}</dd>
      {delivery.trackingNo && (
        <>
          <dt>운송장 번호</dt>
          <dd>{delivery.courier} {delivery.trackingNo}</dd>
          <dt>발송 일시</dt>
          <dd>{formatDateTime(delivery.shippedAt)}</dd>
        </>
      )}
      {delivery.deliveredAt && (
        <>
          <dt>도착 일시</dt>
          <dd>{formatDateTime(delivery.deliveredAt)}</dd>
        </>
      )}
    </dl>
  )
}
