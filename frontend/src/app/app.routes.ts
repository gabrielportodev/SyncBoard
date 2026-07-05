import { Routes } from '@angular/router';

import { authGuard } from '@app/core/guards/auth.guard';
import { guestGuard } from '@app/core/guards/guest.guard';
import { homeGuard } from '@app/core/guards/home.guard';
import { LoginPage } from '@app/features/auth/pages/login-page/login-page';
import { RegisterPage } from '@app/features/auth/pages/register-page/register-page';
import { BoardPage } from '@app/features/board/pages/board-page/board-page';
import { ProjectDetailPage } from '@app/features/projects/pages/project-detail-page/project-detail-page';
import { ProjectListPage } from '@app/features/projects/pages/project-list-page/project-list-page';
import { ProjectMembersPage } from '@app/features/projects/pages/project-members-page/project-members-page';

export const routes: Routes = [
  {
    path: '',
    canActivate: [homeGuard],
    children: [],
  },
  {
    path: 'login',
    component: LoginPage,
    canActivate: [guestGuard],
  },
  {
    path: 'register',
    component: RegisterPage,
    canActivate: [guestGuard],
  },
  {
    path: 'projects',
    component: ProjectListPage,
    canActivate: [authGuard],
  },
  {
    path: 'projects/:projectId',
    component: ProjectDetailPage,
    canActivate: [authGuard],
  },
  {
    path: 'projects/:projectId/members',
    component: ProjectMembersPage,
    canActivate: [authGuard],
  },
  {
    path: 'projects/:projectId/board',
    component: BoardPage,
    canActivate: [authGuard],
  },
  {
    path: '**',
    redirectTo: '',
  },
];
