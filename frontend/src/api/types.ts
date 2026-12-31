// 백엔드 DTO와 1:1로 맞춘 타입

export type ProductStatus = "ON_SALE" | "SOLD_OUT" | "HIDDEN" | "DELETED";

export interface LoginResponse {
  token: string;
}

// GET /products (목록)
export interface ProductSummary {
  id: number;
  name: string;
  description: string | null;
  currency: string;
  status: ProductStatus;
  categoryName: string;
  minPrice: number | null;
  maxPrice: number | null;
}

// 상세 안의 옵션
export interface ProductOption {
  id: number;
  name: string;
  sku: string;
  price: number;
  inStock: boolean;
}

// GET /products/{id} (상세)
export interface ProductDetail {
  id: number;
  name: string;
  description: string | null;
  currency: string;
  status: ProductStatus;
  categoryName: string;
  options: ProductOption[];
}
