import { Injectable, signal } from '@angular/core';
import type { AuthUser } from './auth.types';

@Injectable({ providedIn: 'root' })
export class AuthStore {
  user = signal<AuthUser | null>(null);
  accessToken = signal<string | null>(null);

  hydrate(): void {
    const token = sessionStorage.getItem('accessToken');
    const userRaw = sessionStorage.getItem('authUser');
    if (token) {
      this.accessToken.set(token);
    }
    if (userRaw) {
      this.user.set(JSON.parse(userRaw));
    }
  }

  setSession(token: string, user: AuthUser): void {
    this.accessToken.set(token);
    this.user.set(user);
    sessionStorage.setItem('accessToken', token);
    sessionStorage.setItem('authUser', JSON.stringify(user));
  }

  clear(): void {
    this.accessToken.set(null);
    this.user.set(null);
    sessionStorage.removeItem('accessToken');
    sessionStorage.removeItem('authUser');
  }

  isAuthenticated(): boolean {
    return !!this.accessToken();
  }
}
