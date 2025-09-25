import { Component, OnInit } from '@angular/core';
import { ProductService } from '../../shared/services/product.service';
import { ProductDto } from '../../shared/models/product.model';
import { CartService } from '../../shared/services/cart.service';

@Component({
  selector: 'app-product-list',
  templateUrl: './product-list.component.html',
  styleUrls: ['./product-list.component.css']
})
export class ProductListComponent implements OnInit {
  products: ProductDto[] = [];
  loading = true;
  error: string | null = null;

  constructor(private productService: ProductService, private cart: CartService) {}

  ngOnInit(): void {
    this.productService.list(0, 12).subscribe({
      next: (page: any) => {
        this.products = page.content ?? [];
        this.loading = false;
        this.error = null;
      },
      error: (err: any) => {
        this.loading = false;
        this.error = err?.error?.message || 'Failed to load products.';
        // Helpful for debugging in dev
        console.error('Products API error', err);
      }
    });
  }
  addToCart(p: ProductDto) { this.cart.updateItem({ productId: p.id, quantity: 1 }).subscribe(); }
}
