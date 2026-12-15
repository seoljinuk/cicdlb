import { useEffect, useState, type ChangeEvent, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { ReceiptIcon } from '../../components/Icons'
import { ApiError, errorMessage, getJson, postJson } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import type { OrderFormData, OrderInput } from '../../types/order'
import { formatPrice } from '../../types/product'

// 항목별 오류 문구입니다. 예 : { zipcode: '우편번호는 숫자 5자리로 입력해 주세요.' }
type FieldErrors = Partial<Record<keyof OrderInput, string>>

// 화면에 보여 줄 입력 칸 목록입니다.
const FIELDS: { name: Exclude<keyof OrderInput, 'saveAddress'>; label: string; placeholder?: string }[] = [
  { name: 'receiverName', label: '받는 사람' },
  { name: 'receiverPhone', label: '전화번호', placeholder: '010-1234-5678' },
  { name: 'zipcode', label: '우편번호', placeholder: '숫자 5자리' },
  { name: 'address', label: '주소' },
  { name: 'addressDetail', label: '상세 주소 (선택)' },
]

// 서버가 보낸 주문서 값으로 입력 칸을 채웁니다. 값이 없으면(null) 빈 칸으로 둡니다.
function toInput(data: OrderFormData): OrderInput {
  return {
    receiverName: data.receiverName ?? '',
    receiverPhone: data.receiverPhone ?? '',
    zipcode: data.zipcode ?? '',
    address: data.address ?? '',
    addressDetail: data.addressDetail ?? '',
    saveAddress: false,
  }
}

// 서버가 보낸 오류 본문에서 입력 칸의 오류 문구만 골라냅니다.
function toFieldErrors(body: unknown): FieldErrors {
  const errors: FieldErrors = {}
  if (body && typeof body === 'object') {
    for (const field of FIELDS) {
      const message = (body as Record<string, unknown>)[field.name]
      if (typeof message === 'string') {
        errors[field.name] = message
      }
    }
  }
  return errors
}

// 주문서 화면입니다. 장바구니에서 주문할 수 있는 상품을 주문합니다.
export function OrderFormPage() {
  const { member, loading } = useAuth()
  const navigate = useNavigate()

  const [data, setData] = useState<OrderFormData | null>(null)   // 서버에서 받은 주문서
  const [form, setForm] = useState<OrderInput | null>(null)      // 입력한 값
  const [loadError, setLoadError] = useState('')                 // 주문서를 받지 못한 이유
  const [errors, setErrors] = useState<FieldErrors>({})
  const [message, setMessage] = useState('')                     // 입력 칸과 관계없는 오류 문구
  const [submitting, setSubmitting] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)                  // 바꾸면 주문서를 다시 받습니다.

  // 주문서를 받습니다. 금액이 바뀌었을 때(reloadKey)에도 다시 받습니다.
  useEffect(() => {
    if (!member) return
    let ignore = false
    getJson<OrderFormData>('/api/orders/new')
      .then((received) => {
        if (ignore) return
        setData(received)
        setLoadError('')
        // 처음 받을 때만 입력 칸을 채웁니다. 다시 받을 때에는 입력한 값을 그대로 둡니다.
        setForm((prev) => prev ?? toInput(received))
      })
      .catch((err) => {
        if (!ignore) setLoadError(errorMessage(err, '주문서를 불러오지 못했습니다.'))
      })
    return () => {
      ignore = true
    }
  }, [member, reloadKey])

  if (loading) {
    return <p className="page notice">불러오는 중...</p>
  }
  if (!member) {
    return <Navigate to="/members/login" state={{ from: '/orders/new' }} replace />
  }
  if (loadError && !data) {
    return (
      <main className="page page-narrow">
        <p className="form-message is-error">{loadError}</p>
        <p className="form-footer">
          <Link to="/cart">장바구니로</Link>
        </p>
      </main>
    )
  }
  if (!data || !form) {
    return <p className="page notice">불러오는 중...</p>
  }

  const handleChange = (event: ChangeEvent<HTMLInputElement>) => {
    const { name, value, type, checked } = event.target
    setForm((prev) => (prev ? { ...prev, [name]: type === 'checkbox' ? checked : value } : prev))
  }

  // [주문하기] : POST /api/orders (고객이 확인한 금액 expectedTotal을 함께 보냅니다.)
  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitting(true)
    setErrors({})
    setMessage('')
    try {
      const result = await postJson<{ orderId: number; message: string }>('/api/orders', {
        ...form,
        expectedTotal: data.totalPrice,
      })
      navigate(`/orders/${result.orderId}`, { state: { message: result.message } })
    } catch (err) {
      const fieldErrors = err instanceof ApiError ? toFieldErrors(err.body) : {}
      if (Object.keys(fieldErrors).length > 0) {
        setErrors(fieldErrors)
      } else {
        // 금액 변경, 재고 부족 등 : 안내 문구를 보여 주고 바뀐 주문서를 다시 받습니다.
        setMessage(errorMessage(err, '주문을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.'))
        setReloadKey((key) => key + 1)
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="page">
      <div className="page-icon">
        <ReceiptIcon size={40} />
      </div>
      <h1 className="page-title">주문서</h1>

      {message && <p className="form-message is-error">{message}</p>}

      <h2 className="section-title">주문 상품</h2>
      <ul className="cart-list">
        {data.items.map((item) => (
          <li key={item.cartItemId} className="order-line">
            <span>{item.name}</span>
            <span className="notice">{formatPrice(item.price)} × {item.quantity}개</span>
            <span className="cart-price">{formatPrice(item.totalPrice)}</span>
          </li>
        ))}
      </ul>
      <p className="cart-total">
        합계 <b className="cart-total-price">{formatPrice(data.totalPrice)}</b>
      </p>
      {data.excludedCount > 0 && (
        <p className="notice">주문할 수 없는 상품 {data.excludedCount}종류는 장바구니에 남습니다.</p>
      )}

      <h2 className="section-title">배송 정보</h2>
      <form className="form" onSubmit={handleSubmit} noValidate>
        {FIELDS.map((field) => (
          <div key={field.name} className="field">
            <label htmlFor={field.name} className="field-label">{field.label}</label>
            <input
              id={field.name}
              name={field.name}
              type="text"
              className={errors[field.name] ? 'field-input has-error' : 'field-input'}
              value={form[field.name]}
              placeholder={field.placeholder}
              onChange={handleChange}
            />
            {errors[field.name] && <p className="field-error">{errors[field.name]}</p>}
          </div>
        ))}

        <label className="field-check">
          <input type="checkbox" name="saveAddress" checked={form.saveAddress} onChange={handleChange} />
          다음에도 이 주소 사용
        </label>

        {/* 요청을 보내는 동안에는 다시 누를 수 없게 하여 두 번 주문되는 것을 막습니다. */}
        <button type="submit" className="button-primary" disabled={submitting}>
          {submitting ? '처리 중...' : `${formatPrice(data.totalPrice)} 주문하기`}
        </button>
      </form>

      <p className="form-footer">
        실제 결제는 하지 않습니다. 주문하면 바로 결제 완료 상태가 됩니다. · <Link to="/cart">장바구니로</Link>
      </p>
    </main>
  )
}
