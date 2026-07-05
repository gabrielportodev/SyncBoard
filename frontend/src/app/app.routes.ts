import { Routes } from '@angular/router';

import { authGuard } from '@app/core/guards/auth.guard';
import { homeGuard } from '@app/core/guards/home.guard';
import { authRoutes } from '@app/features/auth/auth.routes';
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
  ...authRoutes,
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
