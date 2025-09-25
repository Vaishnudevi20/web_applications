import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { tap } from 'rxjs/operators';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthResponse, LoginRequest } from './auth.models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly base = `${environment.apiBase}/auth`;

  constructor(private http: HttpClient) {}

  login(req: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.base}/login`, req).pipe(
      tap(res => {
        if (res?.token) {
          localStorage.setItem('qb_token', res.token);
        }
      })
    );
  }

  logout() {
    localStorage.removeItem('qb_token');
  }

  get token(): string | null { return localStorage.getItem('qb_token'); }
  get isAuthenticated(): boolean { return !!this.token; }
}
