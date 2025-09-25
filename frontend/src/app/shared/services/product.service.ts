import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PageResponse, ProductDto } from '../models/product.model';

@Injectable({ providedIn: 'root' })
export class ProductService {
  private readonly base = `${environment.apiBase}/products`;

  constructor(private http: HttpClient) {}

  list(page = 0, size = 12, sort = 'createdAt,desc', q?: string): Observable<PageResponse<ProductDto>> {
    let params = new HttpParams().set('page', page).set('size', size).set('sort', sort);
    if (q) params = params.set('q', q);
    return this.http.get<PageResponse<ProductDto>>(this.base, { params });
  }
}
