import { useEffect, useState } from 'react'
import { Link, Navigate, useLocation, useParams } from 'react-router-dom'
import { OrderInfo, OrderItems } from '../../components/OrderParts'
import { ApiError, errorMessage, getJson, postJson } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import type { OrderDetail } from '../../types/order'
import { NotFound } from '../error/NotFound'

// 서버에서 받은 결과입니다. orderId는 어떤 주문의 결과인지 기억합니다.
type Result = {
  orderId: string
  order: OrderDetail | null
  notFound: boolean
  error: string
}

// 주문 상세 화면입니다. 상품을 보내기 전(결제 완료, 상품 준비 중)에는 취소할 수 있습니다.
export function OrderDetailPage() {
  const { member, loading } = useAuth()
  const { orderId = '' } = useParams()
  const location = useLocation()
  const [result, setResult] = useState<Result | null>(null)
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  // 주문서에서 넘어왔으면 "주문이 완료되었습니다."를 보여 줍니다.
  const notice = (location.state as { message?: string } | null)?.message ?? ''

  useEffect(() => {
    if (!member) return
    let ignore = false
    getJson<OrderDetail>(`/api/orders/${encodeURIComponent(orderId)}`)
      .then((order) => {
        if (!ignore) setResult({ orderId, order, notFound: false, error: '' })
      })
      .catch((err) => {
        if (ignore) return
        // 404 : 없는 주문, 다른 회원의 주문 / 400 : 주문 번호가 숫자가 아님
        const notFound = err instanceof ApiError && (err.status === 404 || err.status === 400)
        setResult({ orderId, order: null, notFound, error: '주문 정보를 불러오지 못했습니다.' })
      })
    return () => {
      ignore = true
    }
  }, [member, orderId])

  if (loading) {
    return <p className="page notice">불러오는 중...</p>
  }
  if (!member) {
    return <Navigate to="/members/login" state={{ from: location.pathname }} replace />
  }
  if (result?.orderId !== orderId) {
    return <p className="page notice">불러오는 중...</p>
  }
  if (result.notFound) {
    return <NotFound />
  }
  if (!result.order) {
    return <p className="page notice error">{result.error}</p>
  }

  const order = result.order

  // [주문 취소] : POST /api/orders/{orderId}/cancel
  const handleCancel = async () => {
    if (!window.confirm('주문을 취소할까요? 취소한 주문은 되돌릴 수 없습니다.')) {
      return
    }
    setBusy(true)
    setMessage('')
    setError('')
    try {
      const canceled = await postJson<OrderDetail>(`/api/orders/${order.orderId}/cancel`, {})
      setResult({ orderId, order: canceled, notFound: false, error: '' })
      setMessage('주문을 취소하였습니다.')
    } catch (err) {
      setError(errorMessage(err, '주문을 취소하지 못했습니다. 잠시 후 다시 시도해 주세요.'))
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="page">
      <p className="form-footer">
        <Link to="/orders">주문 내역으로</Link>
      </p>
      <h1 className="page-title">주문 상세</h1>

      {(message || (notice && !error)) && <p className="form-message">{message || notice}</p>}
      {error && <p className="form-message is-error">{error}</p>}

      <OrderInfo order={order} />

      <h2 className="section-title">주문 상품</h2>
      <OrderItems order={order} />

      {order.cancelable && (
        <button type="button" className="button-secondary" disabled={busy} onClick={handleCancel}>
          {busy ? '처리 중...' : '주문 취소'}
        </button>
      )}
    </main>
  )
}
