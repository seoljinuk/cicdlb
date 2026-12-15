import type { SyntheticEvent } from 'react'
import { NO_IMAGE } from '../types/product'

// 이미지를 불러오지 못하면 기본 이미지(noimage.svg)로 바꿉니다.
export function showNoImage(event: SyntheticEvent<HTMLImageElement>) {
  const img = event.currentTarget
  if (!img.src.endsWith(NO_IMAGE)) {
    img.src = NO_IMAGE
  }
}
