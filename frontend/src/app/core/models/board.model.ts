import { CardOption } from '@app/core/models/card-option.model';

export interface BoardColumn {
  id: string;
  projectId: string;
  name: string;
  position: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateBoardColumnRequest {
  name: string;
}

export interface UpdateBoardColumnRequest {
  name: string;
}

export interface ReorderBoardColumnsRequest {
  columnIds: string[];
}

export interface CardUser {
  id: string;
  name: string;
  email: string;
}

export interface Card {
  id: string;
  projectId: string;
  columnId: string;
  title: string;
  description?: string;
  assignee: CardUser | null;
  category: CardOption | null;
  priority: CardOption;
  dueDate?: string;
  position: number;
  createdBy: CardUser;
  createdAt: string;
  updatedAt: string;
}

export interface CreateCardRequest {
  title: string;
  description?: string;
  assigneeId?: string;
  categoryId: string | null;
  priorityId: string | null;
  dueDate?: string;
}

export interface UpdateCardRequest {
  title: string;
  description?: string;
  assigneeId?: string;
  categoryId: string | null;
  priorityId: string;
  dueDate?: string;
}

export interface MoveCardRequest {
  targetColumnId: string;
  targetPosition: number;
}

export interface ReorderCardsRequest {
  cardIds: string[];
}
