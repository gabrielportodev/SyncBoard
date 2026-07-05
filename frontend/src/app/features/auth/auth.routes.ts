import { Routes } from '@angular/router';

import { guestGuard } from '@app/core/guards/guest.guard';
import { AuthLayout } from '@app/layout/auth-layout/auth-layout';

export const authRoutes: Routes = [
  {
    path: '',
    component: AuthLayout,
    canActivateChild: [guestGuard],
    children: [
      {
        path: 'login',
        loadComponent: () => import('./pages/login-page/login-page').then((m) => m.LoginPage),
      },
      {
        path: 'register',
        loadComponent: () =>
          import('./pages/register-page/register-page').then((m) => m.RegisterPage),
      },
    ],
  },
];
