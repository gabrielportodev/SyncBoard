import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { API_URL } from '@app/core/config/api-url.token';
import { AuthService } from '@app/core/services/auth.service';

export const credentialsInterceptor: HttpInterceptorFn = (request, next) => {
  const apiUrl = inject(API_URL);
  const authService = inject(AuthService);
  const router = inject(Router);
  const shouldSendCredentials = request.url.startsWith(apiUrl) || request.url.startsWith('/api/');
  const apiRequest = shouldSendCredentials ? request.clone({ withCredentials: true }) : request;

  return next(apiRequest).pipe(
    catchError((error: unknown) => {
      if (isUnauthorizedError(error) && !apiRequest.url.endsWith('/auth/login')) {
        authService.clearSession();
        void router.navigate(['/login']);
      }

      return throwError(() => error);
    }),
  );
};

function isUnauthorizedError(error: unknown): error is { status: number } {
  return typeof error === 'object' && error !== null && 'status' in error && error.status === 401;
}
