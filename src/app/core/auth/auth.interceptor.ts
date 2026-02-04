import { HttpEvent, HttpHandlerFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, Observable, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';
import { AuthStore } from './auth.store';

export function authInterceptor(req: HttpRequest<unknown>, next: HttpHandlerFn): Observable<HttpEvent<unknown>> {
  const store = inject(AuthStore);
  const auth = inject(AuthService);

  const token = store.accessToken();
  const isApiCall = req.url.includes('/api/');

  let cloned = req;
  if (token && isApiCall) {
    cloned = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` }
    });
  }

  return next(cloned).pipe(
    catchError((error) => {
      if (error.status === 401 && isApiCall && store.user()) {
        return auth.refresh().pipe(
          switchMap((res) => {
            const retry = req.clone({
              setHeaders: { Authorization: `Bearer ${res.accessToken}` }
            });
            return next(retry);
          })
        );
      }
      return throwError(() => error);
    })
  );
}
