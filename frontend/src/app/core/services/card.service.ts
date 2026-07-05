import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '@app/core/config/api-url.token';
import {
  Card,
  CreateCardRequest,
  MoveCardRequest,
  ReorderCardsRequest,
  UpdateCardRequest,
} from '@app/core/models/board.model';

@Injectable({ providedIn: 'root' })
export class CardService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = inject(API_URL);

  create(projectId: string, columnId: string, request: CreateCardRequest): Observable<Card> {
    return this.http.post<Card>(
      `${this.apiUrl}/projects/${projectId}/columns/${columnId}/cards`,
      request,
    );
  }

  listByProject(projectId: string): Observable<Card[]> {
    return this.http.get<Card[]>(`${this.apiUrl}/projects/${projectId}/cards`);
  }

  listByColumn(projectId: string, columnId: string): Observable<Card[]> {
    return this.http.get<Card[]>(`${this.apiUrl}/projects/${projectId}/columns/${columnId}/cards`);
  }

  update(projectId: string, cardId: string, request: UpdateCardRequest): Observable<Card> {
    return this.http.put<Card>(`${this.apiUrl}/projects/${projectId}/cards/${cardId}`, request);
  }

  move(projectId: string, cardId: string, request: MoveCardRequest): Observable<Card> {
    return this.http.patch<Card>(
      `${this.apiUrl}/projects/${projectId}/cards/${cardId}/move`,
      request,
    );
  }

  reorder(projectId: string, columnId: string, request: ReorderCardsRequest): Observable<Card[]> {
    return this.http.patch<Card[]>(
      `${this.apiUrl}/projects/${projectId}/columns/${columnId}/cards/reorder`,
      request,
    );
  }

  delete(projectId: string, cardId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/projects/${projectId}/cards/${cardId}`);
  }
}
