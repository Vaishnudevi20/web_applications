export interface UpdateCartRequest {
  productId: number;
  quantity: number;
}

export interface CartItemDto {
  productId: number;
  name: string;
  price: number;
  quantity: number;
  imageUrl?: string;
}

export interface CartSummaryDto {
  items: CartItemDto[];
  totalQuantity: number;
  totalAmount: number;
}
