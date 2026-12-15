// 쇼핑몰에서 사용하는 카테고리 목록입니다. (Spring Boot의 Product.CATEGORIES와 같습니다.)
export const CATEGORIES = ['가전', '캠핑', '의류', '식품', '도서'] as const

// 정렬 방법입니다. value는 Spring Boot의 ProductSort와 같습니다.
export const SORTS = [
  { value: 'LATEST', label: '최신순' },
  { value: 'PRICE_ASC', label: '낮은 가격순' },
  { value: 'PRICE_DESC', label: '높은 가격순' },
] as const

// 이미지가 없거나 불러오지 못했을 때 보여 줄 기본 이미지입니다.
export const NO_IMAGE = '/images/noimage.svg'

// 상품 목록의 상품 1개 (GET /api/products의 content)
export type ProductSummary = {
  productId: number
  name: string
  category: string
  price: number
  imageUrl: string | null
  soldOut: boolean
}

// 상품 상세 (GET /api/products/{productId})
export type ProductDetail = ProductSummary & {
  stock: number
  description: string | null
}

// 목록과 페이지 정보 (Spring Boot의 PageResponse)
export type PageResponse<T> = {
  content: T[]
  page: number
  totalPages: number
  totalElements: number
}

// 가격을 천 단위 콤마와 '원'을 붙여 보여 줍니다. 예 : 39000 → 39,000원
export function formatPrice(price: number): string {
  return `${price.toLocaleString()}원`
}
