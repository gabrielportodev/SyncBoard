import { Routes } from '@angular/router';

import { authGuard } from '@app/core/guards/auth.guard';
import { homeGuard } from '@app/core/guards/home.guard';
import { authRoutes } from '@app/features/auth/auth.routes';
import { BoardPage } from '@app/features/board/pages/board-page/board-page';
import { NotFoundPage } from '@app/features/not-found/not-found-page';
import { ProjectCardOptionsPage } from '@app/features/projects/pages/project-card-options-page/project-card-options-page';
import { ProjectDetailPage } from '@app/features/projects/pages/project-detail-page/project-detail-page';
import { ProjectListPage } from '@app/features/projects/pages/project-list-page/project-list-page';
import { AppLayout } from '@app/layout/app-layout/app-layout';

export const routes: Routes = [
  {
    path: '',
    canActivate: [homeGuard],
    children: [],
  },
  ...authRoutes,
  {
    path: '',
    component: AppLayout,
    canActivate: [authGuard],
    children: [
      {
        path: 'projects',
        component: ProjectListPage,
      },
      {
        path: 'projects/:projectId',
        component: ProjectDetailPage,
      },
      {
        path: 'projects/:projectId/board',
        component: BoardPage,
      },
      {
        path: 'projects/:projectId/settings/card-options',
        component: ProjectCardOptionsPage,
      },
      {
        path: 'not-found',
        component: NotFoundPage,
      },
      {
        path: '**',
        component: NotFoundPage,
      },
    ],
  },
];
