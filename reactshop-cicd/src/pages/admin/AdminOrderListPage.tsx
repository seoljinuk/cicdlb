import { useEffect, useState } from 'react'
import { Navigate, useSearchParams } from 'react-router-dom'
import { TruckIcon } from '../../components/Icons'
import { OrderTable } from '../../components/OrderParts'
import { Pagination } from '../../components/Pagination'
import { errorMessage, getJson } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { ORDER_STATUSES, type OrderSummary } from '../../types/order'
import type { PageResponse } from '../../types/product'
import { NotFound } from '../error/NotFound'

// 서버에서 받은 결과입니다. query는 어떤 조건으로 받은 결과인지 기억합니다.
type Result = {
  query: string
  data: PageResponse<OrderSummary> | null
  error: string
}

// 관리자의 주문 관리 화면입니다. 모든 회원의 주문을 상태별로 20건씩 보여 줍니다.
export function AdminOrderListPage() {
  const { member, loading } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const status = searchParams.get('status') ?? ''
  const query = searchParams.toString()
  const [result, setResult] = useState<Result | null>(null)

  const isAdmin = member?.role === 'ADMIN'

  useEffect(() => {
    if (!isAdmin) return
    let ignore = false
    getJson<PageResponse<OrderSummary>>(`/api/admin/orders?${query}`)
      .then((data) => {
        if (!ignore) setResult({ query, data, error: '' })
      })
      .catch((err) => {
        if (!ignore) setResult({ query, data: null, error: errorMessage(err, '주문 목록을 불러오지 못했습니다.') })
      })
    return () => {
      ignore = true
    }
  }, [isAdmin, query])

  if (loading) {
    return <p className="page notice">불러오는 중...</p>
  }
  if (!member) {
    return <Navigate to="/members/login" state={{ from: '/admin/orders' }} replace />
  }
  // 관리자가 아니면 주문 관리 화면이 있다는 것을 알리지 않습니다.
  if (!isAdmin) {
    return <NotFound />
  }

  // 상태를 바꾸면 1페이지부터 다시 보여 줍니다.
  const changeStatus = (value: string) => {
    setSearchParams(value ? { status: value } : {})
  }
  const changePage = (page: number) => {
    const next = new URLSearchParams(searchParams)
    next.set('page', String(page))
    setSearchParams(next)
  }

  const data = result?.query === query ? result.data : null

  return (
    <main className="page page-wide">
      <div className="page-icon">
        <TruckIcon size={40} />
      </div>
      <h1 className="page-title">주문 관리</h1>

      <ul className="tag-list">
        <li>
          <button type="button" className={status === '' ? 'tag is-active' : 'tag'} onClick={() => changeStatus('')}>
            전체
          </button>
        </li>
        {ORDER_STATUSES.map((item) => (
          <li key={item.value}>
            <button type="button" className={status === item.value ? 'tag is-active' : 'tag'}
              onClick={() => changeStatus(item.value)}>
              {item.label}
            </button>
          </li>
        ))}
      </ul>

      {result?.query !== query && <p className="notice">불러오는 중...</p>}
      {result?.query === query && result.error && <p className="notice error">{result.error}</p>}

      {data && data.content.length === 0 && <p className="notice">조건에 맞는 주문이 없습니다.</p>}

      {data && data.content.length > 0 && (
        <>
          <p className="notice">주문 {data.totalElements.toLocaleString()}건</p>
          <OrderTable orders={data.content} detailPath="/admin/orders" showOrderer />
          <Pagination page={data.page} totalPages={data.totalPages} onChange={changePage} />
        </>
      )}
    </main>
  )
}
