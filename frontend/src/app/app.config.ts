import { provideHttpClient, withInterceptors } from '@angular/common/http';
import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideRouter } from '@angular/router';
import { catchError, firstValueFrom, of } from 'rxjs';

import { routes } from '@app/app.routes';
import { API_URL } from '@app/core/config/api-url.token';
import { appConfig as config } from '@app/core/config/app-config';
import { credentialsInterceptor } from '@app/core/interceptors/credentials.interceptor';
import { AuthService } from '@app/core/services/auth.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideHttpClient(withInterceptors([credentialsInterceptor])),
    provideRouter(routes),
    {
      provide: API_URL,
      useValue: config.apiBaseUrl,
    },
    provideAppInitializer(() => {
      const authService = inject(AuthService);

      return firstValueFrom(authService.me().pipe(catchError(() => of(null))));
    }),
  ],
};
