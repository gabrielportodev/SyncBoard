import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '@app/core/config/api-url.token';
import {
  AddProjectMemberRequest,
  ProjectMember,
  UpdateProjectMemberRoleRequest,
} from '@app/core/models/project.model';

@Injectable({ providedIn: 'root' })
export class ProjectMemberService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = inject(API_URL);

  add(projectId: string, request: AddProjectMemberRequest): Observable<ProjectMember> {
    return this.http.post<ProjectMember>(`${this.apiUrl}/projects/${projectId}/members`, request);
  }

  list(projectId: string): Observable<ProjectMember[]> {
    return this.http.get<ProjectMember[]>(`${this.apiUrl}/projects/${projectId}/members`);
  }

  updateRole(
    projectId: string,
    memberId: string,
    request: UpdateProjectMemberRoleRequest,
  ): Observable<ProjectMember> {
    return this.http.patch<ProjectMember>(
      `${this.apiUrl}/projects/${projectId}/members/${memberId}/role`,
      request,
    );
  }

  remove(projectId: string, memberId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/projects/${projectId}/members/${memberId}`);
  }
}
