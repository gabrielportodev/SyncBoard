import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '@app/core/config/api-url.token';
import {
  CreateProjectCardCategoryRequest,
  ProjectCardCategory,
  ReorderCardCategoriesRequest,
  UpdateProjectCardCategoryRequest,
} from '@app/core/models/card-option.model';

@Injectable({ providedIn: 'root' })
export class ProjectCardCategoryService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = inject(API_URL);

  list(projectId: string): Observable<ProjectCardCategory[]> {
    return this.http.get<ProjectCardCategory[]>(
      `${this.apiUrl}/projects/${projectId}/card-categories`,
    );
  }

  create(
    projectId: string,
    request: CreateProjectCardCategoryRequest,
  ): Observable<ProjectCardCategory> {
    return this.http.post<ProjectCardCategory>(
      `${this.apiUrl}/projects/${projectId}/card-categories`,
      request,
    );
  }

  update(
    projectId: string,
    categoryId: string,
    request: UpdateProjectCardCategoryRequest,
  ): Observable<ProjectCardCategory> {
    return this.http.put<ProjectCardCategory>(
      `${this.apiUrl}/projects/${projectId}/card-categories/${categoryId}`,
      request,
    );
  }

  reorder(
    projectId: string,
    request: ReorderCardCategoriesRequest,
  ): Observable<ProjectCardCategory[]> {
    return this.http.patch<ProjectCardCategory[]>(
      `${this.apiUrl}/projects/${projectId}/card-categories/reorder`,
      request,
    );
  }

  delete(projectId: string, categoryId: string): Observable<void> {
    return this.http.delete<void>(
      `${this.apiUrl}/projects/${projectId}/card-categories/${categoryId}`,
    );
  }
}
