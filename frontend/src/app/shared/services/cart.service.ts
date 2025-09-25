import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CartSummaryDto, UpdateCartRequest } from '../models/cart.model';

@Injectable({ providedIn: 'root' })
export class CartService {
  private readonly base = `${environment.apiBase}/cart`;
  constructor(private http: HttpClient) {}

  get(): Observable<CartSummaryDto> { return this.http.get<CartSummaryDto>(this.base); }
  updateItem(req: UpdateCartRequest): Observable<CartSummaryDto> { return this.http.post<CartSummaryDto>(`${this.base}/item`, req); }
  clear(): Observable<void> { return this.http.delete<void>(this.base); }
}
