import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { tap } from 'rxjs/operators';
import { environment } from '../../../environments/environment';
import { AuthResponse, LoginPayload } from './auth.types';
import { AuthStore } from './auth.store';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private base = `${environment.apiUrl}/auth`;

  constructor(private http: HttpClient, private store: AuthStore) {}

  login(payload: LoginPayload) {
    return this.http.post<AuthResponse>(`${this.base}/login`, payload).pipe(
      tap((res) => {
        this.store.setSession(res.accessToken, res.user);
      })
    );
  }

  refresh() {
    return this.http.post<{ accessToken: string }>(`${this.base}/refresh`, {}).pipe(
      tap((res) => this.store.setSession(res.accessToken, this.store.user()!))
    );
  }

  logout() {
    this.store.clear();
    return this.http.post(`${this.base}/logout`, {});
  }
}
