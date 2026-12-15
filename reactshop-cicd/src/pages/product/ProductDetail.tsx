import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ApiError, errorMessage, getJson, postJson } from '../../lib/api'
import { useAuth } from '../../lib/auth'
import { showNoImage } from '../../lib/image'
import { NO_IMAGE, formatPrice, type ProductDetail as Product } from '../../types/product'
import { NotFound } from '../error/NotFound'

// 서버에서 받은 결과입니다. productId는 어떤 상품의 결과인지 기억합니다.
type Result = {
  productId: string
  product: Product | null
  notFound: boolean
  error: string
}

// 상품 1개를 장바구니에 담는 영역입니다.
// 로그인한 경우 : 수량 입력과 [장바구니 담기] / 로그인하지 않은 경우 : [로그인하고 장바구니 담기]
function AddToCart({ product }: { product: Product }) {
  const { member } = useAuth()
  const navigate = useNavigate()
  const [quantity, setQuantity] = useState('1')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  // 로그인 화면으로 이동하고, 로그인한 다음에 이 상품 화면으로 돌아옵니다.
  if (!member) {
    return (
      <button
        type="button"
        className="button-primary"
        onClick={() => navigate('/members/login', { state: { from: `/products/${product.productId}` } })}
      >
        로그인하고 장바구니 담기
      </button>
    )
  }

  // [장바구니 담기] : POST /api/cart/items
  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitting(true)
    setMessage('')
    setError('')
    try {
      await postJson('/api/cart/items', { productId: product.productId, quantity: Number(quantity) })
      setMessage('장바구니에 담았습니다.')
    } catch (err) {
      setError(errorMessage(err, '장바구니에 담지 못했습니다. 잠시 후 다시 시도해 주세요.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <form className="cart-add" onSubmit={handleSubmit}>
        <input
          type="number"
          className="field-input"
          min={1}
          max={Math.min(product.stock, 99)}
          step={1}
          required
          value={quantity}
          aria-label="수량"
          onChange={(event) => setQuantity(event.target.value)}
        />
        <button type="submit" className="button-primary" disabled={submitting}>
          {submitting ? '처리 중...' : '장바구니 담기'}
        </button>
      </form>

      {message && (
        <p className="form-message">
          {message} <Link to="/cart">장바구니 보기</Link>
        </p>
      )}
      {error && <p className="form-message is-error">{error}</p>}
    </>
  )
}

// 상품 상세 화면입니다. 주소의 상품 번호(/products/:productId)로 상품을 조회합니다.
export function ProductDetail() {
  const { productId = '' } = useParams()
  const [result, setResult] = useState<Result | null>(null)

  useEffect(() => {
    let ignore = false
    getJson<Product>(`/api/products/${encodeURIComponent(productId)}`)
      .then((product) => {
        if (!ignore) setResult({ productId, product, notFound: false, error: '' })
      })
      .catch((err) => {
        if (ignore) return
        // 404 : 없는 상품, 판매 중지 상품 / 400 : 상품 번호가 숫자가 아님
        const notFound = err instanceof ApiError && (err.status === 404 || err.status === 400)
        setResult({ productId, product: null, notFound, error: '상품 정보를 불러오지 못했습니다.' })
      })
    return () => {
      ignore = true
    }
  }, [productId])

  if (result?.productId !== productId) {
    return <p className="page notice">불러오는 중...</p>
  }
  if (result.notFound) {
    return <NotFound />
  }
  if (!result.product) {
    return <p className="page notice error">{result.error}</p>
  }

  const product = result.product

  return (
    <main className="page page-wide">
      <p className="form-footer">
        <Link to="/products">상품 목록으로</Link>
      </p>

      <div className="detail">
        <img
          src={product.imageUrl || NO_IMAGE}
          alt=""
          className="detail-image"
          onError={showNoImage}
        />

        <div className="detail-info">
          <span className="tag">{product.category}</span>
          <h1 className="page-title detail-title">{product.name}</h1>
          <p className="detail-price">{formatPrice(product.price)}</p>
          <p className="notice">재고 {product.stock.toLocaleString()}개</p>

          {/* 품절 상품은 담기 버튼을 보여 주지 않습니다. */}
          {product.soldOut ? (
            <p className="form-message">품절된 상품입니다.</p>
          ) : (
            <AddToCart product={product} />
          )}
        </div>
      </div>

      <h2 className="section-title">상품 설명</h2>
      <p className="detail-description">{product.description || '상품 설명이 없습니다.'}</p>
    </main>
  )
}
