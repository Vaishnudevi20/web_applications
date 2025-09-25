export interface ProductDto {
  id: number;
  name: string;
  description?: string;
  price: number;
  imageUrl?: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
