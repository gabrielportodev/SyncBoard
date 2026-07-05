export type CardPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'URGENT';

export type CardCategory = 'TASK' | 'BUG' | 'FEATURE' | 'IMPROVEMENT' | 'DOCUMENTATION';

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
  category: CardCategory | null;
  categoryLabel?: string;
  priority: CardPriority;
  priorityLabel: string;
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
  category: CardCategory | null;
  priority: CardPriority | null;
  dueDate?: string;
}

export interface UpdateCardRequest {
  title: string;
  description?: string;
  assigneeId?: string;
  category: CardCategory | null;
  priority: CardPriority;
  dueDate?: string;
}

export interface MoveCardRequest {
  targetColumnId: string;
  targetPosition: number;
}

export interface ReorderCardsRequest {
  cardIds: string[];
}
