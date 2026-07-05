import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '@app/core/config/api-url.token';
import {
  BoardColumn,
  CreateBoardColumnRequest,
  ReorderBoardColumnsRequest,
  UpdateBoardColumnRequest,
} from '@app/core/models/board.model';

@Injectable({ providedIn: 'root' })
export class BoardColumnService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = inject(API_URL);

  create(projectId: string, request: CreateBoardColumnRequest): Observable<BoardColumn> {
    return this.http.post<BoardColumn>(`${this.apiUrl}/projects/${projectId}/columns`, request);
  }

  list(projectId: string): Observable<BoardColumn[]> {
    return this.http.get<BoardColumn[]>(`${this.apiUrl}/projects/${projectId}/columns`);
  }

  update(
    projectId: string,
    columnId: string,
    request: UpdateBoardColumnRequest,
  ): Observable<BoardColumn> {
    return this.http.put<BoardColumn>(
      `${this.apiUrl}/projects/${projectId}/columns/${columnId}`,
      request,
    );
  }

  reorder(projectId: string, request: ReorderBoardColumnsRequest): Observable<BoardColumn[]> {
    return this.http.patch<BoardColumn[]>(
      `${this.apiUrl}/projects/${projectId}/columns/reorder`,
      request,
    );
  }

  delete(projectId: string, columnId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/projects/${projectId}/columns/${columnId}`);
  }
}
