import { useEffect, useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { getJson } from '../../lib/api'
import { showNoImage } from '../../lib/image'
import {
  CATEGORIES,
  NO_IMAGE,
  SORTS,
  formatPrice,
  type PageResponse,
  type ProductSummary,
} from '../../types/product'

// 서버에서 받은 결과입니다. query는 어떤 조건으로 받은 결과인지 기억합니다.
type Result = {
  query: string
  data: PageResponse<ProductSummary> | null
  error: string
}

// 한 번에 보여 줄 페이지 번호 목록을 만듭니다. (최대 10개)
function pageNumbers(page: number, totalPages: number): number[] {
  const start = Math.max(1, Math.min(page - 4, totalPages - 9))
  const end = Math.min(totalPages, start + 9)
  const numbers: number[] = []
  for (let i = start; i <= end; i++) {
    numbers.push(i)
  }
  return numbers
}

// 상품 목록 화면입니다.
// 카테고리, 검색어, 정렬, 페이지는 주소(?category=캠핑&page=2)에 저장합니다.
export function ProductList() {
  const [searchParams, setSearchParams] = useSearchParams()
  const category = searchParams.get('category') ?? ''
  const sort = searchParams.get('sort') ?? 'LATEST'
  const query = searchParams.toString()

  // 검색어 입력 칸의 값 (검색 버튼을 누르기 전까지는 주소에 반영하지 않습니다.)
  const [keyword, setKeyword] = useState(searchParams.get('keyword') ?? '')
  const [result, setResult] = useState<Result | null>(null)

  // 주소의 조건이 바뀔 때마다 서버에 목록을 요청합니다.
  useEffect(() => {
    let ignore = false
    getJson<PageResponse<ProductSummary>>(`/api/products?${query}`)
      .then((data) => {
        if (!ignore) setResult({ query, data, error: '' })
      })
      .catch(() => {
        if (!ignore) setResult({ query, data: null, error: '상품 목록을 불러오지 못했습니다.' })
      })
    // 조건이 다시 바뀌면 이전 요청의 결과는 버립니다.
    return () => {
      ignore = true
    }
  }, [query])

  // 주소의 조건을 바꿉니다. 조건이 바뀌면 1페이지부터 다시 보여 줍니다.
  const changeParams = (changes: Record<string, string>) => {
    const next = new URLSearchParams(searchParams)
    for (const [key, value] of Object.entries(changes)) {
      if (value) next.set(key, value)
      else next.delete(key)
    }
    if (!('page' in changes)) next.delete('page')
    setSearchParams(next)
  }

  const handleSearch = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    changeParams({ keyword: keyword.trim() })
  }

  const loading = result?.query !== query
  const data = loading ? null : result?.data

  return (
    <main className="page page-wide">
      <h1 className="page-title">상품</h1>

      {/* 카테고리 : 고른 카테고리는 진하게 보여 줍니다. */}
      <ul className="tag-list">
        <li>
          <button type="button" className={category === '' ? 'tag is-active' : 'tag'}
            onClick={() => changeParams({ category: '' })}>
            전체
          </button>
        </li>
        {CATEGORIES.map((item) => (
          <li key={item}>
            <button type="button" className={category === item ? 'tag is-active' : 'tag'}
              onClick={() => changeParams({ category: item })}>
              {item}
            </button>
          </li>
        ))}
      </ul>

      {/* 검색과 정렬 */}
      <form className="toolbar" onSubmit={handleSearch}>
        <input
          type="search"
          className="field-input toolbar-search"
          placeholder="상품 이름 검색"
          value={keyword}
          onChange={(event) => setKeyword(event.target.value)}
        />
        <button type="submit" className="button-secondary">검색</button>
        <select
          className="field-input toolbar-sort"
          value={sort}
          onChange={(event) => changeParams({ sort: event.target.value })}
        >
          {SORTS.map((item) => (
            <option key={item.value} value={item.value}>{item.label}</option>
          ))}
        </select>
      </form>

      {loading && <p className="notice">불러오는 중...</p>}
      {!loading && result?.error && <p className="notice error">{result.error}</p>}

      {data && data.content.length === 0 && (
        <p className="notice">조건에 맞는 상품이 없습니다.</p>
      )}

      {data && data.content.length > 0 && (
        <>
          <p className="notice">상품 {data.totalElements.toLocaleString()}개</p>

          {/* 상품 카드 */}
          <ul className="product-grid">
            {data.content.map((product) => (
              <li key={product.productId}>
                <Link to={`/products/${product.productId}`} className="product-card">
                  <img
                    src={product.imageUrl || NO_IMAGE}
                    alt=""
                    className="product-image"
                    onError={showNoImage}
                  />
                  <span className="product-category">{product.category}</span>
                  <span className="product-name">{product.name}</span>
                  <span className="product-price">
                    {formatPrice(product.price)}
                    {product.soldOut && <span className="badge">품절</span>}
                  </span>
                </Link>
              </li>
            ))}
          </ul>

          {/* 페이지 번호 */}
          <nav className="pagination">
            <button type="button" className="page-button" disabled={data.page <= 1}
              onClick={() => changeParams({ page: String(data.page - 1) })}>
              이전
            </button>
            {pageNumbers(data.page, data.totalPages).map((number) => (
              <button key={number} type="button"
                className={number === data.page ? 'page-button is-active' : 'page-button'}
                onClick={() => changeParams({ page: String(number) })}>
                {number}
              </button>
            ))}
            <button type="button" className="page-button" disabled={data.page >= data.totalPages}
              onClick={() => changeParams({ page: String(data.page + 1) })}>
              다음
            </button>
          </nav>
        </>
      )}
    </main>
  )
}
