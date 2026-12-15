import { useEffect, useState } from 'react'
import { Link, Navigate, useSearchParams } from 'react-router-dom'
import { ReceiptIcon } from '../../components/Icons'
import { OrderTable } from '../../components/OrderParts'
import { Pagination } from '../../components/Pagination'
import { errorMessage, getJson } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import type { OrderSummary } from '../../types/order'
import type { PageResponse } from '../../types/product'

// 서버에서 받은 결과입니다. page는 어떤 페이지의 결과인지 기억합니다.
type Result = {
  page: string
  data: PageResponse<OrderSummary> | null
  error: string
}

// 주문 내역 화면입니다. 최신 주문부터 10건씩 보여 줍니다.
export function OrderListPage() {
  const { member, loading } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const page = searchParams.get('page') ?? '1'
  const [result, setResult] = useState<Result | null>(null)

  useEffect(() => {
    if (!member) return
    let ignore = false
    getJson<PageResponse<OrderSummary>>(`/api/orders?page=${encodeURIComponent(page)}`)
      .then((data) => {
        if (!ignore) setResult({ page, data, error: '' })
      })
      .catch((err) => {
        if (!ignore) setResult({ page, data: null, error: errorMessage(err, '주문 내역을 불러오지 못했습니다.') })
      })
    return () => {
      ignore = true
    }
  }, [member, page])

  if (loading) {
    return <p className="page notice">불러오는 중...</p>
  }
  if (!member) {
    return <Navigate to="/members/login" state={{ from: '/orders' }} replace />
  }

  const data = result?.page === page ? result.data : null

  return (
    <main className="page">
      <div className="page-icon">
        <ReceiptIcon size={40} />
      </div>
      <h1 className="page-title">주문 내역</h1>

      {result?.page !== page && <p className="notice">불러오는 중...</p>}
      {result?.page === page && result.error && <p className="notice error">{result.error}</p>}

      {data && data.content.length === 0 && (
        <p className="notice">주문 내역이 없습니다. <Link to="/products">상품 보러 가기</Link></p>
      )}

      {data && data.content.length > 0 && (
        <>
          <OrderTable orders={data.content} detailPath="/orders" />
          <Pagination page={data.page} totalPages={data.totalPages}
            onChange={(next) => setSearchParams({ page: String(next) })} />
        </>
      )}
    </main>
  )
}
