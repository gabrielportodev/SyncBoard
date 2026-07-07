import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '@app/core/config/api-url.token';
import {
  CreateProjectCardPriorityRequest,
  ProjectCardPriority,
  ReorderCardPrioritiesRequest,
  UpdateProjectCardPriorityRequest,
} from '@app/core/models/card-option.model';

@Injectable({ providedIn: 'root' })
export class ProjectCardPriorityService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = inject(API_URL);

  list(projectId: string): Observable<ProjectCardPriority[]> {
    return this.http.get<ProjectCardPriority[]>(
      `${this.apiUrl}/projects/${projectId}/card-priorities`,
    );
  }

  create(
    projectId: string,
    request: CreateProjectCardPriorityRequest,
  ): Observable<ProjectCardPriority> {
    return this.http.post<ProjectCardPriority>(
      `${this.apiUrl}/projects/${projectId}/card-priorities`,
      request,
    );
  }

  update(
    projectId: string,
    priorityId: string,
    request: UpdateProjectCardPriorityRequest,
  ): Observable<ProjectCardPriority> {
    return this.http.put<ProjectCardPriority>(
      `${this.apiUrl}/projects/${projectId}/card-priorities/${priorityId}`,
      request,
    );
  }

  reorder(
    projectId: string,
    request: ReorderCardPrioritiesRequest,
  ): Observable<ProjectCardPriority[]> {
    return this.http.patch<ProjectCardPriority[]>(
      `${this.apiUrl}/projects/${projectId}/card-priorities/reorder`,
      request,
    );
  }

  delete(projectId: string, priorityId: string): Observable<void> {
    return this.http.delete<void>(
      `${this.apiUrl}/projects/${projectId}/card-priorities/${priorityId}`,
    );
  }
}
