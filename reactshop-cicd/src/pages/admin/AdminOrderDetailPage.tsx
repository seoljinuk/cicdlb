import { useEffect, useState, type FormEvent } from 'react'
import { Link, Navigate, useParams } from 'react-router-dom'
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

// 관리자의 주문 처리 화면입니다. 현재 상태에서 할 수 있는 일만 보여 줍니다.
// 결제 완료 : [상품 준비 시작] / 상품 준비 중 : 택배사, 운송장 번호와 [발송하기] / 배송 중 : [배송 완료 처리]
export function AdminOrderDetailPage() {
  const { member, loading } = useAuth()
  const { orderId = '' } = useParams()
  const [result, setResult] = useState<Result | null>(null)
  const [courier, setCourier] = useState('연습택배')
  const [trackingNo, setTrackingNo] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const isAdmin = member?.role === 'ADMIN'

  useEffect(() => {
    if (!isAdmin) return
    let ignore = false
    getJson<OrderDetail>(`/api/admin/orders/${encodeURIComponent(orderId)}`)
      .then((order) => {
        if (!ignore) setResult({ orderId, order, notFound: false, error: '' })
      })
      .catch((err) => {
        if (ignore) return
        const notFound = err instanceof ApiError && (err.status === 404 || err.status === 400)
        setResult({ orderId, order: null, notFound, error: '주문 정보를 불러오지 못했습니다.' })
      })
    return () => {
      ignore = true
    }
  }, [isAdmin, orderId])

  if (loading) {
    return <p className="page notice">불러오는 중...</p>
  }
  if (!member) {
    return <Navigate to="/members/login" state={{ from: `/admin/orders/${orderId}` }} replace />
  }
  if (!isAdmin) {
    return <NotFound />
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

  // 처리 요청을 보내고, 서버가 보낸 바뀐 주문으로 화면을 바꿉니다.
  const process = async (action: 'prepare' | 'ship' | 'deliver', body: unknown = {}) => {
    setBusy(true)
    setMessage('')
    setError('')
    try {
      const changed = await postJson<OrderDetail>(`/api/admin/orders/${order.orderId}/${action}`, body)
      setResult({ orderId, order: changed, notFound: false, error: '' })
      setMessage('처리하였습니다.')
      setTrackingNo('')
    } catch (err) {
      setError(errorMessage(err, '처리하지 못했습니다. 잠시 후 다시 시도해 주세요.'))
    } finally {
      setBusy(false)
    }
  }

  // [발송하기]
  const handleShip = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    process('ship', { courier, trackingNo })
  }

  return (
    <main className="page">
      <p className="form-footer">
        <Link to="/admin/orders">주문 관리로</Link>
      </p>
      <h1 className="page-title">주문 처리</h1>

      {message && <p className="form-message">{message}</p>}
      {error && <p className="form-message is-error">{error}</p>}

      <OrderInfo order={order} showOrderer />

      <h2 className="section-title">처리</h2>
      {order.status === 'PAID' && (
        <button type="button" className="button-primary" disabled={busy} onClick={() => process('prepare')}>
          상품 준비 시작
        </button>
      )}
      {order.status === 'PREPARING' && (
        <form className="form" onSubmit={handleShip} noValidate>
          <div className="field">
            <label htmlFor="courier" className="field-label">택배사</label>
            <input id="courier" className="field-input" value={courier}
              onChange={(event) => setCourier(event.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="trackingNo" className="field-label">운송장 번호</label>
            <input id="trackingNo" className="field-input" value={trackingNo} placeholder="숫자 10 ~ 14자리"
              inputMode="numeric" onChange={(event) => setTrackingNo(event.target.value)} />
          </div>
          <button type="submit" className="button-primary" disabled={busy}>발송하기</button>
        </form>
      )}
      {order.status === 'SHIPPING' && (
        <button type="button" className="button-primary" disabled={busy} onClick={() => process('deliver')}>
          배송 완료 처리
        </button>
      )}
      {(order.status === 'DELIVERED' || order.status === 'CANCELED') && (
        <p className="notice">더 처리할 일이 없습니다. ({order.statusLabel})</p>
      )}

      <h2 className="section-title">주문 상품</h2>
      <OrderItems order={order} />
    </main>
  )
}
