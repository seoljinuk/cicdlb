import { useEffect, useState, type FormEvent } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { CartIcon } from '../../components/Icons'
import { deleteJson, errorMessage, getJson, patchJson } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { showNoImage } from '../../lib/image'
import type { Cart, CartItem } from '../../types/cart'
import { NO_IMAGE, formatPrice } from '../../types/product'

// 장바구니의 상품 1줄입니다. 수량 입력 칸의 값은 이 줄 안에서만 관리합니다.
type RowProps = {
  item: CartItem
  busy: boolean
  onChange: (cartItemId: number, quantity: number) => void
  onRemove: (cartItemId: number) => void
}

function CartRow({ item, busy, onChange, onRemove }: RowProps) {
  // 처음 값은 서버의 수량입니다. 서버의 수량이 바뀌면 key가 바뀌어 이 줄을 새로 만듭니다.
  const [quantity, setQuantity] = useState(String(item.quantity))
  // 판매 중이고 재고가 있을 때만 수량을 바꿀 수 있습니다.
  const changeable = item.onSale && item.maxQuantity > 0

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    onChange(item.cartItemId, Number(quantity))
  }

  return (
    <li className="cart-item">
      <img src={item.imageUrl || NO_IMAGE} alt="" className="cart-image" onError={showNoImage} />

      <div className="cart-info">
        {item.onSale ? (
          <Link to={`/products/${item.productId}`} className="cart-name">{item.name}</Link>
        ) : (
          <span className="cart-name">{item.name}</span>
        )}
        <span className="notice">{formatPrice(item.price)}</span>
        {item.problem && <span className="field-error">{item.problem}</span>}
      </div>

      <div className="cart-actions">
        {changeable ? (
          <form className="cart-quantity" onSubmit={handleSubmit}>
            <input
              type="number"
              className="field-input"
              min={1}
              max={item.maxQuantity}
              step={1}
              required
              value={quantity}
              aria-label={`${item.name} 수량`}
              onChange={(event) => setQuantity(event.target.value)}
            />
            <button type="submit" className="button-secondary" disabled={busy}>변경</button>
          </form>
        ) : (
          <span className="notice">{item.quantity}개</span>
        )}
        <button
          type="button"
          className="button-secondary"
          disabled={busy}
          aria-label={`${item.name} 삭제`}
          onClick={() => onRemove(item.cartItemId)}
        >
          삭제
        </button>
      </div>

      <span className={item.problem ? 'cart-price is-off' : 'cart-price'}>
        {formatPrice(item.totalPrice)}
      </span>
    </li>
  )
}

// 장바구니 화면입니다. 로그인한 회원만 볼 수 있습니다.
export function CartPage() {
  const { member, loading } = useAuth()
  const [cart, setCart] = useState<Cart | null>(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  // 로그인한 회원이 정해지면 장바구니를 조회합니다.
  useEffect(() => {
    if (!member) return
    let ignore = false
    getJson<Cart>('/api/cart')
      .then((data) => {
        if (!ignore) setCart(data)
      })
      .catch((err) => {
        if (!ignore) setError(errorMessage(err, '장바구니를 불러오지 못했습니다.'))
      })
    return () => {
      ignore = true
    }
  }, [member])

  // 수량 변경과 삭제에서 함께 사용합니다. 서버가 보낸 장바구니로 화면을 바꿉니다.
  const update = async (request: () => Promise<Cart>, done: string) => {
    setBusy(true)
    setMessage('')
    setError('')
    try {
      setCart(await request())
      setMessage(done)
    } catch (err) {
      setError(errorMessage(err, '처리하지 못했습니다. 잠시 후 다시 시도해 주세요.'))
    } finally {
      setBusy(false)
    }
  }

  // [변경] : PATCH /api/cart/items/{cartItemId}
  const handleChange = (cartItemId: number, quantity: number) =>
    update(() => patchJson<Cart>(`/api/cart/items/${cartItemId}`, { quantity }), '수량을 변경하였습니다.')

  // [삭제] : DELETE /api/cart/items/{cartItemId}
  const handleRemove = (cartItemId: number) =>
    update(() => deleteJson<Cart>(`/api/cart/items/${cartItemId}`), '장바구니에서 삭제하였습니다.')

  if (loading) {
    return <p className="page notice">불러오는 중...</p>
  }
  // 로그인하지 않았으면 로그인 화면으로 보내고, 로그인한 다음에 장바구니로 돌아옵니다.
  if (!member) {
    return <Navigate to="/members/login" state={{ from: '/cart' }} replace />
  }
  if (error && !cart) {
    return <p className="page notice error">{error}</p>
  }
  if (!cart) {
    return <p className="page notice">불러오는 중...</p>
  }

  return (
    <main className="page">
      <div className="page-icon">
        <CartIcon size={40} />
      </div>
      <h1 className="page-title">장바구니</h1>

      {message && <p className="form-message">{message}</p>}
      {error && <p className="form-message is-error">{error}</p>}

      {cart.items.length === 0 ? (
        <p className="notice">장바구니가 비어 있습니다.</p>
      ) : (
        <>
          <ul className="cart-list">
            {cart.items.map((item) => (
              <CartRow
                key={`${item.cartItemId}-${item.quantity}`}
                item={item}
                busy={busy}
                onChange={handleChange}
                onRemove={handleRemove}
              />
            ))}
          </ul>

          <p className="cart-total">
            주문할 수 있는 상품 <b>{cart.orderableCount}</b>종류, 합계{' '}
            <b className="cart-total-price">{formatPrice(cart.totalPrice)}</b>
          </p>

          {/* 주문할 수 있는 상품이 있을 때만 [주문하기]를 보여 줍니다. */}
          {cart.orderableCount > 0 && (
            <p className="cart-total">
              <Link to="/orders/new" className="button-primary button-link">주문하기</Link>
            </p>
          )}
        </>
      )}

      <p className="form-footer">
        <Link to="/products">상품 더 보러 가기</Link>
      </p>
    </main>
  )
}
